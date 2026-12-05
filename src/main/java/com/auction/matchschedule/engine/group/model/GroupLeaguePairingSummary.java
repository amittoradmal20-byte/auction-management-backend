package com.auction.matchschedule.engine.group.model;

import java.util.UUID;

/**
 * Group-wise league pairing statistics for Single Round Robin.
 * BYEs are excluded from the actual league match count.
 */
public record GroupLeaguePairingSummary(
        UUID groupId,
        String groupName,
        int totalTeams,
        int matchesPerTeam,
        int totalRounds,
        int totalLeagueMatches) {

    // ==========================================
    // 1. VALIDATE SUMMARY
    // ==========================================

    public GroupLeaguePairingSummary {

        if (groupId == null) {
            throw new IllegalArgumentException("Group ID is required.");
        }

        if (groupName == null || groupName.isBlank()) {
            throw new IllegalArgumentException("Group name is required.");
        }

        if (totalTeams < 2) {
            throw new IllegalArgumentException(
                    "At least two teams are required per group.");
        }

        // Single Round Robin: every team plays every other team once.
        int expectedMatchesPerTeam = totalTeams - 1;
        int expectedRounds = totalTeams % 2 == 0
                ? totalTeams - 1 : totalTeams;

        // Use long arithmetic to avoid integer overflow.
        long expectedTotalMatches =
                (long) totalTeams * expectedMatchesPerTeam / 2;

        if (expectedTotalMatches > Integer.MAX_VALUE) {
            throw new IllegalArgumentException(
                    "Group league match count exceeds the supported limit.");
        }

        if (matchesPerTeam != expectedMatchesPerTeam) {
            throw new IllegalArgumentException(
                    "Invalid matches per team for group " + groupName);
        }

        if (totalRounds != expectedRounds) {
            throw new IllegalArgumentException(
                    "Invalid round count for group " + groupName);
        }

        if (totalLeagueMatches != expectedTotalMatches) {
            throw new IllegalArgumentException(
                    "Invalid league match count for group " + groupName);
        }
    }
}
