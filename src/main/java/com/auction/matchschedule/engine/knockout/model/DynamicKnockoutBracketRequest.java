package com.auction.matchschedule.engine.knockout.model;

public record DynamicKnockoutBracketRequest(KnockoutMappingRequest mappingRequest,
        KnockoutMappingResult confirmedMapping) {
    // ==========================================
    // 1. CONSTRUCTOR VALIDATION
    // ==========================================
    public DynamicKnockoutBracketRequest {
        if (mappingRequest == null || (confirmedMapping != null
                && !mappingRequest.equals(confirmedMapping.request()))) {
            throw new IllegalArgumentException("Missing configuration or mismatched mapping.");
        }
    }
    // ==========================================
    // 2. DERIVED COUNTS
    // ==========================================
    public int totalQualifiers() { return mappingRequest.totalQualifiers(); }
    public int totalMatches() { return totalQualifiers() - 1; }
    public int totalRounds() { return Integer.numberOfTrailingZeros(totalQualifiers()); }
    public boolean hasConfirmedMapping() { return confirmedMapping != null; }
}
