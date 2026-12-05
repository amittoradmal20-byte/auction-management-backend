package com.auction.matchschedule.dto.request;

import com.auction.matchschedule.enums.KnockoutMappingMethod;
import com.auction.matchschedule.enums.KnockoutMappingTiming;

import jakarta.validation.constraints.NotNull;

public class MatchScheduleKnockoutConfigRequest {

	// ==========================================
	// 1. CONFIGURATION
	// ==========================================

	@NotNull
	private KnockoutMappingMethod mappingMethod = KnockoutMappingMethod.MANUAL;

	@NotNull
	private KnockoutMappingTiming mappingTiming = KnockoutMappingTiming.AFTER_LEAGUE;

	@NotNull
	private Boolean avoidSameGroupInFirstRound = true;

	// ==========================================
	// 2. GETTERS AND SETTERS
	// ==========================================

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

	public Boolean getAvoidSameGroupInFirstRound() {
		return avoidSameGroupInFirstRound;
	}

	public void setAvoidSameGroupInFirstRound(Boolean avoidSameGroupInFirstRound) {
		this.avoidSameGroupInFirstRound = avoidSameGroupInFirstRound;
	}
}
