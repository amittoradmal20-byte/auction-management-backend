package com.auction.matchschedule.engine.knockout.model;

import com.auction.matchschedule.enums.KnockoutParticipantSide;

public record KnockoutMappingSlot(int bracketMatchNumber,
        KnockoutParticipantSide participantSide, QualificationSlot qualificationSlot) {
    // ==========================================
    // 1. CONSTRUCTOR VALIDATION
    // ==========================================
    public KnockoutMappingSlot {
        if (bracketMatchNumber < 1 || participantSide == null || qualificationSlot == null) {
            throw new IllegalArgumentException("Positive match number, side and qualification slot are required.");
        }
    }
}
