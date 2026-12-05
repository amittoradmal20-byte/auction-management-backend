package com.auction.matchschedule.dto.response;

import java.util.UUID;
import java.util.List;
import com.auction.matchschedule.enums.KnockoutMappingMethod;

public class KnockoutMappingResponse {

    // ==========================================
    // 1. FIELDS
    // ==========================================
    private UUID matchScheduleId;

    private MatchScheduleKnockoutConfigResponse configuration;

    private KnockoutMappingMethod mappingMethod;

    private Long randomSeed;

    private Boolean preview;

    private Integer totalQualifiers;

    private List<KnockoutMappingSlotResponse> mappings;

    // ==========================================
    // 2. GETTERS AND SETTERS
    // ==========================================

    public UUID getMatchScheduleId() {
        return matchScheduleId;
    }

    public void setMatchScheduleId(UUID matchScheduleId) {
        this.matchScheduleId = matchScheduleId;
    }

    public MatchScheduleKnockoutConfigResponse getConfiguration() {
        return configuration;
    }

    public void setConfiguration(MatchScheduleKnockoutConfigResponse configuration) {
        this.configuration = configuration;
    }

    public KnockoutMappingMethod getMappingMethod() {
        return mappingMethod;
    }

    public void setMappingMethod(KnockoutMappingMethod mappingMethod) {
        this.mappingMethod = mappingMethod;
    }

    public Long getRandomSeed() {
        return randomSeed;
    }

    public void setRandomSeed(Long randomSeed) {
        this.randomSeed = randomSeed;
    }

    public Boolean getPreview() {
        return preview;
    }

    public void setPreview(Boolean preview) {
        this.preview = preview;
    }

    public Integer getTotalQualifiers() {
        return totalQualifiers;
    }

    public void setTotalQualifiers(Integer totalQualifiers) {
        this.totalQualifiers = totalQualifiers;
    }

    public List<KnockoutMappingSlotResponse> getMappings() {
        return mappings;
    }

    public void setMappings(List<KnockoutMappingSlotResponse> mappings) {
        this.mappings = mappings;
    }

}
