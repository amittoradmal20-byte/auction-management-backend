package com.auction.tournamentgroup.engine;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

import org.springframework.stereotype.Component;

@Component
public class RandomGroupAllocationEngine {

    // ==========================================
    // 1. DETERMINISTIC BALANCED DISTRIBUTION
    // ==========================================
    public Map<UUID, List<UUID>> allocate(
            List<UUID> orderedGroupIds, List<UUID> eligibleTeamIds, long seed) {
        if (orderedGroupIds.size() < 2
                || eligibleTeamIds.size() < 2L * orderedGroupIds.size()
                || orderedGroupIds.stream().distinct().count() != orderedGroupIds.size()
                || eligibleTeamIds.stream().distinct().count() != eligibleTeamIds.size()) {
            throw new IllegalArgumentException("Invalid group allocation inputs");
        }
        List<UUID> shuffled = new ArrayList<>(eligibleTeamIds);
        Collections.sort(shuffled);
        Collections.shuffle(shuffled, new Random(seed));
        Map<UUID, List<UUID>> result = new LinkedHashMap<>();
        for (UUID groupId : orderedGroupIds) {
            result.put(groupId, new ArrayList<>());
        }
        for (int i = 0; i < shuffled.size(); i++) {
            result.get(orderedGroupIds.get(i % orderedGroupIds.size())).add(shuffled.get(i));
        }
        result.replaceAll((id, teams) -> List.copyOf(teams));
        return Collections.unmodifiableMap(result);
    }
}
