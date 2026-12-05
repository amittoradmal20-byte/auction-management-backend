package com.auction.matchschedule.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Min;

public class KnockoutMappingConfirmRequest {

    // ==========================================
    // 1. FIELDS
    // ==========================================
    @NotNull @Min(0)
    private Long expectedVersion;

    // ==========================================
    // 2. GETTERS AND SETTERS
    // ==========================================

    public Long getExpectedVersion() {
        return expectedVersion;
    }

    public void setExpectedVersion(Long expectedVersion) {
        this.expectedVersion = expectedVersion;
    }

}
