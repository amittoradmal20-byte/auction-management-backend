package com.auction.matchschedule.engine.knockout;

import java.util.*;
import org.springframework.stereotype.Component;
import com.auction.matchschedule.engine.knockout.model.*;
import com.auction.matchschedule.enums.*;

@Component
public class DynamicKnockoutBracketGenerator {
    private final DynamicKnockoutBracketValidator validator;
    private final KnockoutMappingValidator mappingValidator;

    public DynamicKnockoutBracketGenerator(DynamicKnockoutBracketValidator validator,
            KnockoutMappingValidator mappingValidator) {
        this.validator = validator;
        this.mappingValidator = mappingValidator;
    }

    // ==========================================
    // 1. GENERATE ROUND-BY-ROUND BRACKET
    // ==========================================
    public DynamicKnockoutBracketResult generate(DynamicKnockoutBracketRequest request) {
        Objects.requireNonNull(request, "Bracket request is required.");
        Map<Integer, EnumMap<KnockoutParticipantSide, QualificationSlot>> positions = new HashMap<>();
        if (request.hasConfirmedMapping()) {
            for (var m : mappingValidator.validate(request.confirmedMapping()).mappings()) {
                positions.computeIfAbsent(m.bracketMatchNumber(), k -> new EnumMap<>(KnockoutParticipantSide.class))
                        .put(m.participantSide(), m.qualificationSlot());
            }
        }
        List<DynamicKnockoutMatch> matches = new ArrayList<>();
        int number = 1, previousStart = 0, round = 1;
        for (int count = request.totalQualifiers() / 2; count >= 1; count /= 2, round++) {
            int start = number;
            for (int i = 0; i < count; i++) {
                KnockoutParticipantSource home = null, away = null;
                if (round == 1 && request.hasConfirmedMapping()) {
                    home = KnockoutParticipantSource.groupRank(positions.get(number).get(KnockoutParticipantSide.HOME));
                    away = KnockoutParticipantSource.groupRank(positions.get(number).get(KnockoutParticipantSide.AWAY));
                } else if (round > 1) {
                    home = KnockoutParticipantSource.matchWinner(previousStart + 2 * i);
                    away = KnockoutParticipantSource.matchWinner(previousStart + 2 * i + 1);
                }
                matches.add(new DynamicKnockoutMatch(number++, round, stageFor(count), home, away));
            }
            previousStart = start;
        }
        var result = new DynamicKnockoutBracketResult(request, matches);
        validator.validate(result);
        return result;
    }

    // ==========================================
    // 2. RESOLVE STAGE FROM ROUND SIZE
    // ==========================================
    static MatchStage stageFor(int matches) {
        return switch (matches) {
            case 16 -> MatchStage.ROUND_OF_32;
            case 8 -> MatchStage.ROUND_OF_16;
            case 4 -> MatchStage.QUARTERFINAL;
            case 2 -> MatchStage.SEMIFINAL;
            case 1 -> MatchStage.FINAL;
            default -> throw new IllegalArgumentException("Unsupported round size.");
        };
    }
}
