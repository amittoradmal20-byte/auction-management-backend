package com.auction.matchschedule.engine.knockout;

import java.util.*;
import org.springframework.stereotype.Component;
import com.auction.matchschedule.engine.knockout.model.*;
import com.auction.matchschedule.enums.KnockoutMappingMethod;

@Component
public class KnockoutMappingValidator {
    private final QualificationSlotGenerator slotGenerator;

    public KnockoutMappingValidator(QualificationSlotGenerator slotGenerator) {
        this.slotGenerator = slotGenerator;
    }

    // ==========================================
    // 1. VALIDATE AND NORMALIZE MAPPING
    // ==========================================
    public KnockoutMappingResult validate(KnockoutMappingRequest request,
            KnockoutMappingMethod method, Long seed, List<KnockoutMappingSlot> mappings) {
        var checked = new KnockoutMappingResult(request, method, seed, mappings);
        Map<QualificationSlot, QualificationSlot> canonical = new HashMap<>();
        for (var slot : slotGenerator.generate(request)) canonical.put(slot, slot);
        var normalized = checked.mappings().stream()
                .map(m -> new KnockoutMappingSlot(m.bracketMatchNumber(), m.participantSide(),
                        canonical.get(m.qualificationSlot())))
                .sorted(Comparator.comparingInt(KnockoutMappingSlot::bracketMatchNumber)
                        .thenComparingInt(m -> m.participantSide().name().equals("HOME") ? 0 : 1))
                .toList();
        return new KnockoutMappingResult(request, method, seed, normalized);
    }

    // ==========================================
    // 2. VALIDATE EXISTING RESULT
    // ==========================================
    public KnockoutMappingResult validate(KnockoutMappingResult result) {
        Objects.requireNonNull(result, "Mapping result is required.");
        return validate(result.request(), result.mappingMethod(), result.randomSeed(), result.mappings());
    }
}
