package com.auction.matchschedule.engine.group;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import org.springframework.stereotype.Component;

import com.auction.matchschedule.dto.request.FixturePreferenceRequest;
import com.auction.matchschedule.engine.group.model.FixturePositionPreference;
import com.auction.matchschedule.engine.group.model.GroupLeaguePairing;
import com.auction.matchschedule.enums.FixturePreferenceType;

/**
 * Validates and normalizes optional league fixture
 * position preferences.
 */
@Component
public class FixturePreferenceValidator {

    // ==========================================
    // 1. VALIDATE AND NORMALIZE PREFERENCES
    // ==========================================

    public List<FixturePositionPreference> validate(

            List<FixturePreferenceRequest> requests,

            List<GroupLeaguePairing> pairings) {

        if (requests == null || requests.isEmpty()) {

            return List.of();
        }

        if (pairings == null || pairings.isEmpty()) {

            throw new IllegalArgumentException(
                    "League pairings are required "
                    + "to validate fixture preferences."
            );
        }

        int totalLeagueMatches = pairings.size();

        List<FixturePositionPreference> preferences =
                new ArrayList<>();

        Set<TeamPair> seenPairs = new HashSet<>();

        for (FixturePreferenceRequest request : requests) {

            FixturePositionPreference preference =
                    normalize(
                            request,
                            totalLeagueMatches
                    );

            validatePairingExists(
                    preference,
                    pairings
            );

            TeamPair pair = new TeamPair(
                    preference.team1Id(),
                    preference.team2Id()
            );

            if (!seenPairs.add(pair)) {

                throw new IllegalArgumentException(
                        "Duplicate fixture preference for teams: "
                        + pair.first()
                        + " and "
                        + pair.second()
                );
            }

            preferences.add(preference);
        }

        validateMandatoryPositionAvailability(
                preferences,
                totalLeagueMatches
        );

        return List.copyOf(preferences);
    }

    // ==========================================
    // 2. NORMALIZE INDIVIDUAL PREFERENCE
    // ==========================================

    private FixturePositionPreference normalize(

            FixturePreferenceRequest request,

            int totalLeagueMatches) {

        if (request == null) {

            throw new IllegalArgumentException(
                    "Fixture preference cannot be null."
            );
        }

        UUID team1Id = request.getTeam1Id();

        UUID team2Id = request.getTeam2Id();

        FixturePreferenceType type =
                request.getPreferenceType();

        Integer minimum = request.getMinimumPosition();

        Integer maximum = request.getMaximumPosition();

        Boolean mandatory = request.getMandatory();

        if (team1Id == null || team2Id == null) {

            throw new IllegalArgumentException(
                    "Both team IDs are required."
            );
        }

        if (team1Id.equals(team2Id)) {

            throw new IllegalArgumentException(
                    "A team cannot play against itself."
            );
        }

        if (type == null) {

            throw new IllegalArgumentException(
                    "Fixture preference type is required."
            );
        }

        if (mandatory == null) {

            throw new IllegalArgumentException(
                    "Fixture preference priority is required."
            );
        }

        if (minimum == null || minimum < 1) {

            throw new IllegalArgumentException(
                    "Minimum match position must be at least 1."
            );
        }

        if (type == FixturePreferenceType.EXACT_MATCH_POSITION) {

            if (maximum != null && !maximum.equals(minimum)) {

                throw new IllegalArgumentException(
                        "Exact match position cannot have "
                        + "different minimum and maximum positions."
                );
            }

            maximum = minimum;

        } else if (
                type == FixturePreferenceType.MATCH_POSITION_RANGE) {

            if (maximum == null) {

                throw new IllegalArgumentException(
                        "Maximum match position is required "
                        + "for a match position range."
                );
            }

        } else {

            throw new IllegalArgumentException(
                    "Unsupported fixture preference type."
            );
        }

        if (maximum < minimum) {

            throw new IllegalArgumentException(
                    "Maximum match position cannot be "
                    + "less than minimum match position."
            );
        }

        if (maximum > totalLeagueMatches) {

            throw new IllegalArgumentException(
                    "Preferred match position cannot exceed "
                    + "total league matches: "
                    + totalLeagueMatches
            );
        }

        return new FixturePositionPreference(

                team1Id,

                team2Id,

                minimum,

                maximum,

                mandatory
        );
    }

    // ==========================================
    // 3. VALIDATE LEAGUE PAIRING EXISTS
    // ==========================================

    private void validatePairingExists(

            FixturePositionPreference preference,

            List<GroupLeaguePairing> pairings) {

        long matchingPairings = pairings.stream()

                .filter(pairing -> preference.matches(

                        pairing.homeTeamId(),

                        pairing.awayTeamId()
                ))

                .count();

        if (matchingPairings != 1) {

            throw new IllegalArgumentException(
                    "Fixture preference must identify exactly "
                    + "one existing group league pairing. Teams: "
                    + preference.team1Id()
                    + " and "
                    + preference.team2Id()
            );
        }
    }

    // ==========================================
    // 4. VALIDATE MANDATORY POSITION AVAILABILITY
    // ==========================================

    private void validateMandatoryPositionAvailability(

            List<FixturePositionPreference> preferences,

            int totalLeagueMatches) {

        List<FixturePositionPreference> mandatoryPreferences =
                preferences.stream()

                        .filter(
                                FixturePositionPreference::mandatory
                        )

                        .sorted(
                                Comparator.comparingInt(
                                        FixturePositionPreference
                                                ::maximumPosition
                                )
                                .thenComparingInt(
                                        FixturePositionPreference
                                                ::minimumPosition
                                )
                        )

                        .toList();

        Set<Integer> reservedPositions = new HashSet<>();

        for (FixturePositionPreference preference
                : mandatoryPreferences) {

            boolean positionAvailable = false;

            for (long position = preference.minimumPosition();

                    position <= preference.maximumPosition();

                    position++) {

                if (reservedPositions.add((int) position)) {

                    positionAvailable = true;

                    break;
                }
            }

            if (!positionAvailable) {

                throw new IllegalArgumentException(
                        "Mandatory fixture preferences conflict. "
                        + "No unique position is available within "
                        + preference.minimumPosition()
                        + " to "
                        + preference.maximumPosition()
                        + ". Total league matches: "
                        + totalLeagueMatches
                );
            }
        }
    }

    // ==========================================
    // 5. INTERNAL TEAM PAIR KEY
    // ==========================================

    private record TeamPair(

            UUID first,

            UUID second

    ) {
    }

}