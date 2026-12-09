package com.auction.matchschedule.service.impl;

import java.util.Objects;
import java.util.List;
import com.auction.matchschedule.dto.request.FixturePreferenceRequest;


import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.auction.matchschedule.entity.MatchSchedule;

import com.auction.matchschedule.enums.CompetitionFormat;

import com.auction.matchschedule.engine.group.GroupScheduleSimulationEngine;
import com.auction.matchschedule.engine.group.model.GroupScheduleSimulationRequest;
import com.auction.matchschedule.engine.group.model.GroupScheduleSimulationResult;

import com.auction.matchschedule.service.GroupMatchScheduleService;
import com.auction.matchschedule.service.support.GroupScheduleSimulationRequestFactory;

/**
 * Orchestrates group-based match schedule simulation.
 *
 * Responsibilities:
 *
 * 1. Validate the persisted schedule.
 * 2. Build the group simulation request.
 * 3. Execute the group simulation engine.
 * 4. Verify the returned simulation result.
 * 5. Return validated league and knockout fixtures.
 *
 * Fixture persistence is handled separately.
 */
@Service
@Transactional(propagation = Propagation.MANDATORY)
public class GroupMatchScheduleServiceImpl
        implements GroupMatchScheduleService {

    // ==========================================
    // 1. LOGGER
    // ==========================================

    private static final Logger log =
            LoggerFactory.getLogger(
                    GroupMatchScheduleServiceImpl.class
            );

    // ==========================================
    // 2. DEPENDENCIES
    // ==========================================

    private final GroupScheduleSimulationRequestFactory
            simulationRequestFactory;

    private final GroupScheduleSimulationEngine
            simulationEngine;

    // ==========================================
    // 3. CONSTRUCTOR
    // ==========================================

    public GroupMatchScheduleServiceImpl(
            GroupScheduleSimulationRequestFactory simulationRequestFactory,
            GroupScheduleSimulationEngine simulationEngine) {

        this.simulationRequestFactory =
                Objects.requireNonNull(
                        simulationRequestFactory
                );

        this.simulationEngine =
                Objects.requireNonNull(
                        simulationEngine
                );
    }

    // ==========================================
    // 4. SIMULATE GROUP MATCH SCHEDULE
    // ==========================================

    @Override
    public GroupScheduleSimulationResult simulate(
            MatchSchedule schedule,
            long randomSeed,
            int minimumGap) {
        return simulate(schedule, randomSeed, minimumGap, List.of());
    }

    @Override
    public GroupScheduleSimulationResult simulate(
            MatchSchedule schedule,
            long randomSeed,
            int minimumGap,
            List<FixturePreferenceRequest> preferences) {

        // ==========================================
        // STEP 1: VALIDATE MATCH SCHEDULE
        // ==========================================

        validateSchedule(
                schedule,
                minimumGap
        );

        log.info(
                "Starting group schedule simulation. "
                        + "Schedule ID: {}, Tournament ID: {}, "
                        + "Random seed: {}, Minimum match gap: {}",
                schedule.getId(),
                schedule.getTournament().getId(),
                randomSeed,
                minimumGap
        );

        // ==========================================
        // STEP 2: BUILD SIMULATION REQUEST
        // ==========================================

        GroupScheduleSimulationRequest request =
                simulationRequestFactory.create(
                        schedule,
                        randomSeed,
                        minimumGap
                );

        log.debug(
                "Group simulation request prepared. "
                        + "Schedule ID: {}, Groups: {}, "
                        + "Teams: {}, League matches: {}, "
                        + "Knockout matches: {}",
                schedule.getId(),
                request.pairingRequest().totalGroups(),
                request.pairingRequest().totalTeams(),
                request.totalLeagueMatches(),
                request.totalKnockoutMatches()
        );

        // ==========================================
        // STEP 3: EXECUTE GROUP SIMULATION ENGINE
        // ==========================================

        GroupScheduleSimulationResult result =
                simulationEngine.simulate(request, preferences);

        // ==========================================
        // STEP 4: VERIFY SIMULATION RESULT
        // ==========================================

        validateSimulationResult(
                request,
                result
        );

        // ==========================================
        // STEP 5: LOG SIMULATION SUMMARY
        // ==========================================

        log.info(
                "Group schedule simulation completed. "
                        + "Schedule ID: {}, League matches: {}, "
                        + "Knockout matches: {}, Total matches: {}, "
                        + "Playing dates: {}",
                schedule.getId(),
                result.totalLeagueMatches(),
                result.totalKnockoutMatches(),
                result.totalMatches(),
                result.playingDates().size()
        );

        // ==========================================
        // STEP 6: RETURN VALIDATED RESULT
        // ==========================================

        return result;
    }

    // ==========================================
    // 5. VALIDATE MATCH SCHEDULE
    // ==========================================

    private void validateSchedule(
            MatchSchedule schedule,
            int minimumGap) {

        if (schedule == null
                || schedule.getId() == null) {

            throw new IllegalArgumentException(
                    "Persisted match schedule is required."
            );
        }

        if (schedule.getTournament() == null
                || schedule.getTournament().getId() == null) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Match schedule tournament is required."
            );
        }

        if (schedule.getCompetitionFormat()
                != CompetitionFormat.GROUP_BASED_LEAGUE) {

            throw new IllegalArgumentException(
                    "Group-Based League schedule is required."
            );
        }

        if (minimumGap < 1) {

            throw new IllegalArgumentException(
                    "Minimum matches between appearances "
                            + "must be at least 1."
            );
        }
    }

    // ==========================================
    // 6. VALIDATE SIMULATION RESULT
    // ==========================================

    private void validateSimulationResult(
            GroupScheduleSimulationRequest request,
            GroupScheduleSimulationResult result) {

        if (result == null) {

            throw new IllegalStateException(
                    "Group schedule simulation returned no result."
            );
        }

        // Validate simulation request identity.

        if (result.request() != request) {

            throw new IllegalStateException(
                    "Group schedule simulation request mismatch."
            );
        }

        // Validate league match count.

        if (result.totalLeagueMatches()
                != request.totalLeagueMatches()) {

            throw new IllegalStateException(
                    "Group league match count mismatch."
            );
        }

        // Validate knockout match count.

        if (result.totalKnockoutMatches()
                != request.totalKnockoutMatches()) {

            throw new IllegalStateException(
                    "Group knockout match count mismatch."
            );
        }

        // Validate total match count.

        if (result.totalMatches()
                != request.totalMatches()) {

            throw new IllegalStateException(
                    "Total group schedule match count mismatch."
            );
        }

        // Validate playing dates.

        if (result.playingDates().isEmpty()) {

            throw new IllegalStateException(
                    "Group schedule contains no playing dates."
            );
        }

        // Validate league-only result.

        if (request.bracketRequest() == null
                && (result.bracketResult() != null
                        || !result.knockoutSlots().isEmpty())) {

            throw new IllegalStateException(
                    "League-only schedule contains "
                            + "unexpected knockout fixtures."
            );
        }

        // Validate knockout result.

        if (request.bracketRequest() != null
                && result.bracketResult() == null) {

            throw new IllegalStateException(
                    "Expected knockout bracket is missing."
            );
        }
    }
}
