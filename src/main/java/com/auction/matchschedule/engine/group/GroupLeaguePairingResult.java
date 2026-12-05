package com.auction.matchschedule.engine.group;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import com.auction.matchschedule.engine.group.model.GroupPairingInput;
import com.auction.matchschedule.engine.group.model.GroupLeaguePairing;
import com.auction.matchschedule.engine.group.model.GroupLeaguePairingSummary;

/**
 * Combined single round-robin pairing result. Collections are immutable;
 * referenced team entities must not be modified by consumers.
 * Detailed pairing and round validation belongs to the pairing validator.
 */
public record GroupLeaguePairingResult(
        UUID tournamentId,
        UUID groupConfigurationId,
        long groupConfigurationVersion,
        long randomSeed,
        List<GroupPairingInput> randomizedGroups,
        List<GroupLeaguePairing> pairings,
        List<GroupLeaguePairingSummary> groupSummaries) {

    // ==========================================
    // 1. VALIDATE AND COPY RESULT
    // ==========================================

    public GroupLeaguePairingResult {
        GroupLeaguePairingRequest snapshot = new GroupLeaguePairingRequest(
                tournamentId, groupConfigurationId, groupConfigurationVersion,
                randomSeed, randomizedGroups);
        randomizedGroups = snapshot.groups();
        pairings = copyRequired(pairings, "Pairings");
        groupSummaries = copyRequired(groupSummaries, "Group summaries");

        Map<UUID, GroupPairingInput> groupsById = new HashMap<>();
        for (GroupPairingInput group : randomizedGroups) {
            groupsById.put(group.groupId(), group);
        }

        Map<UUID, Integer> counts = new HashMap<>();
        for (GroupLeaguePairing pairing : pairings) {
            if (!groupsById.containsKey(pairing.groupId())) {
                throw new IllegalArgumentException("Pairing references an unknown group.");
            }
            counts.merge(pairing.groupId(), 1, Math::addExact);
        }

        Set<UUID> summarizedGroups = new HashSet<>();
        for (GroupLeaguePairingSummary summary : groupSummaries) {
            GroupPairingInput group = groupsById.get(summary.groupId());
            if (group == null || !summarizedGroups.add(summary.groupId())) {
                throw new IllegalArgumentException("Unknown or duplicate group summary.");
            }
            if (!group.groupName().equals(summary.groupName())
                    || group.totalTeams() != summary.totalTeams()
                    || counts.getOrDefault(summary.groupId(), 0)
                            != summary.totalLeagueMatches()) {
                throw new IllegalArgumentException(
                        "Inconsistent pairing summary for group " + group.groupName());
            }
        }
        if (summarizedGroups.size() != randomizedGroups.size()) {
            throw new IllegalArgumentException("Every group requires exactly one summary.");
        }
    }

    // ==========================================
    // 2. DERIVED RESULT COUNTS
    // ==========================================

    public int totalGroups() {
        return randomizedGroups.size();
    }

    public int totalTeams() {
        int total = 0;
        for (GroupPairingInput group : randomizedGroups) {
            total = Math.addExact(total, group.totalTeams());
        }
        return total;
    }

    public int totalLeagueMatches() {
        return pairings.size();
    }

    // ==========================================
    // 3. DEFENSIVE COLLECTION COPYING
    // ==========================================

    private static <T> List<T> copyRequired(List<T> values, String name) {
        if (values == null || values.stream().anyMatch(value -> value == null)) {
            throw new IllegalArgumentException(name + " must not be null or contain null entries.");
        }
        return List.copyOf(values);
    }
}
