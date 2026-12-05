package com.auction.matchschedule.engine.knockout.model;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public record KnockoutMappingRequest(UUID tournamentId, UUID groupConfigurationId,
        long groupConfigurationVersion, List<KnockoutGroupInput> groups,
        int qualifiersPerGroup, boolean avoidSameGroupInFirstRound) {
    // ==========================================
    // 1. CONSTRUCTOR VALIDATION
    // ==========================================
    public KnockoutMappingRequest {
        if (tournamentId == null || groupConfigurationId == null || groupConfigurationVersion < 0
                || groups == null || groups.size() < 2 || qualifiersPerGroup < 1) {
            throw new IllegalArgumentException("Invalid knockout mapping configuration.");
        }
        Set<UUID> ids = new HashSet<>();
        for (KnockoutGroupInput group : groups) {
            if (group == null || !ids.add(group.groupId()) || qualifiersPerGroup > group.totalTeams()) {
                throw new IllegalArgumentException("Invalid, duplicate or insufficient-capacity group.");
            }
        }
        long total = (long) groups.size() * qualifiersPerGroup;
        if (total != 2 && total != 4 && total != 8 && total != 16 && total != 32) {
            throw new IllegalArgumentException("Supported qualifier counts are 2, 4, 8, 16 and 32.");
        }
        groups = List.copyOf(groups);
    }
    // ==========================================
    // 2. DERIVED COUNTS
    // ==========================================
    public int totalQualifiers() { return groups.size() * qualifiersPerGroup; }
    public int firstRoundMatchCount() { return totalQualifiers() / 2; }
}
