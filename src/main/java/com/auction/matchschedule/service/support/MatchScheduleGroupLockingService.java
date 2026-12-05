package com.auction.matchschedule.service.support;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import com.auction.matchschedule.dto.request.MatchScheduleCreateRequest;
import com.auction.matchschedule.enums.CompetitionFormat;
import com.auction.matchschedule.validator.MatchScheduleConfigurationValidator;
import com.auction.matchschedule.validator.MatchScheduleGroupConfigurationValidator;
import com.auction.matchschedule.validator.MatchScheduleGroupConfigurationValidator.ValidatedGroupConfiguration;
import com.auction.tournamentgroup.enums.TournamentGroupConfigurationStatus;
import com.auction.tournamentgroup.service.support.TournamentGroupServiceSupport;

@Service
@Transactional(propagation = Propagation.MANDATORY)
public class MatchScheduleGroupLockingService {

    // ==========================================
    // 1. DEPENDENCIES AND CONSTRUCTOR
    // ==========================================
    private final MatchScheduleConfigurationValidator scheduleValidator;
    private final MatchScheduleGroupConfigurationValidator groupValidator;
    private final TournamentGroupServiceSupport groupSupport;

    public MatchScheduleGroupLockingService(
            MatchScheduleConfigurationValidator scheduleValidator,
            MatchScheduleGroupConfigurationValidator groupValidator,
            TournamentGroupServiceSupport groupSupport) {
        this.scheduleValidator = scheduleValidator;
        this.groupValidator = groupValidator;
        this.groupSupport = groupSupport;
    }

    // ==========================================
    // 2. VALIDATE AND LOCK FOR SCHEDULE CREATION
    // ==========================================
    // Invoke before loading mutable configuration entities or roster data.
    // Caller must persist the schedule in the same write transaction.
    // Standard League returns null and does not lock a group configuration.
    public ValidatedGroupConfiguration lockForScheduleCreation(
            MatchScheduleCreateRequest request) {
        requireWriteTransaction();
        scheduleValidator.validateScheduleConfiguration(request);

        if (request.getCompetitionFormat() == CompetitionFormat.STANDARD_LEAGUE) {
            return null;
        }

        // Lock the requested tournament before reading the group snapshot.
        groupSupport.requireTournamentForUpdate(request.getTournamentId());

        // Revalidate ownership, status, expected version, roster and qualifiers.
        ValidatedGroupConfiguration validated =
                groupValidator.validateGroupConfiguration(request);
        var configuration = validated.configuration();

        if (configuration.getStatus() == TournamentGroupConfigurationStatus.READY) {
            configuration.setStatus(TournamentGroupConfigurationStatus.LOCKED);
            groupSupport.touchAndFlush(configuration);
        } else if (configuration.getStatus() != TournamentGroupConfigurationStatus.LOCKED) {
            throw new IllegalStateException("Unexpected group configuration status after validation.");
        }

        // The managed configuration now contains the post-flush version.
        // Do not mutate the request's expected version.
        return validated;
    }

    // ==========================================
    // 3. WRITE TRANSACTION GUARD
    // ==========================================
    private void requireWriteTransaction() {
        if (!TransactionSynchronizationManager.isActualTransactionActive()
                || TransactionSynchronizationManager.isCurrentTransactionReadOnly()) {
            throw new IllegalStateException(
                    "Group configuration locking requires an active write transaction.");
        }
    }
}
