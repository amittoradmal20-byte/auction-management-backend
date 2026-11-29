package com.auction.matchschedule.dto.response.preview;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

import com.auction.matchschedule.enums.MatchStage;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class SchedulePreviewFixtureResponse {

    // ==========================================
    // MATCH INFORMATION
    // ==========================================

    private int matchNumber;

    private int roundNumber;

    private MatchStage matchStage;

    // ==========================================
    // HOME TEAM INFORMATION
    // ==========================================

    private UUID homeTournamentTeamId;

    private UUID homeTeamId;

    private String homeTeamName;

    private String homeTeamShortName;

    private String homeTeamLogoUrl;

    // ==========================================
    // AWAY TEAM INFORMATION
    // ==========================================

    private UUID awayTournamentTeamId;

    private UUID awayTeamId;

    private String awayTeamName;

    private String awayTeamShortName;

    private String awayTeamLogoUrl;

    // ==========================================
    // PLAYOFF PARTICIPANT SOURCES
    // ==========================================

    private String homeTeamSource;

    private String awayTeamSource;

    // ==========================================
    // CALENDAR INFORMATION
    // ==========================================

    private int dayNumber;

    private LocalDate matchDate;

    private LocalTime startTime;

    private LocalTime endTime;

    private int groundNumber;

	public int getMatchNumber() {
		return matchNumber;
	}

	public void setMatchNumber(int matchNumber) {
		this.matchNumber = matchNumber;
	}

	public int getRoundNumber() {
		return roundNumber;
	}

	public void setRoundNumber(int roundNumber) {
		this.roundNumber = roundNumber;
	}

	public MatchStage getMatchStage() {
		return matchStage;
	}

	public void setMatchStage(MatchStage matchStage) {
		this.matchStage = matchStage;
	}

	public UUID getHomeTournamentTeamId() {
		return homeTournamentTeamId;
	}

	public void setHomeTournamentTeamId(UUID homeTournamentTeamId) {
		this.homeTournamentTeamId = homeTournamentTeamId;
	}

	public UUID getHomeTeamId() {
		return homeTeamId;
	}

	public void setHomeTeamId(UUID homeTeamId) {
		this.homeTeamId = homeTeamId;
	}

	public String getHomeTeamName() {
		return homeTeamName;
	}

	public void setHomeTeamName(String homeTeamName) {
		this.homeTeamName = homeTeamName;
	}

	public String getHomeTeamShortName() {
		return homeTeamShortName;
	}

	public void setHomeTeamShortName(String homeTeamShortName) {
		this.homeTeamShortName = homeTeamShortName;
	}

	public String getHomeTeamLogoUrl() {
		return homeTeamLogoUrl;
	}

	public void setHomeTeamLogoUrl(String homeTeamLogoUrl) {
		this.homeTeamLogoUrl = homeTeamLogoUrl;
	}

	public UUID getAwayTournamentTeamId() {
		return awayTournamentTeamId;
	}

	public void setAwayTournamentTeamId(UUID awayTournamentTeamId) {
		this.awayTournamentTeamId = awayTournamentTeamId;
	}

	public UUID getAwayTeamId() {
		return awayTeamId;
	}

	public void setAwayTeamId(UUID awayTeamId) {
		this.awayTeamId = awayTeamId;
	}

	public String getAwayTeamName() {
		return awayTeamName;
	}

	public void setAwayTeamName(String awayTeamName) {
		this.awayTeamName = awayTeamName;
	}

	public String getAwayTeamShortName() {
		return awayTeamShortName;
	}

	public void setAwayTeamShortName(String awayTeamShortName) {
		this.awayTeamShortName = awayTeamShortName;
	}

	public String getAwayTeamLogoUrl() {
		return awayTeamLogoUrl;
	}

	public void setAwayTeamLogoUrl(String awayTeamLogoUrl) {
		this.awayTeamLogoUrl = awayTeamLogoUrl;
	}

	public String getHomeTeamSource() {
		return homeTeamSource;
	}

	public void setHomeTeamSource(String homeTeamSource) {
		this.homeTeamSource = homeTeamSource;
	}

	public String getAwayTeamSource() {
		return awayTeamSource;
	}

	public void setAwayTeamSource(String awayTeamSource) {
		this.awayTeamSource = awayTeamSource;
	}

	public int getDayNumber() {
		return dayNumber;
	}

	public void setDayNumber(int dayNumber) {
		this.dayNumber = dayNumber;
	}

	public LocalDate getMatchDate() {
		return matchDate;
	}

	public void setMatchDate(LocalDate matchDate) {
		this.matchDate = matchDate;
	}

	public LocalTime getStartTime() {
		return startTime;
	}

	public void setStartTime(LocalTime startTime) {
		this.startTime = startTime;
	}

	public LocalTime getEndTime() {
		return endTime;
	}

	public void setEndTime(LocalTime endTime) {
		this.endTime = endTime;
	}

	public int getGroundNumber() {
		return groundNumber;
	}

	public void setGroundNumber(int groundNumber) {
		this.groundNumber = groundNumber;
	}

}