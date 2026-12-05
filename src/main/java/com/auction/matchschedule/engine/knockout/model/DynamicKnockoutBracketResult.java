package com.auction.matchschedule.engine.knockout.model;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

public record DynamicKnockoutBracketResult(DynamicKnockoutBracketRequest request,
        List<DynamicKnockoutMatch> matches) {
    // ==========================================
    // 1. CONSTRUCTOR VALIDATION
    // ==========================================
    public DynamicKnockoutBracketResult {
        if (request == null || matches == null || matches.size() != request.totalMatches()) {
            throw new IllegalArgumentException("Invalid knockout bracket size.");
        }
        Set<Integer> numbers = new HashSet<>();
        for (var match : matches) {
            if (match == null || match.bracketMatchNumber() > request.totalMatches()
                    || match.roundNumber() > request.totalRounds() || !numbers.add(match.bracketMatchNumber())) {
                throw new IllegalArgumentException("Invalid or duplicate bracket match.");
            }
        }
        matches = List.copyOf(matches);
    }
    // ==========================================
    // 2. DERIVED COUNTS
    // ==========================================
    public int totalMatches() { return matches.size(); }
    public int totalRounds() { return request.totalRounds(); }
}
