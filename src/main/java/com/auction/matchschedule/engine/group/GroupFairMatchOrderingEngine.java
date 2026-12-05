package com.auction.matchschedule.engine.group;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.SplittableRandom;
import java.util.UUID;

import org.springframework.stereotype.Component;

import com.auction.matchschedule.engine.group.model.GroupLeaguePairing;

@Component
public class GroupFairMatchOrderingEngine {

    // ==========================================
    // 1. SEARCH RESOURCE LIMITS
    // ==========================================
    private static final int MAX_ATTEMPTS = 100;
    private static final long MAX_CANDIDATE_CHECKS = 20_000_000L;

    // ==========================================
    // 2. ARRANGE GROUP LEAGUE PAIRINGS
    // ==========================================
    public List<GroupLeaguePairing> arrange(
            GroupLeaguePairingResult result, int minimumGap) {
        if (result == null) {
            throw new IllegalArgumentException("Group pairing result is required.");
        }
        return arrange(result.pairings(), result.randomSeed(), minimumGap);
    }

    public List<GroupLeaguePairing> arrange(
            List<GroupLeaguePairing> pairings, long randomSeed, int minimumGap) {
        if (pairings == null || minimumGap < 0) {
            throw new IllegalArgumentException("Pairings and a nonnegative match gap are required.");
        }
        if (pairings.isEmpty()) {
            return List.of();
        }
        Map<UUID, Integer> teamTotals = new HashMap<>();
        Map<UUID, Integer> groupTotals = new HashMap<>();
        validateAndCount(pairings, teamTotals, groupTotals);
        int size = pairings.size();
        for (int count : teamTotals.values()) {
            if (1L + (count - 1L) * (minimumGap + 1L) > size) {
                throw new IllegalStateException("Minimum intervening match requirement is impossible for a team.");
            }
        }
        List<GroupLeaguePairing> canonical = new ArrayList<>(pairings);
        canonical.sort(Comparator.comparing(GroupLeaguePairing::groupId)
                .thenComparing(GroupLeaguePairing::homeTeamId)
                .thenComparing(GroupLeaguePairing::awayTeamId)
                .thenComparingInt(GroupLeaguePairing::roundNumber));
        SplittableRandom seeds = new SplittableRandom(randomSeed);
        SearchBudget budget = new SearchBudget();
        for (int attempt = 0; attempt < MAX_ATTEMPTS; attempt++) {
            List<GroupLeaguePairing> ordered = tryArrange(canonical, teamTotals,
                    groupTotals, minimumGap, new SplittableRandom(seeds.nextLong()), budget);
            if (ordered != null) {
                return List.copyOf(ordered);
            }
        }
        throw new IllegalStateException("Unable to find a group match ordering within the retry limit. "
                + "The requested gap may be infeasible.");
    }

    // ==========================================
    // 3. VALIDATE PAIRINGS AND COUNT APPEARANCES
    // ==========================================
    private void validateAndCount(List<GroupLeaguePairing> pairings,
            Map<UUID, Integer> teamTotals, Map<UUID, Integer> groupTotals) {
        Set<PairKey> seen = new HashSet<>();
        Map<UUID, UUID> teamGroups = new HashMap<>();
        for (GroupLeaguePairing pairing : pairings) {
            if (pairing == null) {
                throw new IllegalArgumentException("Pairings cannot contain null entries.");
            }
            UUID home = pairing.homeTeamId();
            UUID away = pairing.awayTeamId();
            UUID group = pairing.groupId();
            if (home == null || away == null || home.equals(away)) {
                throw new IllegalArgumentException("Invalid pairing teams.");
            }
            PairKey key = home.compareTo(away) < 0 ? new PairKey(home, away) : new PairKey(away, home);
            if (!seen.add(key)) {
                throw new IllegalArgumentException("Duplicate single round-robin pairing.");
            }
            for (UUID team : List.of(home, away)) {
                UUID previous = teamGroups.putIfAbsent(team, group);
                if (previous != null && !previous.equals(group)) {
                    throw new IllegalArgumentException("A team cannot belong to multiple pairing groups.");
                }
                teamTotals.merge(team, 1, Math::addExact);
            }
            groupTotals.merge(group, 1, Math::addExact);
        }
    }

    // ==========================================
    // 4. BUILD ONE DETERMINISTIC GREEDY ORDER
    // ==========================================
    private List<GroupLeaguePairing> tryArrange(List<GroupLeaguePairing> canonical,
            Map<UUID, Integer> teamTotals, Map<UUID, Integer> groupTotals,
            int minimumGap, SplittableRandom random, SearchBudget budget) {
        List<GroupLeaguePairing> remaining = new ArrayList<>(canonical);
        List<GroupLeaguePairing> ordered = new ArrayList<>(canonical.size());
        Map<UUID, Integer> teamPlayed = new HashMap<>();
        Map<UUID, Integer> groupPlayed = new HashMap<>();
        Map<UUID, Integer> lastAppearance = new HashMap<>();
        while (!remaining.isEmpty()) {
            int position = ordered.size();
            int bestIndex = -1;
            double bestTeam = Double.POSITIVE_INFINITY;
            double bestGroup = Double.POSITIVE_INFINITY;
            int ties = 0;
            for (int i = 0; i < remaining.size(); i++) {
                budget.check();
                GroupLeaguePairing candidate = remaining.get(i);
                UUID home = candidate.homeTeamId();
                UUID away = candidate.awayTeamId();
                if (!eligible(home, position, minimumGap, lastAppearance)
                        || !eligible(away, position, minimumGap, lastAppearance)) {
                    continue;
                }
                double teamScore = (teamPlayed.getOrDefault(home, 0) + 1.0) / teamTotals.get(home)
                        + (teamPlayed.getOrDefault(away, 0) + 1.0) / teamTotals.get(away);
                double groupScore = (groupPlayed.getOrDefault(candidate.groupId(), 0) + 1.0)
                        / groupTotals.get(candidate.groupId());
                int comparison = Double.compare(teamScore, bestTeam);
                if (comparison == 0) {
                    comparison = Double.compare(groupScore, bestGroup);
                }
                if (comparison < 0) {
                    bestIndex = i;
                    bestTeam = teamScore;
                    bestGroup = groupScore;
                    ties = 1;
                } else if (comparison == 0 && random.nextInt(++ties) == 0) {
                    bestIndex = i;
                }
            }
            if (bestIndex < 0) {
                return null;
            }
            GroupLeaguePairing selected = remaining.remove(bestIndex);
            ordered.add(selected);
            for (UUID team : List.of(selected.homeTeamId(), selected.awayTeamId())) {
                teamPlayed.merge(team, 1, Math::addExact);
                lastAppearance.put(team, position);
            }
            groupPlayed.merge(selected.groupId(), 1, Math::addExact);
        }
        return ordered;
    }

    // ==========================================
    // 5. ENFORCE MINIMUM INTERVENING MATCHES
    // ==========================================
    private boolean eligible(UUID team, int position, int minimumGap,
            Map<UUID, Integer> lastAppearance) {
        Integer previous = lastAppearance.get(team);
        return previous == null || (long) position - previous - 1 >= minimumGap;
    }

    // ==========================================
    // 6. INTERNAL SEARCH MODELS
    // ==========================================
    private record PairKey(UUID first, UUID second) { }

    private static final class SearchBudget {
        private long checks;
        private void check() {
            if (++checks > MAX_CANDIDATE_CHECKS) {
                throw new IllegalStateException("Group ordering search resource limit exceeded.");
            }
        }
    }
}
