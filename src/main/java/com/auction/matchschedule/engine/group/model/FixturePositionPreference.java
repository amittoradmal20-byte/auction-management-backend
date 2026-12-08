package com.auction.matchschedule.engine.group.model;

import java.util.UUID;

/**
 * Immutable and normalized league fixture position preference.
 */
public record FixturePositionPreference(

        UUID team1Id,

        UUID team2Id,

        int minimumPosition,

        int maximumPosition,

        boolean mandatory

) {

    // ==========================================
    // 1. VALIDATE AND NORMALIZE PREFERENCE
    // ==========================================

    public FixturePositionPreference {

        if (team1Id == null || team2Id == null) {

            throw new IllegalArgumentException(
                    "Both team IDs are required."
            );
        }

        if (team1Id.equals(team2Id)) {

            throw new IllegalArgumentException(
                    "Fixture preference requires two different teams."
            );
        }

        if (minimumPosition < 1
                || maximumPosition < minimumPosition) {

            throw new IllegalArgumentException(
                    "Invalid fixture position range."
            );
        }

        // Normalize team order so that A vs B
        // and B vs A represent the same fixture.

        if (team1Id.compareTo(team2Id) > 0) {

            UUID temporary = team1Id;

            team1Id = team2Id;

            team2Id = temporary;
        }
    }

    // ==========================================
    // 2. MATCH TEAM PAIR
    // ==========================================

    public boolean matches(
            UUID homeTeamId,
            UUID awayTeamId) {

        return (team1Id.equals(homeTeamId)
                && team2Id.equals(awayTeamId))

                ||

                (team1Id.equals(awayTeamId)
                && team2Id.equals(homeTeamId));
    }

    // ==========================================
    // 3. CHECK ALLOWED MATCH POSITION
    // ==========================================

    public boolean allowsPosition(int position) {

        return position >= minimumPosition
                && position <= maximumPosition;
    }

    // ==========================================
    // 4. CHECK EXACT MATCH POSITION
    // ==========================================

    public boolean isExactPosition() {

        return minimumPosition == maximumPosition;
    }

}