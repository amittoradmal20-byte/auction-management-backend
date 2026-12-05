package com.auction.matchschedule.service;

import com.auction.matchschedule.entity.MatchSchedule;
import com.auction.matchschedule.engine.group.model.GroupScheduleSimulationResult;

/**
 * Service contract for group-based match scheduling.
 *
 * Supports group league-only scheduling and
 * group league scheduling with dynamic knockout stages.
 */
public interface GroupMatchScheduleService {

    // ==========================================
    // 1. SIMULATE GROUP MATCH SCHEDULE
    // ==========================================

    /**
     * Generates and validates a complete group-based
     * match schedule without persisting fixtures.
     *
     * The caller must provide an active transaction
     * and acquire the required tournament write lock
     * when using this result for fixture persistence.
     *
     * @param schedule persisted match schedule
     * @param randomSeed league pairing random seed
     * @param minimumGap minimum intervening matches
     * @return validated group schedule simulation result
     */
    GroupScheduleSimulationResult simulate(
            MatchSchedule schedule,
            long randomSeed,
            int minimumGap
    );
}