package com.auction.matchschedule.dto.response;

import java.util.UUID;
import java.time.LocalDateTime;
import com.auction.matchschedule.enums.KnockoutMappingMethod;
import com.auction.matchschedule.enums.KnockoutMappingTiming;
import com.auction.matchschedule.enums.KnockoutMappingStatus;

public class MatchScheduleKnockoutConfigResponse {

    // ==========================================
    // 1. CONFIGURATION INFORMATION
    // ==========================================

    private UUID id;
    private KnockoutMappingMethod mappingMethod;
    private KnockoutMappingTiming mappingTiming;
    private KnockoutMappingStatus mappingStatus;
    private Boolean avoidSameGroupInFirstRound;
    private Long randomSeed;
    private Long version;
    private UUID confirmedBy;
    private LocalDateTime confirmedAt;

    // ==========================================
    // 2. GETTERS AND SETTERS
    // ==========================================

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public KnockoutMappingMethod getMappingMethod() {
        return mappingMethod;
    }

    public void setMappingMethod(KnockoutMappingMethod mappingMethod) {
        this.mappingMethod = mappingMethod;
    }

    public KnockoutMappingTiming getMappingTiming() {
        return mappingTiming;
    }

    public void setMappingTiming(KnockoutMappingTiming mappingTiming) {
        this.mappingTiming = mappingTiming;
    }

    public KnockoutMappingStatus getMappingStatus() {
        return mappingStatus;
    }

    public void setMappingStatus(KnockoutMappingStatus mappingStatus) {
        this.mappingStatus = mappingStatus;
    }

    public Boolean getAvoidSameGroupInFirstRound() {
        return avoidSameGroupInFirstRound;
    }

    public void setAvoidSameGroupInFirstRound(Boolean avoidSameGroupInFirstRound) {
        this.avoidSameGroupInFirstRound = avoidSameGroupInFirstRound;
    }

    public Long getRandomSeed() {
        return randomSeed;
    }

    public void setRandomSeed(Long randomSeed) {
        this.randomSeed = randomSeed;
    }

    public Long getVersion() {
        return version;
    }

    public void setVersion(Long version) {
        this.version = version;
    }

    public UUID getConfirmedBy() {
        return confirmedBy;
    }

    public void setConfirmedBy(UUID confirmedBy) {
        this.confirmedBy = confirmedBy;
    }

    public LocalDateTime getConfirmedAt() {
        return confirmedAt;
    }

    public void setConfirmedAt(LocalDateTime confirmedAt) {
        this.confirmedAt = confirmedAt;
    }
}
