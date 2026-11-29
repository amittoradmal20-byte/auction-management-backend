
package com.auction.matchschedule.validator;

import java.util.Locale;
import java.util.Objects;

import org.springframework.stereotype.Component;

import com.auction.matchschedule.dto.request.MatchScheduleCreateRequest;
import com.auction.matchschedule.enums.PlayoffFormat;

@Component
public class MatchScheduleConfigurationValidator {

    // ==========================================
    // 1. VALIDATE SCHEDULE CONFIGURATION
    // ==========================================

    public void validateScheduleConfiguration(
            MatchScheduleCreateRequest request) {

        if (request == null) {
            throw new IllegalArgumentException(
                    "Match schedule request is required.");
        }

        if (request.getTournamentId() == null) {
            throw new IllegalArgumentException(
                    "Tournament ID is required.");
        }

        if (request.getSchedulingType() == null) {
            throw new IllegalArgumentException(
                    "Scheduling type is required.");
        }

        // Validate league configuration.

        validateLeagueConfiguration(
                request.getLeagueFormat(),
                request.getOpponentsToSkip());

        // Validate playoff configuration.

        validatePlayoffConfiguration(
                request.getPlayoffFormat());

        // Validate schedule date range.

        if (request.getStartDate() == null
                || request.getEndDate() == null
                || request.getStartDate()
                        .isAfter(request.getEndDate())) {

            throw new IllegalArgumentException(
                    "Invalid schedule start date or end date.");
        }

        // Validate daily playing time.

        if (request.getDailyStartTime() == null
                || request.getDailyEndTime() == null
                || !request.getDailyStartTime()
                        .isBefore(request.getDailyEndTime())) {

            throw new IllegalArgumentException(
                    "Daily start time must be before end time.");
        }

        // Validate excluded dates.

        if (request.getExcludedDates() != null
                && request.getExcludedDates()
                        .stream()
                        .anyMatch(Objects::isNull)) {

            throw new IllegalArgumentException(
                    "Excluded dates cannot contain null.");
        }
    }

    // ==========================================
    // 2. VALIDATE LEAGUE CONFIGURATION
    // ==========================================

    public String validateLeagueConfiguration(
            String leagueFormat,
            Integer opponentsToSkip) {

        if (leagueFormat == null || leagueFormat.isBlank()) {

            throw new IllegalArgumentException(
                    "League format is required.");
        }

        String normalizedLeagueFormat =
                leagueFormat.trim()
                        .toUpperCase(Locale.ROOT);

        if (opponentsToSkip == null
                || opponentsToSkip < 0) {

            throw new IllegalArgumentException(
                    "Opponents to skip must be zero or positive.");
        }

        switch (normalizedLeagueFormat) {

            case "SINGLE_ROUND_ROBIN":
            case "DOUBLE_ROUND_ROBIN":

                if (opponentsToSkip != 0) {

                    throw new IllegalArgumentException(
                            "Opponents to skip must be zero for "
                                    + normalizedLeagueFormat + ".");
                }

                break;

            case "PARTIAL_ROUND_ROBIN":

                if (opponentsToSkip < 1) {

                    throw new IllegalArgumentException(
                            "Opponents to skip must be at least 1 "
                                    + "for Partial Round Robin.");
                }

                break;

            default:

                throw new IllegalArgumentException(
                        "Unsupported league format: "
                                + normalizedLeagueFormat);
        }

        return normalizedLeagueFormat;
    }

    // ==========================================
    // 3. VALIDATE PLAYOFF CONFIGURATION
    // ==========================================

    public PlayoffFormat validatePlayoffConfiguration(
            String playoffFormat) {

        return PlayoffFormat.fromValue(playoffFormat);
    }

    // ==========================================
    // 4. VALIDATE PLAYOFF TEAM COUNT
    // ==========================================

    public void validatePlayoffTeamCount(
            PlayoffFormat playoffFormat,
            int totalTeams) {

        playoffFormat.validateTeamCount(totalTeams);
    }

    // ==========================================
    // 5. VALIDATE PARTIAL ROUND ROBIN TEAM COUNT
    // ==========================================

    public void validatePartialRoundRobinTeamCount(
            int totalTeams,
            Integer opponentsToSkip) {

        if (totalTeams < 3) {

            throw new IllegalArgumentException(
                    "At least three active teams are required "
                            + "for Partial Round Robin.");
        }

        if (opponentsToSkip == null
                || opponentsToSkip < 1) {

            throw new IllegalArgumentException(
                    "Opponents to skip must be at least 1.");
        }

        int maximumOpponentsToSkip = totalTeams - 2;

        if (opponentsToSkip > maximumOpponentsToSkip) {

            throw new IllegalArgumentException(
                    "Opponents to skip cannot exceed "
                            + maximumOpponentsToSkip
                            + " for "
                            + totalTeams
                            + " active teams.");
        }

        int matchesPerTeam =
                totalTeams - 1 - opponentsToSkip;

        long totalAppearances =
                (long) totalTeams * matchesPerTeam;

        if (totalAppearances % 2 != 0) {

            throw new IllegalArgumentException(
                    "Invalid Partial Round Robin configuration. "
                            + totalTeams
                            + " teams cannot each play "
                            + matchesPerTeam
                            + " matches equally. "
                            + "Please change the opponents to skip.");
        }
    }

    // ==========================================
    // 6. VALIDATE MINIMUM MATCH GAP
    // ==========================================

    public void validateMinimumMatchGap(
            Integer minimumGap) {

        if (minimumGap == null || minimumGap < 1) {

            throw new IllegalArgumentException(
                    "Minimum matches between appearances "
                            + "must be at least 1 for the current "
                            + "fairness ordering engine.");
        }
    }
}
