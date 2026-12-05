package com.auction.matchschedule.engine;

import org.springframework.stereotype.Component;

import com.auction.matchschedule.enums.PlayoffFormat;

@Component
public class PlayoffMatchCountCalculator {

    // ==========================================
    // CALCULATE PLAYOFF MATCH REQUIREMENTS
    // ==========================================

    public PlayoffMatchCountResult calculate(
            int totalTeams,
            String playoffFormat) {

        validateTotalTeams(totalTeams);

        // Reuse existing playoff format logic.
        PlayoffFormat format =
                PlayoffFormat.fromValue(playoffFormat);

        // Validate participating team count.
        format.validateTeamCount(totalTeams);

        return new PlayoffMatchCountResult(
                totalTeams,
                format,
                format.getQualifyingTeamCount(),
                format.getPlayoffMatchCount(),
                format.hasPlayoffs());
    }

    // ==========================================
    // CALCULATE DYNAMIC PLAYOFF REQUIREMENTS
    // ==========================================

    public PlayoffMatchCountResult calculate(
            int totalTeams, String playoffFormat, int qualifyingTeamCount) {
        validateTotalTeams(totalTeams);
        PlayoffFormat format = PlayoffFormat.fromValue(playoffFormat);
        format.validateTeamCount(totalTeams, qualifyingTeamCount);
        return new PlayoffMatchCountResult(totalTeams, format,
                format.getQualifyingTeamCount(qualifyingTeamCount),
                format.getPlayoffMatchCount(qualifyingTeamCount),
                format.hasPlayoffs());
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
    // IMMUTABLE CALCULATION RESULT
    // ==========================================

    public record PlayoffMatchCountResult(

            int totalTeams,

            PlayoffFormat playoffFormat,

            int qualifyingTeamCount,

            int totalPlayoffMatches,

            boolean playoffsEnabled

    ) {
    }

}