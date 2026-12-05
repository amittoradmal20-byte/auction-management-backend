package com.auction.matchschedule.engine.group.model;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import com.auction.tournamentteam.entity.TournamentTeam;

/**
 * Represents one tournament group and its allocated teams.
 * Collection membership is immutable; team entities must not be modified.
 */
public record GroupPairingInput(
        UUID groupId,
        String groupName,
        int displayOrder,
        List<TournamentTeam> teams) {

    // ==========================================
    // 1. VALIDATE AND COPY GROUP INPUT
    // ==========================================

    public GroupPairingInput {
        if (groupId == null) {
            throw new IllegalArgumentException("Group ID is required.");
        }

        if (groupName == null || groupName.isBlank()) {
            throw new IllegalArgumentException("Group name is required.");
        }

        if (displayOrder < 0) {
            throw new IllegalArgumentException(
                    "Group display order cannot be negative.");
        }

        if (teams == null || teams.size() < 2) {
            throw new IllegalArgumentException(
                    "At least two teams are required in group " + groupName + ".");
        }

        Set<UUID> teamIds = new HashSet<>();

        for (TournamentTeam team : teams) {
            if (team == null || team.getId() == null) {
                throw new IllegalArgumentException(
                        "Every allocated team must have a valid ID in group "
                                + groupName + ".");
            }

            if (!teamIds.add(team.getId())) {
                throw new IllegalArgumentException(
                        "Duplicate team in group " + groupName + ": " + team.getId());
            }
        }

        teams = List.copyOf(teams);
    }

    // ==========================================
    // 2. DERIVED GROUP TEAM COUNT
    // ==========================================

    public int totalTeams() {
        return teams.size();
    }
}
