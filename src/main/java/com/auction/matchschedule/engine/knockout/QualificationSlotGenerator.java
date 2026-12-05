package com.auction.matchschedule.engine.knockout;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import org.springframework.stereotype.Component;

import com.auction.matchschedule.engine.knockout.model.KnockoutGroupInput;
import com.auction.matchschedule.engine.knockout.model.KnockoutMappingRequest;
import com.auction.matchschedule.engine.knockout.model.QualificationSlot;

/** Generates qualification positions without resolving actual teams. */
@Component
public class QualificationSlotGenerator {

    // ==========================================
    // 1. GENERATE QUALIFICATION SLOTS
    // ==========================================

    public List<QualificationSlot> generate(KnockoutMappingRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("Knockout mapping request is required.");
        }

        // Request constructor already validates group capacity and qualifier counts.
        List<KnockoutGroupInput> orderedGroups = request.groups().stream()
                .sorted(Comparator.comparingInt(KnockoutGroupInput::displayOrder)
                        .thenComparing(KnockoutGroupInput::groupId))
                .toList();

        List<QualificationSlot> slots = new ArrayList<>(request.totalQualifiers());
        for (KnockoutGroupInput group : orderedGroups) {
            for (int rank = 1; rank <= request.qualifiersPerGroup(); rank++) {
                slots.add(new QualificationSlot(group.groupId(), group.groupName(), rank));
            }
        }

        // ==========================================
        // 2. VERIFY GENERATED SLOT COUNT
        // ==========================================

        if (slots.size() != request.totalQualifiers()) {
            throw new IllegalStateException("Generated qualification slot count does not match request.");
        }
        return List.copyOf(slots);
    }
}
