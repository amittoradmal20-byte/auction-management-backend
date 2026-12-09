package com.auction.matchschedule.engine.group;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.SplittableRandom;
import java.util.UUID;

import org.springframework.stereotype.Component;

import com.auction.matchschedule.engine.group.model.FixturePositionPreference;
import com.auction.matchschedule.engine.group.model.GroupLeaguePairing;

/**
 * Builds preference-aware league fixture ordering.
 *
 * Existing scheduling behaviour is preserved when
 * no fixture preferences are supplied.
 */
@Component
public class PreferredFixtureOrderingEngine {

    // ==========================================
    // 1. SEARCH CONFIGURATION
    // ==========================================

    private static final int MAX_ATTEMPTS = 200;

    private static final long MAX_CANDIDATE_CHECKS =
            20_000_000L;

    // ==========================================
    // 2. DEPENDENCIES
    // ==========================================

    private final GroupFairMatchOrderingEngine
            fairOrderingEngine;

    // ==========================================
    // 3. CONSTRUCTOR
    // ==========================================

    public PreferredFixtureOrderingEngine(
            GroupFairMatchOrderingEngine fairOrderingEngine) {

        this.fairOrderingEngine = fairOrderingEngine;
    }

    // ==========================================
    // 4. ARRANGE LEAGUE FIXTURES
    // ==========================================

    public List<GroupLeaguePairing> arrange(

            List<GroupLeaguePairing> pairings,

            List<FixturePositionPreference> preferences,

            long randomSeed,

            int minimumGap) {

        if (pairings == null || minimumGap < 0) {

            throw new IllegalArgumentException(
                    "Valid pairings and minimum gap are required."
            );
        }

        // Preserve existing behaviour.

        if (preferences == null || preferences.isEmpty()) {

            return fairOrderingEngine.arrange(
                    pairings,
                    randomSeed,
                    minimumGap
            );
        }

        List<GroupLeaguePairing> canonical =
                new ArrayList<>(pairings);

        canonical.sort(
                Comparator.comparing(GroupLeaguePairing::groupId)
                        .thenComparing(GroupLeaguePairing::homeTeamId)
                        .thenComparing(GroupLeaguePairing::awayTeamId)
                        .thenComparingInt(GroupLeaguePairing::roundNumber)
        );

        Map<GroupLeaguePairing, FixturePositionPreference>
                preferenceIndex = buildPreferenceIndex(
                        canonical,
                        preferences
                );

        SplittableRandom seeds =
                new SplittableRandom(randomSeed);

        SearchBudget budget = new SearchBudget();

        List<GroupLeaguePairing> bestResult = null;

        int bestScore = -1;

        int optionalCount = (int) preferences.stream()
                .filter(preference -> !preference.mandatory())
                .count();

        for (int attempt = 0;
                attempt < MAX_ATTEMPTS;
                attempt++) {

            if (budget.exhausted()) {
                break;
            }

            List<GroupLeaguePairing> result = tryArrange(

                    canonical,

                    preferenceIndex,

                    minimumGap,

                    new SplittableRandom(seeds.nextLong()),

                    budget
            );

            if (result == null) {
                continue;
            }

            if (!mandatoryPreferencesSatisfied(
                    result,
                    preferences)) {

                continue;
            }

            int score = countSatisfiedOptionalPreferences(
                    result,
                    preferences
            );

            if (score > bestScore) {

                bestResult = result;

                bestScore = score;
            }

            if (score == optionalCount) {

                return List.copyOf(result);
            }
        }

        if (bestResult != null) {

            return List.copyOf(bestResult);
        }

        // Optional-only preferences must not prevent
        // ordinary schedule generation.

        boolean hasMandatory = preferences.stream()
                .anyMatch(FixturePositionPreference::mandatory);

        if (!hasMandatory) {

            return fairOrderingEngine.arrange(
                    pairings,
                    randomSeed,
                    minimumGap
            );
        }

        throw new IllegalStateException(
                "Unable to satisfy mandatory fixture preferences "
                + "within the scheduling search limit. "
                + "Consider widening the preferred position ranges."
        );
    }

    // ==========================================
    // 5. BUILD PREFERENCE INDEX
    // ==========================================

