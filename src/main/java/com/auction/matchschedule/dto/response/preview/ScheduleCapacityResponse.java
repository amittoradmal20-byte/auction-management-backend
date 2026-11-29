package com.auction.matchschedule.dto.response.preview;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ScheduleCapacityResponse {

    // ==========================================
    // TOURNAMENT CONFIGURATION
    // ==========================================

    private int totalTeams;

    private int qualifyingTeamCount;

    // ==========================================
    // REQUIRED MATCHES
    // ==========================================

    private int totalLeagueMatches;

    private int totalPlayoffMatches;

    private int totalRequiredMatches;

    private int leagueMatchesPerTeam;

    // ==========================================
    // PLAYING DAY CONFIGURATION
    // ==========================================

    private int totalCalendarDays;

    private int availablePlayingDays;

    private int numberOfGrounds;

    // ==========================================
    // DAILY PLAYING CAPACITY
    // ==========================================

    private long dailyPlayingMinutes;

    private int matchDurationMinutes;

    private int breakBetweenMatchesMinutes;

    private int slotsPerGroundPerDay;

    private int slotsPerDay;

    // ==========================================
    // OVERALL SCHEDULE CAPACITY
    // ==========================================

    private long totalAvailableSlots;

    private long spareSlots;

    private long additionalSlotsRequired;

    // ==========================================
    // CAPACITY ANALYSIS
    // ==========================================

    private double requiredCapacityUtilizationPercentage;

    private boolean sufficientCapacity;

	public int getTotalTeams() {
		return totalTeams;
	}

	public void setTotalTeams(int totalTeams) {
		this.totalTeams = totalTeams;
	}

	public int getQualifyingTeamCount() {
		return qualifyingTeamCount;
	}

	public void setQualifyingTeamCount(int qualifyingTeamCount) {
		this.qualifyingTeamCount = qualifyingTeamCount;
	}

	public int getTotalLeagueMatches() {
		return totalLeagueMatches;
	}

	public void setTotalLeagueMatches(int totalLeagueMatches) {
		this.totalLeagueMatches = totalLeagueMatches;
	}

	public int getTotalPlayoffMatches() {
		return totalPlayoffMatches;
	}

	public void setTotalPlayoffMatches(int totalPlayoffMatches) {
		this.totalPlayoffMatches = totalPlayoffMatches;
	}

	public int getTotalRequiredMatches() {
		return totalRequiredMatches;
	}

	public void setTotalRequiredMatches(int totalRequiredMatches) {
		this.totalRequiredMatches = totalRequiredMatches;
	}

	public int getLeagueMatchesPerTeam() {
		return leagueMatchesPerTeam;
	}

	public void setLeagueMatchesPerTeam(int leagueMatchesPerTeam) {
		this.leagueMatchesPerTeam = leagueMatchesPerTeam;
	}

	public int getTotalCalendarDays() {
		return totalCalendarDays;
	}

	public void setTotalCalendarDays(int totalCalendarDays) {
		this.totalCalendarDays = totalCalendarDays;
	}

	public int getAvailablePlayingDays() {
		return availablePlayingDays;
	}

	public void setAvailablePlayingDays(int availablePlayingDays) {
		this.availablePlayingDays = availablePlayingDays;
	}

	public int getNumberOfGrounds() {
		return numberOfGrounds;
	}

	public void setNumberOfGrounds(int numberOfGrounds) {
		this.numberOfGrounds = numberOfGrounds;
	}

	public long getDailyPlayingMinutes() {
		return dailyPlayingMinutes;
	}

	public void setDailyPlayingMinutes(long dailyPlayingMinutes) {
		this.dailyPlayingMinutes = dailyPlayingMinutes;
	}

	public int getMatchDurationMinutes() {
		return matchDurationMinutes;
	}

	public void setMatchDurationMinutes(int matchDurationMinutes) {
		this.matchDurationMinutes = matchDurationMinutes;
	}

	public int getBreakBetweenMatchesMinutes() {
		return breakBetweenMatchesMinutes;
	}

	public void setBreakBetweenMatchesMinutes(int breakBetweenMatchesMinutes) {
		this.breakBetweenMatchesMinutes = breakBetweenMatchesMinutes;
	}

	public int getSlotsPerGroundPerDay() {
		return slotsPerGroundPerDay;
	}

	public void setSlotsPerGroundPerDay(int slotsPerGroundPerDay) {
		this.slotsPerGroundPerDay = slotsPerGroundPerDay;
	}

	public int getSlotsPerDay() {
		return slotsPerDay;
	}

	public void setSlotsPerDay(int slotsPerDay) {
		this.slotsPerDay = slotsPerDay;
	}

	public long getTotalAvailableSlots() {
		return totalAvailableSlots;
	}

	public void setTotalAvailableSlots(long totalAvailableSlots) {
		this.totalAvailableSlots = totalAvailableSlots;
	}

	public long getSpareSlots() {
		return spareSlots;
	}

	public void setSpareSlots(long spareSlots) {
		this.spareSlots = spareSlots;
	}

	public long getAdditionalSlotsRequired() {
		return additionalSlotsRequired;
	}

	public void setAdditionalSlotsRequired(long additionalSlotsRequired) {
		this.additionalSlotsRequired = additionalSlotsRequired;
	}

	public double getRequiredCapacityUtilizationPercentage() {
		return requiredCapacityUtilizationPercentage;
	}

	public void setRequiredCapacityUtilizationPercentage(double requiredCapacityUtilizationPercentage) {
		this.requiredCapacityUtilizationPercentage = requiredCapacityUtilizationPercentage;
	}

	public boolean isSufficientCapacity() {
		return sufficientCapacity;
	}

	public void setSufficientCapacity(boolean sufficientCapacity) {
		this.sufficientCapacity = sufficientCapacity;
	}

}