package com.auction.matchschedule.engine.knockout.model;

import java.util.UUID;

// ==========================================
// KNOCKOUT GROUP INPUT
// ==========================================

public record KnockoutGroupInput(
        UUID groupId,
        String groupName,
        int displayOrder,
        int totalTeams
) {

    // ==========================================
    // 1. CONSTRUCTOR VALIDATION
    // ==========================================

    public KnockoutGroupInput {
        if (groupId == null) {
            throw new IllegalArgumentException("Group ID is required.");
        }

        if (groupName == null || groupName.isBlank()) {
            throw new IllegalArgumentException("Group name is required.");
        }

        if (displayOrder < 0) {
            throw new IllegalArgumentException(
                    "Group display order must be non-negative.");
        }

        if (totalTeams < 2) {
            throw new IllegalArgumentException(
                    "Each knockout group must contain at least two teams.");
        }
    }
}
