package com.auction.matchschedule.engine.knockout.model;

import java.util.UUID;

/**
 * Represents a qualifying position in a tournament group,
 * independently of the actual team occupying that position.
 */
public record QualificationSlot(
        UUID groupId,
        String groupName,
        int qualificationRank) {

    // ==========================================
    // 1. CONSTRUCTOR VALIDATION
    // ==========================================

    public QualificationSlot {
        if (groupId == null) {
            throw new IllegalArgumentException("Group ID is required.");
        }
        if (groupName == null || groupName.isBlank()) {
            throw new IllegalArgumentException("Group name is required.");
        }
        if (qualificationRank < 1) {
            throw new IllegalArgumentException(
                    "Qualification rank must be at least 1.");
        }
    }

    // ==========================================
    // 2. QUALIFICATION SLOT IDENTITY
    // ==========================================

    @Override
    public boolean equals(Object other) {
        return other instanceof QualificationSlot slot
                && groupId.equals(slot.groupId())
                && qualificationRank == slot.qualificationRank();
    }

    @Override
    public int hashCode() {
        return 31 * groupId.hashCode() + Integer.hashCode(qualificationRank);
    }
}
