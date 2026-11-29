package com.auction.matchschedule.engine;

import java.util.HashMap;
import java.util.Map;
import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Component;

import com.auction.matchschedule.engine.LeagueMatchCountCalculator.LeagueMatchCountResult;
import com.auction.matchschedule.engine.RoundRobinGenerator.RoundRobinMatch;
import com.auction.tournamentteam.entity.TournamentTeam;

@Component
public class LeaguePairingValidator {

    private final LeagueMatchCountCalculator
            leagueMatchCountCalculator;

    public LeaguePairingValidator(
            LeagueMatchCountCalculator
                    leagueMatchCountCalculator) {

        this.leagueMatchCountCalculator =
                leagueMatchCountCalculator;
    }

    // ==========================================
    // 1. VALIDATE GENERATED LEAGUE PAIRINGS
    // ==========================================

    public void validate(
            List<TournamentTeam> randomizedTeams,
            List<RoundRobinMatch> matches,
            String leagueFormat,
            Integer opponentsToSkip) {

        // ==========================================
        // VALIDATE INPUT
        // ==========================================

        validateInputs(randomizedTeams, matches);

        // ==========================================
        // CALCULATE EXPECTED MATCH COUNTS
        // ==========================================

        LeagueMatchCountResult expectedResult =
                leagueMatchCountCalculator.calculate(
                        randomizedTeams.size(),
                        leagueFormat,
                        opponentsToSkip);

        int expectedMatchesPerTeam =
                expectedResult.leagueMatchesPerTeam();

        int expectedTotalMatches =
                expectedResult.totalLeagueMatches();

        String normalizedLeagueFormat =
                expectedResult.leagueFormat();

        // ==========================================
        // VALIDATE TOTAL FIXTURE COUNT
        // ==========================================

        if (matches.size() != expectedTotalMatches) {

            throw new IllegalStateException(
                    "Invalid generated fixture count. Expected: "
                    + expectedTotalMatches
                    + ", Actual: "
                    + matches.size());
        }

        // ==========================================
        // INITIALIZE TEAM AND PAIRING COUNTS
        // ==========================================

        Map<UUID, Integer> teamMatchCounts =
                new HashMap<>();

        Map<String, Integer> pairingCounts =
                new HashMap<>();

        for (TournamentTeam team : randomizedTeams) {

            teamMatchCounts.put(team.getId(), 0);
        }

        int maximumMatchesPerPair =
                "DOUBLE_ROUND_ROBIN".equals(
                        normalizedLeagueFormat)
                        ? 2
                        : 1;

        // ==========================================
        // VALIDATE EACH GENERATED MATCH
        // ==========================================

        for (RoundRobinMatch match : matches) {

            if (match == null
                    || match.homeTeam() == null
                    || match.awayTeam() == null) {

                throw new IllegalStateException(
                        "Generated fixture contains invalid teams.");
            }

            UUID homeTeamId =
                    match.homeTeam().getId();

            UUID awayTeamId =
                    match.awayTeam().getId();

            // Validate tournament team IDs.

            if (homeTeamId == null
                    || awayTeamId == null) {

                throw new IllegalStateException(
                        "Generated fixture contains invalid team IDs.");
            }

            // Prevent unknown tournament teams.

            if (!teamMatchCounts.containsKey(homeTeamId)
                    || !teamMatchCounts.containsKey(awayTeamId)) {

                throw new IllegalStateException(
                        "Generated fixture references an "
                        + "unknown tournament team.");
            }

            // Prevent a team playing against itself.

            if (homeTeamId.equals(awayTeamId)) {

                throw new IllegalStateException(
                        "A team cannot play against itself: "
                        + homeTeamId);
            }

            // Count matches for both teams.

            teamMatchCounts.merge(
                    homeTeamId,
                    1,
                    Integer::sum);

            teamMatchCounts.merge(
                    awayTeamId,
                    1,
                    Integer::sum);

            // Create a direction-independent pairing key.

            String pairingKey =
                    buildPairingKey(
                            homeTeamId,
                            awayTeamId);

            int pairingCount =
                    pairingCounts.merge(
                            pairingKey,
                            1,
                            Integer::sum);

            // Prevent duplicate or excessive pairings.

            if (pairingCount > maximumMatchesPerPair) {

                throw new IllegalStateException(
                        "Duplicate or excessive league pairing: "
                        + pairingKey);
            }
        }

        // ==========================================
        // VALIDATE MATCH COUNT FOR EVERY TEAM
        // ==========================================

        for (Map.Entry<UUID, Integer> entry
                : teamMatchCounts.entrySet()) {

            if (entry.getValue() != expectedMatchesPerTeam) {

                throw new IllegalStateException(
                        "Invalid match count for team "
                        + entry.getKey()
                        + ". Expected: "
                        + expectedMatchesPerTeam
                        + ", Actual: "
                        + entry.getValue());
            }
        }
    }

    // ==========================================
    // 2. VALIDATE INPUT COLLECTIONS
    // ==========================================

    private void validateInputs(
            List<TournamentTeam> randomizedTeams,
            List<RoundRobinMatch> matches) {

        if (randomizedTeams == null
                || randomizedTeams.size() < 2) {

            throw new IllegalArgumentException(
                    "At least two tournament teams are required.");
        }

        if (randomizedTeams.stream()
                .anyMatch(team -> team == null)) {

            throw new IllegalArgumentException(
                    "Tournament team list cannot contain null values.");
        }

        if (randomizedTeams.stream()
                .anyMatch(team -> team.getId() == null)) {

            throw new IllegalArgumentException(
                    "Every tournament team must have a valid ID.");
        }

        long uniqueTeamCount =
                randomizedTeams.stream()
                        .map(TournamentTeam::getId)
                        .distinct()
                        .count();

        if (uniqueTeamCount != randomizedTeams.size()) {

            throw new IllegalArgumentException(
                    "Duplicate tournament teams are not allowed.");
        }

        if (matches == null || matches.isEmpty()) {

            throw new IllegalArgumentException(
                    "Generated league fixtures cannot be empty.");
        }
    }

    // ==========================================
    // 3. BUILD DIRECTION-INDEPENDENT PAIRING KEY
    // ==========================================

    private String buildPairingKey(
            UUID homeTeamId,
            UUID awayTeamId) {

        return homeTeamId.compareTo(awayTeamId) < 0
                ? homeTeamId + ":" + awayTeamId
                : awayTeamId + ":" + homeTeamId;
    }

}