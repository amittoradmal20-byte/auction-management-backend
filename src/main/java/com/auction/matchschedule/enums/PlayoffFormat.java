package com.auction.matchschedule.enums;

import java.util.Locale;

public enum PlayoffFormat {

    // ==========================================
    // SUPPORTED PLAYOFF FORMATS
    // ==========================================

    NONE(0, 0),

    TOP_2_FINAL(2, 1),

    TOP_3_PLAYOFF(3, 2),

    TOP_4_SEMIFINAL(4, 3),

    TOP_4_PLAYOFF(4, 4),

    SINGLE_ELIMINATION(-1, -1);

    // ==========================================
    // PLAYOFF CONFIGURATION
    // ==========================================

    private final int qualifyingTeamCount;

    private final int playoffMatchCount;

    // ==========================================
    // CONSTRUCTOR
    // ==========================================

    PlayoffFormat(
            int qualifyingTeamCount,
            int playoffMatchCount) {

        this.qualifyingTeamCount = qualifyingTeamCount;
        this.playoffMatchCount = playoffMatchCount;
    }

    // ==========================================
    // GETTERS
    // ==========================================

    public int getQualifyingTeamCount() {
        requireFixedFormat();
        return qualifyingTeamCount;
    }

    public int getPlayoffMatchCount() {
        requireFixedFormat();
        return playoffMatchCount;
    }

    // ==========================================
    // PLAYOFF ENABLED CHECK
    // ==========================================

    public boolean hasPlayoffs() {
        return this != NONE;
    }

    // ==========================================
    // CONVERT STRING TO PLAYOFF FORMAT
    // ==========================================

    public static PlayoffFormat fromValue(String value) {

        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(
                    "Playoff format is required"
            );
        }

        String normalizedValue =
                value.trim().toUpperCase(Locale.ROOT);

        try {

            return PlayoffFormat.valueOf(normalizedValue);

        } catch (IllegalArgumentException ex) {

            throw new IllegalArgumentException(
                    "Unsupported playoff format: " + value,
                    ex
            );
        }
    }

    // ==========================================
    // VALIDATE PARTICIPATING TEAM COUNT
    // ==========================================

    public void validateTeamCount(int totalTeams) {

        requireFixedFormat();

        if (totalTeams < qualifyingTeamCount) {

            throw new IllegalArgumentException(
                    String.format(
                            "Playoff format %s requires at least "
                            + "%d participating teams, but only "
                            + "%d teams are available",
                            name(),
                            qualifyingTeamCount,
                            totalTeams
                    )
            );
        }
    }
    // ==========================================
    // DYNAMIC SINGLE ELIMINATION CONFIGURATION
    // ==========================================

    public boolean isDynamic() {
        return this == SINGLE_ELIMINATION;
    }

    public int getQualifyingTeamCount(int requestedCount) {
        if (isDynamic()) {
            if (requestedCount != 2 && requestedCount != 4
                    && requestedCount != 8 && requestedCount != 16
                    && requestedCount != 32) {
                throw new IllegalArgumentException(
                        "Single Elimination requires 2, 4, 8, 16 or 32 qualifying teams.");
            }
            return requestedCount;
        }
        if (requestedCount != qualifyingTeamCount) {
            throw new IllegalArgumentException(
                    "Playoff format " + name() + " requires "
                            + qualifyingTeamCount + " qualifying teams.");
        }
        return qualifyingTeamCount;
    }

    public int getPlayoffMatchCount(int requestedCount) {
        int count = getQualifyingTeamCount(requestedCount);
        return isDynamic() ? count - 1 : playoffMatchCount;
    }

    public void validateTeamCount(int totalTeams, int requestedCount) {
        int count = getQualifyingTeamCount(requestedCount);
        if (totalTeams < count) {
            throw new IllegalArgumentException(
                    "Playoff format " + name() + " requires at least "
                            + count + " participating teams, but only "
                            + totalTeams + " teams are available");
        }
    }

    private void requireFixedFormat() {
        if (isDynamic()) {
            throw new IllegalArgumentException(
                    "Single Elimination requires an explicit qualifying team count.");
        }
    }
}
