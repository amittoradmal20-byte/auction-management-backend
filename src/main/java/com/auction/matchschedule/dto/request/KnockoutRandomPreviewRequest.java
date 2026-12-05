package com.auction.matchschedule.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Min;

public class KnockoutRandomPreviewRequest {

    // ==========================================
    // 1. FIELDS
    // ==========================================
    @NotNull @Min(0)
    private Long expectedVersion;

    private Long randomSeed;

    // ==========================================
    // 2. GETTERS AND SETTERS
    // ==========================================

    public Long getExpectedVersion() {
        return expectedVersion;
    }

    public void setExpectedVersion(Long expectedVersion) {
        this.expectedVersion = expectedVersion;
    }

    public Long getRandomSeed() {
        return randomSeed;
    }

    public void setRandomSeed(Long randomSeed) {
        this.randomSeed = randomSeed;
    }

}
