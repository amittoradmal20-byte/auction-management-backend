package com.auction.matchschedule.engine.knockout.model;

import com.auction.matchschedule.enums.MatchStage;

public record DynamicKnockoutMatch(int bracketMatchNumber, int roundNumber,
        MatchStage matchStage, KnockoutParticipantSource homeSource,
        KnockoutParticipantSource awaySource) {
    // ==========================================
    // 1. CONSTRUCTOR VALIDATION
    // ==========================================
    public DynamicKnockoutMatch {
        if (bracketMatchNumber < 1 || roundNumber < 1 || matchStage == null || !matchStage.isPlayoff()
                || (homeSource == null) != (awaySource == null)) {
            throw new IllegalArgumentException("Invalid knockout match.");
        }
        if (homeSource == null && roundNumber != 1) {
            throw new IllegalArgumentException("Only first-round participants may be unresolved.");
        }
        if (homeSource != null) {
            if (homeSource.equals(awaySource)) throw new IllegalArgumentException("Duplicate participant source.");
            validateDependency(homeSource, bracketMatchNumber);
            validateDependency(awaySource, bracketMatchNumber);
        }
    }
    // ==========================================
    // 2. LOCAL DEPENDENCY VALIDATION
    // ==========================================
    private static void validateDependency(KnockoutParticipantSource source, int matchNumber) {
        if (source.sourceMatchNumber() != null && source.sourceMatchNumber() >= matchNumber) {
            throw new IllegalArgumentException("Source match must precede dependent match.");
        }
    }
}
