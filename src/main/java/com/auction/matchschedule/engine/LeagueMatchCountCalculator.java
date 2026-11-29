package com.auction.matchschedule.engine;

import java.util.Locale;

import org.springframework.stereotype.Component;

@Component
public class LeagueMatchCountCalculator {

    // ==========================================
    // SUPPORTED LEAGUE FORMATS
    // ==========================================

    private static final String SINGLE_ROUND_ROBIN =
            "SINGLE_ROUND_ROBIN";

    private static final String DOUBLE_ROUND_ROBIN =
            "DOUBLE_ROUND_ROBIN";

    private static final String PARTIAL_ROUND_ROBIN =
            "PARTIAL_ROUND_ROBIN";

    // ==========================================
    // CALCULATE LEAGUE MATCH REQUIREMENTS
    // ==========================================

    public LeagueMatchCountResult calculate(
            int totalTeams,
            String leagueFormat,
            Integer opponentsToSkip) {

        validateTotalTeams(totalTeams);

        String normalizedLeagueFormat =
                normalizeLeagueFormat(leagueFormat);

        int skipCount =
                validateOpponentsToSkip(opponentsToSkip);

        long leagueMatchesPerTeam;

        switch (normalizedLeagueFormat) {

            case SINGLE_ROUND_ROBIN -> {

                validateNoSkippedOpponents(
                        normalizedLeagueFormat,
                        skipCount);

                leagueMatchesPerTeam =
                        totalTeams - 1L;
            }

            case DOUBLE_ROUND_ROBIN -> {

                validateNoSkippedOpponents(
                        normalizedLeagueFormat,
                        skipCount);

                leagueMatchesPerTeam =
                        2L * (totalTeams - 1L);
            }

            case PARTIAL_ROUND_ROBIN -> {

                validatePartialRoundRobin(
                        totalTeams,
                        skipCount);

                leagueMatchesPerTeam =
                        totalTeams - 1L - skipCount;
            }

            default -> throw new IllegalArgumentException(
                    "Unsupported league format: "
                            + normalizedLeagueFormat);
        }

        // Every match involves exactly two teams.
        long totalTeamAppearances =
                totalTeams * leagueMatchesPerTeam;

        if (totalTeamAppearances % 2 != 0) {

            throw new IllegalArgumentException(
                    "The selected league configuration cannot "
                    + "produce an equal match distribution "
                    + "for all participating teams.");
        }

        long totalLeagueMatches =
                totalTeamAppearances / 2;

        // Protect the integer-based response fields.
        if (leagueMatchesPerTeam > Integer.MAX_VALUE
                || totalLeagueMatches > Integer.MAX_VALUE) {

            throw new IllegalArgumentException(
                    "The calculated league match count "
                    + "exceeds the supported limit.");
        }

        return new LeagueMatchCountResult(
                totalTeams,
                normalizedLeagueFormat,
                skipCount,
                (int) leagueMatchesPerTeam,
                (int) totalLeagueMatches);
    }

    // ==========================================
    // VALIDATE TOTAL TEAMS
    // ==========================================

    private void validateTotalTeams(int totalTeams) {

        if (totalTeams < 2) {

            throw new IllegalArgumentException(
                    "At least two active tournament teams "
                    + "are required.");
        }
    }

    // ==========================================
    // NORMALIZE LEAGUE FORMAT
    // ==========================================

    private String normalizeLeagueFormat(
            String leagueFormat) {

        if (leagueFormat == null
                || leagueFormat.isBlank()) {

            throw new IllegalArgumentException(
                    "League format is required.");
        }

        return leagueFormat
                .trim()
                .toUpperCase(Locale.ROOT);
    }

    // ==========================================
    // VALIDATE OPPONENTS TO SKIP
    // ==========================================

    private int validateOpponentsToSkip(
            Integer opponentsToSkip) {

        if (opponentsToSkip == null) {

            throw new IllegalArgumentException(
                    "Opponents to skip is required.");
        }

        if (opponentsToSkip < 0) {

            throw new IllegalArgumentException(
                    "Opponents to skip cannot be negative.");
        }

        return opponentsToSkip;
    }

    // ==========================================
    // VALIDATE SINGLE AND DOUBLE ROUND ROBIN
    // ==========================================

    private void validateNoSkippedOpponents(
            String leagueFormat,
            int opponentsToSkip) {

        if (opponentsToSkip != 0) {

            throw new IllegalArgumentException(
                    "Opponents to skip must be zero for "
                            + leagueFormat + ".");
        }
    }

    // ==========================================
    // VALIDATE PARTIAL ROUND ROBIN
    // ==========================================

    private void validatePartialRoundRobin(
            int totalTeams,
            int opponentsToSkip) {

        if (totalTeams < 3) {

            throw new IllegalArgumentException(
                    "Partial Round Robin requires at least "
                    + "three participating teams.");
        }

        if (opponentsToSkip < 1) {

            throw new IllegalArgumentException(
                    "Partial Round Robin requires at least "
                    + "one opponent to skip.");
        }

        int maximumOpponentsToSkip =
                totalTeams - 2;

        if (opponentsToSkip > maximumOpponentsToSkip) {

            throw new IllegalArgumentException(
                    "Opponents to skip cannot exceed "
                            + maximumOpponentsToSkip
                            + " for "
                            + totalTeams
                            + " participating teams.");
        }
    }

    // ==========================================
    // IMMUTABLE CALCULATION RESULT
    // ==========================================

    public record LeagueMatchCountResult(

            int totalTeams,

            String leagueFormat,

            int opponentsToSkip,

            int leagueMatchesPerTeam,

            int totalLeagueMatches

    ) {
    }

}