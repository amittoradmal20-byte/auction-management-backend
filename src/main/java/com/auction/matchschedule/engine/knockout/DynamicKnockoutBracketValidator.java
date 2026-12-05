package com.auction.matchschedule.engine.knockout;

import java.util.*;
import org.springframework.stereotype.Component;
import com.auction.matchschedule.engine.knockout.model.*;
import com.auction.matchschedule.enums.KnockoutParticipantSide;

@Component
public class DynamicKnockoutBracketValidator {
    private final KnockoutMappingValidator mappingValidator;

    public DynamicKnockoutBracketValidator(KnockoutMappingValidator mappingValidator) {
        this.mappingValidator = mappingValidator;
    }

    // ==========================================
    // 1. VALIDATE COMPLETE BRACKET TOPOLOGY
    // ==========================================
    public void validate(DynamicKnockoutBracketResult result) {
        Objects.requireNonNull(result, "Bracket result is required.");
        var request = result.request();
        Map<Integer, DynamicKnockoutMatch> matches = new HashMap<>();
        for (var match : result.matches()) matches.put(match.bracketMatchNumber(), match);
        Map<Integer, EnumMap<KnockoutParticipantSide, QualificationSlot>> positions = new HashMap<>();
        if (request.hasConfirmedMapping()) {
            for (var m : mappingValidator.validate(request.confirmedMapping()).mappings()) {
                positions.computeIfAbsent(m.bracketMatchNumber(), k -> new EnumMap<>(KnockoutParticipantSide.class))
                        .put(m.participantSide(), m.qualificationSlot());
            }
        }
        int number = 1, previousStart = 0, round = 1;
        for (int count = request.totalQualifiers() / 2; count >= 1; count /= 2, round++) {
            int start = number;
            for (int i = 0; i < count; i++, number++) {
                var match = matches.get(number);
                if (match == null || match.roundNumber() != round
                        || match.matchStage() != DynamicKnockoutBracketGenerator.stageFor(count)) {
                    throw new IllegalArgumentException("Invalid bracket stage or round at match " + number);
                }
                KnockoutParticipantSource home = null, away = null;
                if (round == 1 && request.hasConfirmedMapping()) {
                    home = KnockoutParticipantSource.groupRank(positions.get(number).get(KnockoutParticipantSide.HOME));
                    away = KnockoutParticipantSource.groupRank(positions.get(number).get(KnockoutParticipantSide.AWAY));
                } else if (round > 1) {
                    home = KnockoutParticipantSource.matchWinner(previousStart + 2 * i);
                    away = KnockoutParticipantSource.matchWinner(previousStart + 2 * i + 1);
                }
                validateSource(home, match.homeSource(), number);
                validateSource(away, match.awaySource(), number);
            }
            previousStart = start;
        }
    }

    // ==========================================
    // 2. VALIDATE PARTICIPANT DEPENDENCY
    // ==========================================
    private void validateSource(KnockoutParticipantSource expected, KnockoutParticipantSource actual, int number) {
        if (!Objects.equals(expected, actual)) {
            throw new IllegalArgumentException("Invalid participant dependency at match " + number);
        }
    }
}
