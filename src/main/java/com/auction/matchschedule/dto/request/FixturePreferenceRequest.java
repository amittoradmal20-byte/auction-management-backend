package com.auction.matchschedule.dto.request;

import java.util.UUID;

import com.auction.matchschedule.enums.FixturePreferenceType;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class FixturePreferenceRequest {

    // ==========================================
    // 1. TEAM IDENTIFICATION
    // ==========================================

    @NotNull(message = "Team 1 ID is required")
    private UUID team1Id;

    @NotNull(message = "Team 2 ID is required")
    private UUID team2Id;

    // ==========================================
    // 2. PREFERENCE TYPE
    // ==========================================

    @NotNull(message = "Fixture preference type is required")
    private FixturePreferenceType preferenceType;

    // ==========================================
    // 3. MATCH POSITION CONFIGURATION
    // ==========================================

    /**
     * Required position for EXACT_MATCH_POSITION.
     *
     * Starting position for MATCH_POSITION_RANGE.
     */
    @NotNull(message = "Minimum match position is required")
    @Min(
        value = 1,
        message = "Minimum match position must be at least 1"
    )
    private Integer minimumPosition;

    /**
     * Ending position for MATCH_POSITION_RANGE.
     *
     * Optional for EXACT_MATCH_POSITION.
     */
    @Min(
        value = 1,
        message = "Maximum match position must be at least 1"
    )
    private Integer maximumPosition;

    // ==========================================
    // 4. PREFERENCE PRIORITY
    // ==========================================

    /**
     * True:
     * The requested match position must be satisfied.
     *
     * False:
     * The engine should attempt to satisfy the preference
     * without violating existing scheduling constraints.
     */
    @NotNull(message = "Preference priority is required")
    private Boolean mandatory = true;

	public UUID getTeam1Id() {
		return team1Id;
	}

	public void setTeam1Id(UUID team1Id) {
		this.team1Id = team1Id;
	}

	public UUID getTeam2Id() {
		return team2Id;
	}

	public void setTeam2Id(UUID team2Id) {
		this.team2Id = team2Id;
	}

	public FixturePreferenceType getPreferenceType() {
		return preferenceType;
	}

	public void setPreferenceType(FixturePreferenceType preferenceType) {
		this.preferenceType = preferenceType;
	}

	public Integer getMinimumPosition() {
		return minimumPosition;
	}

	public void setMinimumPosition(Integer minimumPosition) {
		this.minimumPosition = minimumPosition;
	}

	public Integer getMaximumPosition() {
		return maximumPosition;
	}

	public void setMaximumPosition(Integer maximumPosition) {
		this.maximumPosition = maximumPosition;
	}

	public Boolean getMandatory() {
		return mandatory;
	}

	public void setMandatory(Boolean mandatory) {
		this.mandatory = mandatory;
	}

}