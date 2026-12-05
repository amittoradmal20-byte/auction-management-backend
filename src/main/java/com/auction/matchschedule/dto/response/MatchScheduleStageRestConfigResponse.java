package com.auction.matchschedule.dto.response;

import java.util.UUID;
import com.auction.matchschedule.enums.KnockoutRestStage;

public class MatchScheduleStageRestConfigResponse {

    // ==========================================
    // 1. CONFIGURATION INFORMATION
    // ==========================================

    private UUID id;
    private KnockoutRestStage matchStage;
    private Integer minimumRestMinutes;

    // ==========================================
    // 2. GETTERS AND SETTERS
    // ==========================================

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public KnockoutRestStage getMatchStage() {
        return matchStage;
    }

    public void setMatchStage(KnockoutRestStage matchStage) {
        this.matchStage = matchStage;
    }

    public Integer getMinimumRestMinutes() {
        return minimumRestMinutes;
    }

    public void setMinimumRestMinutes(Integer minimumRestMinutes) {
        this.minimumRestMinutes = minimumRestMinutes;
    }
}
