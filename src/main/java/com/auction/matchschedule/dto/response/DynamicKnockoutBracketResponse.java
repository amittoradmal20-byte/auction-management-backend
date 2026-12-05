package com.auction.matchschedule.dto.response;

import java.util.UUID;
import java.util.List;
import com.auction.matchschedule.enums.KnockoutMappingStatus;

public class DynamicKnockoutBracketResponse {

    // ==========================================
    // 1. FIELDS
    // ==========================================
    private UUID matchScheduleId;

    private Long version;

    private KnockoutMappingStatus mappingStatus;

    private Integer totalQualifiers;

    private Integer totalRounds;

    private Integer totalMatches;

    private List<DynamicKnockoutMatchResponse> matches;

    // ==========================================
    // 2. GETTERS AND SETTERS
    // ==========================================

    public UUID getMatchScheduleId() {
        return matchScheduleId;
    }

    public void setMatchScheduleId(UUID matchScheduleId) {
        this.matchScheduleId = matchScheduleId;
    }

    public Long getVersion() {
        return version;
    }

    public void setVersion(Long version) {
        this.version = version;
    }

    public KnockoutMappingStatus getMappingStatus() {
        return mappingStatus;
    }

    public void setMappingStatus(KnockoutMappingStatus mappingStatus) {
        this.mappingStatus = mappingStatus;
    }

    public Integer getTotalQualifiers() {
        return totalQualifiers;
    }

    public void setTotalQualifiers(Integer totalQualifiers) {
        this.totalQualifiers = totalQualifiers;
    }

    public Integer getTotalRounds() {
        return totalRounds;
    }

    public void setTotalRounds(Integer totalRounds) {
        this.totalRounds = totalRounds;
    }

    public Integer getTotalMatches() {
        return totalMatches;
    }

    public void setTotalMatches(Integer totalMatches) {
        this.totalMatches = totalMatches;
    }

    public List<DynamicKnockoutMatchResponse> getMatches() {
        return matches;
    }

    public void setMatches(List<DynamicKnockoutMatchResponse> matches) {
        this.matches = matches;
    }

}
