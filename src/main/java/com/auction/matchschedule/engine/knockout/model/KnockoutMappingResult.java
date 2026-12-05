package com.auction.matchschedule.engine.knockout.model;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import com.auction.matchschedule.enums.KnockoutMappingMethod;
import com.auction.matchschedule.enums.KnockoutParticipantSide;

public record KnockoutMappingResult(KnockoutMappingRequest request,
        KnockoutMappingMethod mappingMethod, Long randomSeed, List<KnockoutMappingSlot> mappings) {
    // ==========================================
    // 1. CONSTRUCTOR VALIDATION
    // ==========================================
    public KnockoutMappingResult {
        if (request == null || mappingMethod == null || mappings == null
                || mappings.size() != request.totalQualifiers()
                || (mappingMethod == KnockoutMappingMethod.RANDOM) != (randomSeed != null)) {
            throw new IllegalArgumentException("Invalid mapping result or seed.");
        }
        Set<QualificationSlot> expected = new HashSet<>();
        for (var group : request.groups()) {
            for (int rank = 1; rank <= request.qualifiersPerGroup(); rank++) {
                expected.add(new QualificationSlot(group.groupId(), group.groupName(), rank));
            }
        }
        Set<Position> positions = new HashSet<>();
        for (var mapping : mappings) {
            if (mapping == null || mapping.bracketMatchNumber() > request.firstRoundMatchCount()
                    || !expected.remove(mapping.qualificationSlot())
                    || !positions.add(new Position(mapping.bracketMatchNumber(), mapping.participantSide()))) {
                throw new IllegalArgumentException("Invalid or duplicate qualification or bracket position.");
            }
        }
        if (request.avoidSameGroupInFirstRound()) {
            for (var a : mappings) {
                for (var b : mappings) {
                    if (a.bracketMatchNumber() == b.bracketMatchNumber()
                            && a.participantSide() != b.participantSide()
                            && a.qualificationSlot().groupId().equals(b.qualificationSlot().groupId())) {
                        throw new IllegalArgumentException("Same-group first-round pairing is prohibited.");
                    }
                }
            }
        }
        mappings = List.copyOf(mappings);
    }
    // ==========================================
    // 2. BRACKET POSITION IDENTITY
    // ==========================================
    private record Position(int matchNumber, KnockoutParticipantSide side) {}
}