    private Map<GroupLeaguePairing, FixturePositionPreference>
            buildPreferenceIndex(

                    List<GroupLeaguePairing> pairings,

                    List<FixturePositionPreference> preferences) {

        Map<GroupLeaguePairing, FixturePositionPreference>
                index = new HashMap<>();

        for (FixturePositionPreference preference : preferences) {

            if (preference == null
                    || preference.maximumPosition() > pairings.size()) {

                throw new IllegalArgumentException(
                        "Invalid fixture preference."
                );
            }

            List<GroupLeaguePairing> matches = pairings.stream()

                    .filter(pairing -> preference.matches(
                            pairing.homeTeamId(),
                            pairing.awayTeamId()
                    ))

                    .toList();

            if (matches.size() != 1) {

                throw new IllegalArgumentException(
                        "Fixture preference must identify "
                        + "exactly one league pairing."
                );
            }

            if (index.putIfAbsent(
                    matches.getFirst(),
                    preference) != null) {

                throw new IllegalArgumentException(
                        "Duplicate fixture preference."
                );
            }
        }

        return index;
    }

    // ==========================================
    // 6. BUILD ONE CANDIDATE MATCH ORDER
    // ==========================================

    private List<GroupLeaguePairing> tryArrange(

            List<GroupLeaguePairing> canonical,

            Map<GroupLeaguePairing, FixturePositionPreference>
                    preferenceIndex,

            int minimumGap,

            SplittableRandom random,

            SearchBudget budget) {

        List<GroupLeaguePairing> remaining =
                new ArrayList<>(canonical);

        List<GroupLeaguePairing> ordered =
                new ArrayList<>(canonical.size());

        Map<UUID, Integer> lastAppearance =
                new HashMap<>();

        Map<UUID, Integer> teamPlayed =
                new HashMap<>();

        Map<UUID, Integer> groupPlayed =
                new HashMap<>();

        for (int position = 1;
                position <= canonical.size();
                position++) {

            int bestIndex = -1;

            long bestScore = Long.MIN_VALUE;

            int ties = 0;

            for (int i = 0; i < remaining.size(); i++) {

                if (!budget.consume()) {
                    return null;
                }

                GroupLeaguePairing pairing =
                        remaining.get(i);

                FixturePositionPreference preference =
                        preferenceIndex.get(pairing);

                // Enforce mandatory position ranges.

                if (preference != null
                        && preference.mandatory()
                        && !preference.allowsPosition(position)) {

                    continue;
                }

                // Enforce existing intervening match gap.

                if (!isTeamEligible(
                        pairing.homeTeamId(),
                        position,
                        minimumGap,
                        lastAppearance)

                        || !isTeamEligible(
                                pairing.awayTeamId(),
                                position,
                                minimumGap,
                                lastAppearance)) {

                    continue;
                }

                // Check whether remaining mandatory fixtures
                // can still occupy unique future positions.

                if (!futurePositionsAvailable(
                        remaining,
                        pairing,
                        preferenceIndex,
                        position,
                        budget)) {

                    continue;
                }

                long score = calculateScore(

                        pairing,

                        preference,

                        position,

                        teamPlayed,

                        groupPlayed
                );

                if (score > bestScore) {

                    bestIndex = i;

                    bestScore = score;

                    ties = 1;

                } else if (score == bestScore
                        && random.nextInt(++ties) == 0) {

                    bestIndex = i;
                }
            }

            if (bestIndex < 0) {

                return null;
            }

            GroupLeaguePairing selected =
                    remaining.remove(bestIndex);

            ordered.add(selected);

            updateTeamAppearance(
                    selected.homeTeamId(),
                    position,
                    lastAppearance,
                    teamPlayed
            );

            updateTeamAppearance(
                    selected.awayTeamId(),
                    position,
                    lastAppearance,
                    teamPlayed
            );

            groupPlayed.merge(
                    selected.groupId(),
                    1,
                    Integer::sum
            );
        }

        return ordered;
    }

    // ==========================================
    // 7. VALIDATE FUTURE POSITION AVAILABILITY
    // ==========================================

