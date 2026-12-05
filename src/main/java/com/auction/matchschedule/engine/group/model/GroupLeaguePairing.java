package com.auction.matchschedule.engine.group.model;

import java.util.UUID;

import com.auction.matchschedule.engine.RoundRobinGenerator.RoundRobinMatch;
import com.auction.tournamentteam.entity.TournamentTeam;

/**
 * Group-aware league pairing without calendar or persistence details.
 */
public record GroupLeaguePairing(
        UUID groupId,
        RoundRobinMatch roundRobinMatch) {

    // ==========================================
    // 1. VALIDATE PAIRING INPUT
    // ==========================================

    public GroupLeaguePairing {
        if (groupId == null) {
            throw new IllegalArgumentException("Group ID is required.");
        }
        if (roundRobinMatch == null) {
            throw new IllegalArgumentException("Round robin match is required.");
        }
        if (roundRobinMatch.roundNumber() < 1) {
            throw new IllegalArgumentException("Round number must be positive.");
        }
        TournamentTeam home = roundRobinMatch.homeTeam();
        TournamentTeam away = roundRobinMatch.awayTeam();
        if (home == null || away == null) {
            throw new IllegalArgumentException("Both pairing teams are required.");
        }
        if (home.getId() == null || away.getId() == null) {
            throw new IllegalArgumentException("Both teams must have valid IDs.");
        }
        if (home.getId().equals(away.getId())) {
            throw new IllegalArgumentException("A team cannot play against itself.");
        }
    }

    // ==========================================
    // 2. DELEGATED PAIRING ACCESSORS
    // ==========================================

    public int roundNumber() {
        return roundRobinMatch.roundNumber();
    }

    public TournamentTeam homeTeam() {
        return roundRobinMatch.homeTeam();
    }

    public TournamentTeam awayTeam() {
        return roundRobinMatch.awayTeam();
    }

    public UUID homeTeamId() {
        return homeTeam().getId();
    }

    public UUID awayTeamId() {
        return awayTeam().getId();
    }
}
