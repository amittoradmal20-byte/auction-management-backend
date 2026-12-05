package com.auction.matchschedule.engine.knockout.model;

import com.auction.matchschedule.enums.ParticipantSourceType;

public record KnockoutParticipantSource(ParticipantSourceType sourceType,
        QualificationSlot qualificationSlot, Integer sourceMatchNumber) {
    // ==========================================
    // 1. CONSTRUCTOR VALIDATION
    // ==========================================
    public KnockoutParticipantSource {
        if (sourceType == null) throw new IllegalArgumentException("Source type is required.");
        switch (sourceType) {
            case GROUP_RANK -> {
                if (qualificationSlot == null || sourceMatchNumber != null)
                    throw new IllegalArgumentException("Group rank requires only a qualification slot.");
            }
            case MATCH_WINNER, MATCH_LOSER -> {
                if (qualificationSlot != null || sourceMatchNumber == null || sourceMatchNumber < 1)
                    throw new IllegalArgumentException("Match source requires only a positive match number.");
            }
            default -> throw new IllegalArgumentException("Unsupported knockout source type.");
        }
    }
    // ==========================================
    // 2. SOURCE FACTORIES
    // ==========================================
    public static KnockoutParticipantSource groupRank(QualificationSlot slot) {
        return new KnockoutParticipantSource(ParticipantSourceType.GROUP_RANK, slot, null);
    }
    public static KnockoutParticipantSource matchWinner(int matchNumber) {
        return new KnockoutParticipantSource(ParticipantSourceType.MATCH_WINNER, null, matchNumber);
    }
}
