package com.auction.matchschedule.dto.response;

import java.time.LocalDateTime;
import java.util.UUID;

import com.auction.matchschedule.enums.FixturePreferenceType;

import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import lombok.Builder;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FixturePreferenceResponse {

    // =====================================================
    // 1. PREFERENCE IDENTIFICATION
    // =====================================================

    private UUID id;

    private UUID matchScheduleId;

    // =====================================================
    // 2. GROUP INFORMATION
    // =====================================================

    private UUID groupId;

    private String groupName;

    // =====================================================
    // 3. FIRST TOURNAMENT TEAM
    // =====================================================

    private UUID team1Id;

    private String team1Name;

    private String team1ShortName;

    // =====================================================
    // 4. SECOND TOURNAMENT TEAM
    // =====================================================

    private UUID team2Id;

    private String team2Name;

    private String team2ShortName;

    // =====================================================
    // 5. FIXTURE PREFERENCE CONFIGURATION
    // =====================================================

    private FixturePreferenceType preferenceType;

    private Integer minimumPosition;

    private Integer maximumPosition;

    private Boolean mandatory;

    // =====================================================
    // 6. AUDIT INFORMATION
    // =====================================================

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

	public UUID getId() {
		return id;
	}

	public void setId(UUID id) {
		this.id = id;
	}

	public UUID getMatchScheduleId() {
		return matchScheduleId;
	}

	public void setMatchScheduleId(UUID matchScheduleId) {
		this.matchScheduleId = matchScheduleId;
	}

	public UUID getGroupId() {
		return groupId;
	}

	public void setGroupId(UUID groupId) {
		this.groupId = groupId;
	}

	public String getGroupName() {
		return groupName;
	}

	public void setGroupName(String groupName) {
		this.groupName = groupName;
	}

	public UUID getTeam1Id() {
		return team1Id;
	}

	public void setTeam1Id(UUID team1Id) {
		this.team1Id = team1Id;
	}

	public String getTeam1Name() {
		return team1Name;
	}

	public void setTeam1Name(String team1Name) {
		this.team1Name = team1Name;
	}

	public String getTeam1ShortName() {
		return team1ShortName;
	}

	public void setTeam1ShortName(String team1ShortName) {
		this.team1ShortName = team1ShortName;
	}

	public UUID getTeam2Id() {
		return team2Id;
	}

	public void setTeam2Id(UUID team2Id) {
		this.team2Id = team2Id;
	}

	public String getTeam2Name() {
		return team2Name;
	}

	public void setTeam2Name(String team2Name) {
		this.team2Name = team2Name;
	}

	public String getTeam2ShortName() {
		return team2ShortName;
	}

	public void setTeam2ShortName(String team2ShortName) {
		this.team2ShortName = team2ShortName;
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

	public LocalDateTime getCreatedAt() {
		return createdAt;
	}

	public void setCreatedAt(LocalDateTime createdAt) {
		this.createdAt = createdAt;
	}

	public LocalDateTime getUpdatedAt() {
		return updatedAt;
	}

	public void setUpdatedAt(LocalDateTime updatedAt) {
		this.updatedAt = updatedAt;
	}

}