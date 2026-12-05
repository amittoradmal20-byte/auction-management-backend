package com.auction.matchschedule.engine.group;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import com.auction.matchschedule.engine.group.model.GroupPairingInput;
import com.auction.tournamentteam.entity.TournamentTeam;

/**
 * Input snapshot for group-based single round-robin pairing generation.
 * The caller must validate configuration ownership, readiness and roster
 * consistency before invoking the engine. Team entities must not be modified.
 */
public record GroupLeaguePairingRequest(
        UUID tournamentId,
        UUID groupConfigurationId,
        long groupConfigurationVersion,
        long randomSeed,
        List<GroupPairingInput> groups) {

    // ==========================================
    // 1. VALIDATE AND COPY REQUEST INPUT
    // ==========================================

    public GroupLeaguePairingRequest {
        if (tournamentId == null) {
            throw new IllegalArgumentException("Tournament ID is required.");
        }

        if (groupConfigurationId == null) {
            throw new IllegalArgumentException(
                    "Group configuration ID is required.");
        }

        if (groupConfigurationVersion < 0) {
            throw new IllegalArgumentException(
                    "Group configuration version cannot be negative.");
        }

        if (groups == null || groups.size() < 2) {
            throw new IllegalArgumentException(
                    "At least two tournament groups are required.");
        }

        Set<UUID> groupIds = new HashSet<>();
        Set<UUID> teamIds = new HashSet<>();

        for (GroupPairingInput group : groups) {
            if (group == null) {
                throw new IllegalArgumentException(
                        "Group collection cannot contain null values.");
            }

            if (!groupIds.add(group.groupId())) {
                throw new IllegalArgumentException(
                        "Duplicate tournament group: " + group.groupId());
            }

            for (TournamentTeam team : group.teams()) {
                UUID teamId = team.getId();

                if (teamId == null) {
                    throw new IllegalArgumentException(
                            "Every allocated team must have a valid ID.");
                }

                if (!teamIds.add(teamId)) {
                    throw new IllegalArgumentException(
                            "Duplicate team allocation: " + teamId);
                }
            }
        }

        groups = List.copyOf(groups);
    }

    // ==========================================
    // 2. DERIVED GROUP COUNT
    // ==========================================

    public int totalGroups() {
        return groups.size();
    }

    // ==========================================
    // 3. DERIVED TEAM COUNT
    // ==========================================

    public int totalTeams() {
        int total = 0;
        for (GroupPairingInput group : groups) {
            total = Math.addExact(total, group.totalTeams());
        }
        return total;
    }
}