    private boolean futurePositionsAvailable(

            List<GroupLeaguePairing> remaining,

            GroupLeaguePairing selected,

            Map<GroupLeaguePairing, FixturePositionPreference>
                    preferenceIndex,

            int currentPosition,

            SearchBudget budget) {

        List<FixturePositionPreference> pending =
                new ArrayList<>();

        for (GroupLeaguePairing pairing : remaining) {

            if (!budget.consume()) {
                return false;
            }

            if (pairing.equals(selected)) {
                continue;
            }

            FixturePositionPreference preference =
                    preferenceIndex.get(pairing);

            if (preference != null
                    && preference.mandatory()) {

                pending.add(preference);
            }
        }

        pending.sort(
                Comparator.comparingInt(
                        FixturePositionPreference::maximumPosition
                )
                .thenComparingInt(
                        FixturePositionPreference::minimumPosition
                )
        );

        java.util.Set<Integer> reserved =
                new java.util.HashSet<>();

        for (FixturePositionPreference preference : pending) {

            boolean available = false;

            long start = Math.max(
                    (long) currentPosition + 1,
                    preference.minimumPosition()
            );

            for (long position = start;
                    position <= preference.maximumPosition();
                    position++) {

                if (!budget.consume()) {
                    return false;
                }

                if (reserved.add((int) position)) {

                    available = true;

                    break;
                }
            }

            if (!available) {
                return false;
            }
        }

        return true;
    }

    // ==========================================
    // 8. CALCULATE FIXTURE PRIORITY
    // ==========================================

    private long calculateScore(

            GroupLeaguePairing pairing,

            FixturePositionPreference preference,

            int position,

            Map<UUID, Integer> teamPlayed,

            Map<UUID, Integer> groupPlayed) {

        long score = 0;

        if (preference != null
                && preference.allowsPosition(position)) {

            if (preference.mandatory()) {

                score += 1_000_000_000L;

                score -= (long) preference.maximumPosition()
                        - position;

            } else {

                score += 1_000_000L;
            }
        }

        // Prefer teams with fewer completed allocations.

        score -= 100L * teamPlayed.getOrDefault(
                pairing.homeTeamId(),
                0
        );

        score -= 100L * teamPlayed.getOrDefault(
                pairing.awayTeamId(),
                0
        );

        // Maintain group-wise distribution.

        score -= groupPlayed.getOrDefault(
                pairing.groupId(),
                0
        );

        return score;
    }

    // ==========================================
    // 9. CHECK MINIMUM INTERVENING MATCHES
    // ==========================================

    private boolean isTeamEligible(

            UUID teamId,

            int position,

            int minimumGap,

            Map<UUID, Integer> lastAppearance) {

        Integer previous =
                lastAppearance.get(teamId);

        return previous == null
                || (long) position - previous - 1 >= minimumGap;
    }

    // ==========================================
    // 10. UPDATE TEAM APPEARANCE
    // ==========================================

    private void updateTeamAppearance(

            UUID teamId,

            int position,

            Map<UUID, Integer> lastAppearance,

            Map<UUID, Integer> teamPlayed) {

        lastAppearance.put(
                teamId,
                position
        );

        teamPlayed.merge(
                teamId,
                1,
                Integer::sum
        );
    }

    // ==========================================
    // 11. VALIDATE MANDATORY PREFERENCES
    // ==========================================

    private boolean mandatoryPreferencesSatisfied(

            List<GroupLeaguePairing> ordered,

            List<FixturePositionPreference> preferences) {

        for (FixturePositionPreference preference : preferences) {

            if (preference.mandatory()
                    && !isPreferenceSatisfied(
                            ordered,
                            preference)) {

                return false;
            }
        }

        return true;
    }

    // ==========================================
    // 12. COUNT SATISFIED OPTIONAL PREFERENCES
    // ==========================================

    private int countSatisfiedOptionalPreferences(

            List<GroupLeaguePairing> ordered,

            List<FixturePositionPreference> preferences) {

        int count = 0;

        for (FixturePositionPreference preference : preferences) {

            if (!preference.mandatory()
                    && isPreferenceSatisfied(
                            ordered,
                            preference)) {

                count++;
            }
        }

        return count;
    }

    // ==========================================
    // 13. CHECK INDIVIDUAL PREFERENCE
    // ==========================================

    private boolean isPreferenceSatisfied(

            List<GroupLeaguePairing> ordered,

            FixturePositionPreference preference) {

        for (int i = 0; i < ordered.size(); i++) {

            GroupLeaguePairing pairing =
                    ordered.get(i);

            if (preference.matches(
                    pairing.homeTeamId(),
                    pairing.awayTeamId())) {

                return preference.allowsPosition(i + 1);
            }
        }

        return false;
    }

    // ==========================================
    // 14. SEARCH RESOURCE PROTECTION
    // ==========================================

    private static final class SearchBudget {

        private long checks;

        private boolean consume() {

            if (exhausted()) {
                return false;
            }

            checks++;

            return true;
        }

        private boolean exhausted() {

            return checks >= MAX_CANDIDATE_CHECKS;
        }
    }

}