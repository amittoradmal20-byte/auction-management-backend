package com.auction.matchschedule.dto.response.preview;

import java.util.UUID;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class SchedulePreviewTeamDrawResponse {

    // ==========================================
    // TEAM IDENTIFICATION
    // ==========================================

    private UUID tournamentTeamId;

    private UUID teamId;

    // ==========================================
    // TEAM INFORMATION
    // ==========================================

    private String teamName;

    private String teamShortName;

    private String teamLogoUrl;

    // ==========================================
    // RANDOM TEAM DRAW
    // ==========================================

    private int randomNumber;

	public UUID getTournamentTeamId() {
		return tournamentTeamId;
	}

	public void setTournamentTeamId(UUID tournamentTeamId) {
		this.tournamentTeamId = tournamentTeamId;
	}

	public UUID getTeamId() {
		return teamId;
	}

	public void setTeamId(UUID teamId) {
		this.teamId = teamId;
	}

	public String getTeamName() {
		return teamName;
	}

	public void setTeamName(String teamName) {
		this.teamName = teamName;
	}

	public String getTeamShortName() {
		return teamShortName;
	}

	public void setTeamShortName(String teamShortName) {
		this.teamShortName = teamShortName;
	}

	public String getTeamLogoUrl() {
		return teamLogoUrl;
	}

	public void setTeamLogoUrl(String teamLogoUrl) {
		this.teamLogoUrl = teamLogoUrl;
	}

	public int getRandomNumber() {
		return randomNumber;
	}

	public void setRandomNumber(int randomNumber) {
		this.randomNumber = randomNumber;
	}

}