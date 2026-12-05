package com.auction.matchschedule.service.support;

import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.auction.matchschedule.repository.MatchScheduleRepository;
import com.auction.tournamentgroup.enums.TournamentGroupConfigurationStatus;
import com.auction.tournamentgroup.service.support.TournamentGroupServiceSupport;
import com.auction.tournamentgroup.validator.TournamentGroupConfigurationValidator;

@Service
@Transactional(propagation = Propagation.MANDATORY)
public class MatchScheduleGroupUnlockingService {

    // ==========================================
    // 1. DEPENDENCIES AND CONSTRUCTOR
    // ==========================================
    private final MatchScheduleRepository scheduleRepository;
    private final TournamentGroupServiceSupport groupSupport;
    private final TournamentGroupConfigurationValidator groupValidator;

    public MatchScheduleGroupUnlockingService(
            MatchScheduleRepository scheduleRepository,
            TournamentGroupServiceSupport groupSupport,
            TournamentGroupConfigurationValidator groupValidator) {
        this.scheduleRepository = scheduleRepository;
        this.groupSupport = groupSupport;
        this.groupValidator = groupValidator;
    }

    // ==========================================
    // 2. CONTROLLED UNLOCK AFTER SCHEDULE DELETION
    // ==========================================
    // Caller must acquire the tournament write lock BEFORE loading/deleting
    // the schedule, and invoke this method in the same write transaction.
    // Pass the configuration ID captured before deletion; null for standard league.
    public void unlockAfterScheduleDeletion(UUID tournamentId, UUID configurationId) {
        if (configurationId == null) {
            return;
        }

        // Reuse the transaction's tournament lock and enforce write transaction.
        groupSupport.requireTournamentForUpdate(tournamentId);
        var configuration = groupSupport.requireConfiguration(configurationId);
        if (!tournamentId.equals(configuration.getTournament().getId())) {
            throw new IllegalStateException("Group configuration tournament mismatch.");
        }
        if (configuration.getStatus() != TournamentGroupConfigurationStatus.LOCKED) {
            throw new IllegalStateException("Referenced group configuration must be locked.");
        }

        // Ensure the pending schedule deletion is visible to the reference query.
        scheduleRepository.flush();
        if (scheduleRepository.existsByGroupConfiguration_Id(configurationId)) {
            return;
        }

        // ==========================================
        // 3. REVALIDATE AND RESTORE EDITABLE LIFECYCLE
        // ==========================================
        var snapshot = groupSupport.loadSnapshot(configuration);
        var readiness = groupValidator.validateReadiness(configuration,
                snapshot.groups(), snapshot.eligibleTeams(), snapshot.allocations());

        configuration.setStatus(readiness.isConfigurationValid()
                ? TournamentGroupConfigurationStatus.READY
                : TournamentGroupConfigurationStatus.DRAFT);
        groupSupport.touchAndFlush(configuration);
    }
}
