package com.auction.matchschedule.dto.response.preview;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ScheduleTeamAnalysisResponse {

    // ==========================================
    // TEAM INFORMATION
    // ==========================================

    private UUID tournamentTeamId;

    private UUID teamId;

    private String teamName;

    private String teamShortName;

    private int randomNumber;

    // ==========================================
    // LEAGUE MATCH ANALYSIS
    // ==========================================

    private int requiredLeagueMatches;

    private int allocatedLeagueMatches;

    private int remainingLeagueMatches;

    // ==========================================
    // PLAYING DAY ANALYSIS
    // ==========================================

    private int availablePlayingDays;

    private int actualPlayingDays;

    private int daysWithoutMatches;

    private Map<LocalDate, Integer> dailyMatchCount =
            new LinkedHashMap<>();

    // ==========================================
    // DAILY MATCH DISTRIBUTION
    // ==========================================

    private int minimumMatchesPerDay;

    private int maximumMatchesPerDay;

    private double averageMatchesPerDay;

    private int dailyMatchDifference;

    // ==========================================
    // REST PERIOD ANALYSIS
    // ==========================================

    private int requiredMinimumRestMinutes;

    private Long actualMinimumRestMinutes;

    private Long actualMaximumRestMinutes;

    private Double averageRestMinutes;

    // ==========================================
    // APPEARANCE GAP ANALYSIS
    // ==========================================

    private int requiredMinimumMatchesBetweenAppearances;

    private Integer actualMinimumMatchesBetweenAppearances;

    // ==========================================
    // MATCH TIMING ANALYSIS
    // ==========================================

    private LocalDateTime firstMatchStartTime;

    private LocalDateTime lastMatchEndTime;

    // ==========================================
    // FAIRNESS VALIDATION
    // ==========================================

    private int configuredMaxMatchesPerTeamPerDay;

    private boolean dailyMatchLimitSatisfied;

    private boolean minimumRestSatisfied;

    private boolean appearanceGapSatisfied;

    private boolean allLeagueMatchesAllocated;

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

	public int getRandomNumber() {
		return randomNumber;
	}

	public void setRandomNumber(int randomNumber) {
		this.randomNumber = randomNumber;
	}

	public int getRequiredLeagueMatches() {
		return requiredLeagueMatches;
	}

	public void setRequiredLeagueMatches(int requiredLeagueMatches) {
		this.requiredLeagueMatches = requiredLeagueMatches;
	}

	public int getAllocatedLeagueMatches() {
		return allocatedLeagueMatches;
	}

	public void setAllocatedLeagueMatches(int allocatedLeagueMatches) {
		this.allocatedLeagueMatches = allocatedLeagueMatches;
	}

	public int getRemainingLeagueMatches() {
		return remainingLeagueMatches;
	}

	public void setRemainingLeagueMatches(int remainingLeagueMatches) {
		this.remainingLeagueMatches = remainingLeagueMatches;
	}

	public int getAvailablePlayingDays() {
		return availablePlayingDays;
	}

	public void setAvailablePlayingDays(int availablePlayingDays) {
		this.availablePlayingDays = availablePlayingDays;
	}

	public int getActualPlayingDays() {
		return actualPlayingDays;
	}

	public void setActualPlayingDays(int actualPlayingDays) {
		this.actualPlayingDays = actualPlayingDays;
	}

	public int getDaysWithoutMatches() {
		return daysWithoutMatches;
	}

	public void setDaysWithoutMatches(int daysWithoutMatches) {
		this.daysWithoutMatches = daysWithoutMatches;
	}

	public Map<LocalDate, Integer> getDailyMatchCount() {
		return dailyMatchCount;
	}

	public void setDailyMatchCount(Map<LocalDate, Integer> dailyMatchCount) {
		this.dailyMatchCount = dailyMatchCount;
	}

	public int getMinimumMatchesPerDay() {
		return minimumMatchesPerDay;
	}

	public void setMinimumMatchesPerDay(int minimumMatchesPerDay) {
		this.minimumMatchesPerDay = minimumMatchesPerDay;
	}

	public int getMaximumMatchesPerDay() {
		return maximumMatchesPerDay;
	}

	public void setMaximumMatchesPerDay(int maximumMatchesPerDay) {
		this.maximumMatchesPerDay = maximumMatchesPerDay;
	}

	public double getAverageMatchesPerDay() {
		return averageMatchesPerDay;
	}

	public void setAverageMatchesPerDay(double averageMatchesPerDay) {
		this.averageMatchesPerDay = averageMatchesPerDay;
	}

	public int getDailyMatchDifference() {
		return dailyMatchDifference;
	}

	public void setDailyMatchDifference(int dailyMatchDifference) {
		this.dailyMatchDifference = dailyMatchDifference;
	}

	public int getRequiredMinimumRestMinutes() {
		return requiredMinimumRestMinutes;
	}

	public void setRequiredMinimumRestMinutes(int requiredMinimumRestMinutes) {
		this.requiredMinimumRestMinutes = requiredMinimumRestMinutes;
	}

	public Long getActualMinimumRestMinutes() {
		return actualMinimumRestMinutes;
	}

	public void setActualMinimumRestMinutes(Long actualMinimumRestMinutes) {
		this.actualMinimumRestMinutes = actualMinimumRestMinutes;
	}

	public Long getActualMaximumRestMinutes() {
		return actualMaximumRestMinutes;
	}

	public void setActualMaximumRestMinutes(Long actualMaximumRestMinutes) {
		this.actualMaximumRestMinutes = actualMaximumRestMinutes;
	}

	public Double getAverageRestMinutes() {
		return averageRestMinutes;
	}

	public void setAverageRestMinutes(Double averageRestMinutes) {
		this.averageRestMinutes = averageRestMinutes;
	}

	public int getRequiredMinimumMatchesBetweenAppearances() {
		return requiredMinimumMatchesBetweenAppearances;
	}

	public void setRequiredMinimumMatchesBetweenAppearances(int requiredMinimumMatchesBetweenAppearances) {
		this.requiredMinimumMatchesBetweenAppearances = requiredMinimumMatchesBetweenAppearances;
	}

	public Integer getActualMinimumMatchesBetweenAppearances() {
		return actualMinimumMatchesBetweenAppearances;
	}

	public void setActualMinimumMatchesBetweenAppearances(Integer actualMinimumMatchesBetweenAppearances) {
		this.actualMinimumMatchesBetweenAppearances = actualMinimumMatchesBetweenAppearances;
	}

	public LocalDateTime getFirstMatchStartTime() {
		return firstMatchStartTime;
	}

	public void setFirstMatchStartTime(LocalDateTime firstMatchStartTime) {
		this.firstMatchStartTime = firstMatchStartTime;
	}

	public LocalDateTime getLastMatchEndTime() {
		return lastMatchEndTime;
	}

	public void setLastMatchEndTime(LocalDateTime lastMatchEndTime) {
		this.lastMatchEndTime = lastMatchEndTime;
	}

	public int getConfiguredMaxMatchesPerTeamPerDay() {
		return configuredMaxMatchesPerTeamPerDay;
	}

	public void setConfiguredMaxMatchesPerTeamPerDay(int configuredMaxMatchesPerTeamPerDay) {
		this.configuredMaxMatchesPerTeamPerDay = configuredMaxMatchesPerTeamPerDay;
	}

	public boolean isDailyMatchLimitSatisfied() {
		return dailyMatchLimitSatisfied;
	}

	public void setDailyMatchLimitSatisfied(boolean dailyMatchLimitSatisfied) {
		this.dailyMatchLimitSatisfied = dailyMatchLimitSatisfied;
	}

	public boolean isMinimumRestSatisfied() {
		return minimumRestSatisfied;
	}

	public void setMinimumRestSatisfied(boolean minimumRestSatisfied) {
		this.minimumRestSatisfied = minimumRestSatisfied;
	}

	public boolean isAppearanceGapSatisfied() {
		return appearanceGapSatisfied;
	}

	public void setAppearanceGapSatisfied(boolean appearanceGapSatisfied) {
		this.appearanceGapSatisfied = appearanceGapSatisfied;
	}

	public boolean isAllLeagueMatchesAllocated() {
		return allLeagueMatchesAllocated;
	}

	public void setAllLeagueMatchesAllocated(boolean allLeagueMatchesAllocated) {
		this.allLeagueMatchesAllocated = allLeagueMatchesAllocated;
	}

}