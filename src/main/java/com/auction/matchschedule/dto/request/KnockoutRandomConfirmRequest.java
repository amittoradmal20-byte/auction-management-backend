package com.auction.matchschedule.dto.request;

import java.util.List;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import jakarta.validation.Valid;

public class KnockoutRandomConfirmRequest {

    // ==========================================
    // 1. FIELDS
    // ==========================================
    @NotNull @Min(0)
    private Long expectedVersion;

    @NotNull
    private Long randomSeed;

    @NotNull @Size(min = 2, max = 32) @Valid
    private List<@NotNull @Valid KnockoutMappingSlotRequest> mappings;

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

    public List<KnockoutMappingSlotRequest> getMappings() {
        return mappings;
    }

    public void setMappings(List<KnockoutMappingSlotRequest> mappings) {
        this.mappings = mappings;
    }

}
