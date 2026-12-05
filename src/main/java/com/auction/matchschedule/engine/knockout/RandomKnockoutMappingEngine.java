package com.auction.matchschedule.engine.knockout;

import java.util.*;
import org.springframework.stereotype.Component;
import com.auction.matchschedule.engine.knockout.model.*;
import com.auction.matchschedule.enums.KnockoutMappingMethod;
import com.auction.matchschedule.enums.KnockoutParticipantSide;

@Component
public class RandomKnockoutMappingEngine {
    private final QualificationSlotGenerator slotGenerator;
    private final KnockoutMappingValidator validator;

    public RandomKnockoutMappingEngine(QualificationSlotGenerator slotGenerator,
            KnockoutMappingValidator validator) {
        this.slotGenerator = slotGenerator;
        this.validator = validator;
    }

    // ==========================================
    // 1. GENERATE SEEDED MAPPING
    // ==========================================
    public KnockoutMappingResult generate(KnockoutMappingRequest request, long seed) {
        var slots = new ArrayList<>(slotGenerator.generate(request));
        slots.sort(Comparator.comparing(QualificationSlot::groupId)
                .thenComparingInt(QualificationSlot::qualificationRank));
        Random random = new Random(seed);
        Collections.shuffle(slots, random);
        List<KnockoutMappingSlot> mappings = new ArrayList<>();
        int number = 1;
        while (!slots.isEmpty()) {
            var home = slots.remove(0);
            List<Integer> candidates = new ArrayList<>();
            for (int i = 0; i < slots.size(); i++) {
                var away = slots.get(i);
                if (request.avoidSameGroupInFirstRound() && home.groupId().equals(away.groupId())) continue;
                if (!request.avoidSameGroupInFirstRound() || feasibleAfterRemoval(slots, i)) candidates.add(i);
            }
            if (candidates.isEmpty()) throw new IllegalStateException("No feasible knockout pairing.");
            var away = slots.remove((int) candidates.get(random.nextInt(candidates.size())));
            mappings.add(new KnockoutMappingSlot(number, KnockoutParticipantSide.HOME, home));
            mappings.add(new KnockoutMappingSlot(number++, KnockoutParticipantSide.AWAY, away));
        }
        return validator.validate(request, KnockoutMappingMethod.RANDOM, seed, mappings);
    }

    // ==========================================
    // 2. PRESERVE FEASIBILITY OF REMAINING PAIRS
    // ==========================================
    private boolean feasibleAfterRemoval(List<QualificationSlot> slots, int excluded) {
        Map<UUID, Integer> counts = new HashMap<>();
        int limit = (slots.size() - 1) / 2;
        for (int i = 0; i < slots.size(); i++) {
            if (i != excluded && counts.merge(slots.get(i).groupId(), 1, Integer::sum) > limit) return false;
        }
        return true;
    }
}
