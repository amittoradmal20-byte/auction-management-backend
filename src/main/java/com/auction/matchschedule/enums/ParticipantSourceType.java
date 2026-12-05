package com.auction.matchschedule.enums;

// ==========================================
// PARTICIPANT SOURCE TYPE
// ==========================================

public enum ParticipantSourceType {

    // 1. Direct tournament team
    TOURNAMENT_TEAM,

    // 2. Group qualification rank
    GROUP_RANK,

    // 3. Winner of a previous match
    MATCH_WINNER,

    // 4. Loser of a previous match
    MATCH_LOSER,

    // 5. Overall league qualification rank
    OVERALL_RANK
}
