package com.auction.matchschedule.engine.group;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import org.springframework.stereotype.Component;

import com.auction.matchschedule.engine.group.model.GroupPairingInput;
import com.auction.matchschedule.engine.group.model.GroupLeaguePairing;
import com.auction.matchschedule.engine.group.model.GroupLeaguePairingSummary;

/** Validates group membership and single round-robin result integrity. */
@Component
public class GroupLeaguePairingValidator {

    // ==========================================
    // 1. VALIDATE REQUEST AND RESULT
    // ==========================================

    public void validate(GroupLeaguePairingRequest request,
                         GroupLeaguePairingResult result) {
        if (request == null || result == null) {
            throw new IllegalArgumentException("Pairing request and result are required.");
        }
        require(request.tournamentId().equals(result.tournamentId())
                && request.groupConfigurationId().equals(result.groupConfigurationId())
                && request.groupConfigurationVersion() == result.groupConfigurationVersion()
                && request.randomSeed() == result.randomSeed(),
                "Pairing result identity differs from request.");

        Map<UUID, GroupPairingInput> original = indexGroups(request.groups());
        Map<UUID, GroupPairingInput> generated = indexGroups(result.randomizedGroups());
        require(original.keySet().equals(generated.keySet()), "Group IDs changed.");
        Map<UUID, GroupState> states = new HashMap<>();
        long expectedTotal = 0;
        for (GroupPairingInput group : original.values()) {
            GroupPairingInput output = generated.get(group.groupId());
            Set<UUID> members = teamIds(group);
            require(group.groupName().equals(output.groupName())
                    && group.displayOrder() == output.displayOrder()
                    && members.equals(teamIds(output)),
                    "Group metadata or membership changed: " + group.groupId());
            GroupState state = new GroupState(group, members);
            states.put(group.groupId(), state);
            expectedTotal += state.expectedMatches;
            require(expectedTotal <= Integer.MAX_VALUE, "Combined match count exceeds supported limit.");
        }
        require(result.totalLeagueMatches() == expectedTotal, "Incorrect combined match count.");
        require(result.totalTeams() == request.totalTeams(), "Incorrect combined team count.");

        for (GroupLeaguePairing pairing : result.pairings()) {
            GroupState state = states.get(pairing.groupId());
            require(state != null, "Unknown pairing group: " + pairing.groupId());
            validatePairing(state, pairing);
        }
        Set<UUID> summarized = new HashSet<>();
        for (GroupLeaguePairingSummary summary : result.groupSummaries()) {
            GroupState state = states.get(summary.groupId());
            require(state != null && summarized.add(summary.groupId()), "Unknown or duplicate summary.");
            validateSummary(state, summary);
        }
        require(summarized.equals(original.keySet()), "Missing group summaries.");
    }

    // ==========================================
    // 2. VALIDATE INDIVIDUAL PAIRING AND ROUND
    // ==========================================

    private void validatePairing(GroupState state, GroupLeaguePairing pairing) {
        UUID home = pairing.homeTeamId();
        UUID away = pairing.awayTeamId();
        require(home != null && away != null && !home.equals(away), "Invalid or self pairing.");
        require(state.members.contains(home) && state.members.contains(away),
                "Cross-group or unknown team in group " + pairing.groupId());
        int round = pairing.roundNumber();
        require(round >= 1 && round <= state.expectedRounds, "Invalid group round: " + round);
        require(state.pairs.add(TeamPair.of(home, away)), "Duplicate league pairing.");
        Set<UUID> participants = state.roundParticipants.computeIfAbsent(round, key -> new HashSet<>());
        require(participants.add(home) && participants.add(away), "Team appears twice in group round " + round);
        state.appearances.merge(home, 1, Math::addExact);
        state.appearances.merge(away, 1, Math::addExact);
    }

    // ==========================================
    // 3. VALIDATE GROUP SUMMARY AND COMPLETENESS
    // ==========================================

    private void validateSummary(GroupState state, GroupLeaguePairingSummary summary) {
        int n = state.members.size();
        require(summary.groupName().equals(state.group.groupName())
                && summary.totalTeams() == n
                && summary.matchesPerTeam() == n - 1
                && summary.totalRounds() == state.expectedRounds
                && summary.totalLeagueMatches() == state.expectedMatches,
                "Incorrect group summary: " + summary.groupId());
        require(state.pairs.size() == state.expectedMatches, "Incomplete group pairings.");
        for (UUID team : state.members) {
            require(state.appearances.getOrDefault(team, 0) == n - 1, "Incorrect team match count: " + team);
        }
        for (int round = 1; round <= state.expectedRounds; round++) {
            Set<UUID> participants = state.roundParticipants.get(round);
            require(participants != null && participants.size() == 2 * (n / 2),
                    "Incomplete group round: " + round);
        }
    }

    // ==========================================
    // 4. GROUP AND TEAM ID HELPERS
    // ==========================================

    private Map<UUID, GroupPairingInput> indexGroups(java.util.List<GroupPairingInput> groups) {
        Map<UUID, GroupPairingInput> indexed = new HashMap<>();
        Set<UUID> allTeams = new HashSet<>();
        for (GroupPairingInput group : groups) {
            require(indexed.putIfAbsent(group.groupId(), group) == null, "Duplicate group ID.");
            for (UUID id : teamIds(group)) {
                require(allTeams.add(id), "Duplicate team across groups: " + id);
            }
        }
        return indexed;
    }

    private Set<UUID> teamIds(GroupPairingInput group) {
        Set<UUID> ids = new HashSet<>();
        for (var team : group.teams()) {
            require(team != null && team.getId() != null, "Invalid allocated team.");
            require(ids.add(team.getId()), "Duplicate allocated team.");
        }
        return ids;
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new IllegalStateException(message);
        }
    }

    // ==========================================
    // 5. INTERNAL VALIDATION STATE
    // ==========================================

    private record TeamPair(UUID first, UUID second) {
        static TeamPair of(UUID a, UUID b) {
            return a.compareTo(b) < 0 ? new TeamPair(a, b) : new TeamPair(b, a);
        }
    }

    private static final class GroupState {
        private final GroupPairingInput group;
        private final Set<UUID> members;
        private final int expectedRounds;
        private final long expectedMatches;
        private final Set<TeamPair> pairs = new HashSet<>();
        private final Map<Integer, Set<UUID>> roundParticipants = new HashMap<>();
        private final Map<UUID, Integer> appearances = new HashMap<>();

        private GroupState(GroupPairingInput group, Set<UUID> members) {
            this.group = group;
            this.members = members;
            int n = members.size();
            this.expectedRounds = n % 2 == 0 ? n - 1 : n;
            this.expectedMatches = (long) n * (n - 1) / 2;
        }
    }
}
