package com.auction.matchschedule.dto.request;

import com.auction.matchschedule.enums.KnockoutRestStage;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Min;

public class MatchScheduleStageRestConfigRequest {

	// ==========================================
	// 1. CONFIGURATION
	// ==========================================

	@NotNull
	private KnockoutRestStage matchStage;

	@NotNull
	@Min(0)
	private Integer minimumRestMinutes;

	// ==========================================
	// 2. GETTERS AND SETTERS
	// ==========================================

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
