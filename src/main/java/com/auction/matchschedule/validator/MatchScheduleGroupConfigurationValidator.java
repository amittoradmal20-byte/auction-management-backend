package com.auction.matchschedule.validator;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.auction.matchschedule.dto.request.MatchScheduleCreateRequest;
import com.auction.matchschedule.enums.CompetitionFormat;
import com.auction.matchschedule.enums.PlayoffFormat;
import com.auction.tournamentgroup.entity.TournamentGroupConfiguration;
import com.auction.tournamentgroup.service.support.TournamentGroupServiceSupport;
import com.auction.tournamentgroup.service.support.TournamentGroupServiceSupport.ConfigurationSnapshot;
import com.auction.tournamentgroup.validator.TournamentGroupConfigurationValidator;

@Component
@Transactional(propagation = Propagation.MANDATORY)
public class MatchScheduleGroupConfigurationValidator {

    // ==========================================
    // 1. DEPENDENCIES AND CONSTRUCTOR
    // ==========================================
    private final MatchScheduleConfigurationValidator scheduleValidator;
    private final TournamentGroupServiceSupport groupSupport;
    private final TournamentGroupConfigurationValidator groupValidator;

    public MatchScheduleGroupConfigurationValidator(
            MatchScheduleConfigurationValidator scheduleValidator,
            TournamentGroupServiceSupport groupSupport,
            TournamentGroupConfigurationValidator groupValidator) {
        this.scheduleValidator = scheduleValidator;
        this.groupSupport = groupSupport;
        this.groupValidator = groupValidator;
    }

    // ==========================================
    // 2. VALIDATE AND LOAD GROUP CONFIGURATION
    // ==========================================
    // Caller must supply a transaction. This method performs no writes.
    // Standard League returns null after request-level validation.
    public ValidatedGroupConfiguration validateGroupConfiguration(
            MatchScheduleCreateRequest request) {
        scheduleValidator.validateScheduleConfiguration(request);
        if (request.getCompetitionFormat() == CompetitionFormat.STANDARD_LEAGUE) {
            return null;
        }

        TournamentGroupConfiguration configuration =
                groupSupport.requireConfiguration(request.getGroupConfigurationId());
        if (!request.getTournamentId().equals(configuration.getTournament().getId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Group configuration does not belong to the selected tournament.");
        }
        groupValidator.validateScheduleUsable(configuration);
        groupValidator.validateVersion(configuration, request.getGroupConfigurationVersion());

        ConfigurationSnapshot snapshot = groupSupport.loadSnapshot(configuration);
        var readiness = groupValidator.validateReadiness(configuration,
                snapshot.groups(), snapshot.eligibleTeams(), snapshot.allocations());
        if (!readiness.isConfigurationValid()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Group configuration is no longer ready: "
                            + String.join("; ", readiness.getErrors()));
        }

        validateQualificationCapacity(request, snapshot);
        return new ValidatedGroupConfiguration(configuration, snapshot);
    }

    // ==========================================
    // 3. VALIDATE ACTUAL QUALIFICATION CAPACITY
    // ==========================================
    private void validateQualificationCapacity(MatchScheduleCreateRequest request,
            ConfigurationSnapshot snapshot) {
        PlayoffFormat format = scheduleValidator.validatePlayoffConfiguration(
                request.getPlayoffFormat());
        if (format == PlayoffFormat.NONE) {
            return;
        }
        int qualifiers = request.getQualifiersPerGroup();
        int requestedCount = request.getQualifyingTeamCount();
        long actualCount = (long) snapshot.groups().size() * qualifiers;
        if (actualCount != requestedCount) {
            throw new IllegalArgumentException(
                    "Qualifying team count must equal group count multiplied by qualifiers per group.");
        }
        Map<UUID, Integer> groupSizes = new HashMap<>();
        snapshot.groups().forEach(group -> groupSizes.put(group.getId(), 0));
        snapshot.allocations().forEach(allocation ->
                groupSizes.merge(allocation.getGroup().getId(), 1, Integer::sum));
        for (var group : snapshot.groups()) {
            if (groupSizes.get(group.getId()) < qualifiers) {
                throw new IllegalArgumentException("Insufficient qualifying teams in group: "
                        + group.getName());
            }
        }
        scheduleValidator.validatePlayoffTeamCount(format,
                snapshot.eligibleTeams().size(), requestedCount);
    }

    // ==========================================
    // 4. VALIDATED CONFIGURATION SNAPSHOT
    // ==========================================
    // Transaction-scoped result; not a lock or a durable authorization.
    public record ValidatedGroupConfiguration(
            TournamentGroupConfiguration configuration,
            ConfigurationSnapshot snapshot) {
    }
}
