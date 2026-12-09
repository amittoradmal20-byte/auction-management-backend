package com.auction.matchschedule.service;

import java.util.List;
import com.auction.matchschedule.dto.request.FixturePreferenceRequest;
import com.auction.matchschedule.entity.MatchSchedule;
import com.auction.matchschedule.engine.group.model.GroupScheduleSimulationResult;

/** Service contract for group-based league and dynamic knockout scheduling. */
public interface GroupMatchScheduleService {

    // ==========================================
    // 1. SIMULATE GROUP MATCH SCHEDULE
    // ==========================================

    /** Caller must own an active transaction and required tournament write lock. */
    GroupScheduleSimulationResult simulate(
            MatchSchedule schedule, long randomSeed, int minimumGap);

    // ==========================================
    // 2. SIMULATE WITH FIXTURE PREFERENCES
    // ==========================================

    /** Simulate without persistence, enforcing mandatory fixture preferences. */
    GroupScheduleSimulationResult simulate(
            MatchSchedule schedule, long randomSeed, int minimumGap,
            List<FixturePreferenceRequest> preferences);
}
