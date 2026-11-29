package com.auction.matchschedule.dto.response.preview;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ScheduleAnalysisResponse {

    // ==========================================
    // CAPACITY ANALYSIS
    // ==========================================

    private ScheduleCapacityResponse capacity;

    // ==========================================
    // DAY-WISE ANALYSIS
    // ==========================================

    private List<ScheduleDayAnalysisResponse> dayAnalysis =
            new ArrayList<>();

    private int totalUtilizedPlayingDays;

    private int unusedPlayingDays;

    private int minimumMatchesPerDay;

    private int maximumMatchesPerDay;

    private double averageMatchesPerDay;

    private int dailyMatchDifference;

    private Integer busiestDayNumber;

    private Integer leastBusyDayNumber;

    // ==========================================
    // TEAM-WISE ANALYSIS
    // ==========================================

    private List<ScheduleTeamAnalysisResponse> teamAnalysis =
            new ArrayList<>();

    private int teamsPlayingOnAllAvailableDays;

    private int teamsWithDaysWithoutMatches;

    private int maximumTeamDailyMatchDifference;

    private double averageTeamDailyMatchDifference;

    // ==========================================
    // FIXTURE ALLOCATION SUMMARY
    // ==========================================

    private int allocatedLeagueMatches;

    private int allocatedPlayoffMatches;

    private int totalAllocatedMatches;

    private int unallocatedMatches;

    private boolean allocationSuccessful;

    // ==========================================
    // FAIRNESS VALIDATION
    // ==========================================

    private boolean validationPerformed;

    private boolean equalLeagueMatchDistribution;

    private boolean dailyMatchLimitSatisfied;

    private boolean minimumRestSatisfied;

    private boolean appearanceGapSatisfied;

    private boolean noTeamOverlaps;

    private boolean noGroundOverlaps;

    private boolean allMandatoryConstraintsSatisfied;

    // ==========================================
    // PLAYOFF ANALYSIS
    // ==========================================

    private boolean playoffsEnabled;

    private boolean playoffAllocationSuccessful;

    private boolean playoffDependenciesSatisfied;

    private LocalDateTime leagueCompletionTime;

    private LocalDateTime firstPlayoffStartTime;

    private LocalDateTime finalMatchCompletionTime;

    private Long leagueToPlayoffRestMinutes;

    private Boolean leagueToPlayoffRestSatisfied;

    // ==========================================
    // SCHEDULING QUALITY SCORES
    // ==========================================

    private Double dayBalanceScore;

    private Double teamBalanceScore;

    private Double overallBalanceScore;

    private String balanceRating;

    // ==========================================
    // ANALYSIS MESSAGES
    // ==========================================

    private List<String> strengths =
            new ArrayList<>();

    private List<String> observations =
            new ArrayList<>();

    private List<String> warnings =
            new ArrayList<>();

    private List<String> errors =
            new ArrayList<>();

	public ScheduleCapacityResponse getCapacity() {
		return capacity;
	}

	public void setCapacity(ScheduleCapacityResponse capacity) {
		this.capacity = capacity;
	}

	public List<ScheduleDayAnalysisResponse> getDayAnalysis() {
		return dayAnalysis;
	}

	public void setDayAnalysis(List<ScheduleDayAnalysisResponse> dayAnalysis) {
		this.dayAnalysis = dayAnalysis;
	}

	public int getTotalUtilizedPlayingDays() {
		return totalUtilizedPlayingDays;
	}

	public void setTotalUtilizedPlayingDays(int totalUtilizedPlayingDays) {
		this.totalUtilizedPlayingDays = totalUtilizedPlayingDays;
	}

	public int getUnusedPlayingDays() {
		return unusedPlayingDays;
	}

	public void setUnusedPlayingDays(int unusedPlayingDays) {
		this.unusedPlayingDays = unusedPlayingDays;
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

	public Integer getBusiestDayNumber() {
		return busiestDayNumber;
	}

	public void setBusiestDayNumber(Integer busiestDayNumber) {
		this.busiestDayNumber = busiestDayNumber;
	}

	public Integer getLeastBusyDayNumber() {
		return leastBusyDayNumber;
	}

	public void setLeastBusyDayNumber(Integer leastBusyDayNumber) {
		this.leastBusyDayNumber = leastBusyDayNumber;
	}

	public List<ScheduleTeamAnalysisResponse> getTeamAnalysis() {
		return teamAnalysis;
	}

	public void setTeamAnalysis(List<ScheduleTeamAnalysisResponse> teamAnalysis) {
		this.teamAnalysis = teamAnalysis;
	}

	public int getTeamsPlayingOnAllAvailableDays() {
		return teamsPlayingOnAllAvailableDays;
	}

	public void setTeamsPlayingOnAllAvailableDays(int teamsPlayingOnAllAvailableDays) {
		this.teamsPlayingOnAllAvailableDays = teamsPlayingOnAllAvailableDays;
	}

	public int getTeamsWithDaysWithoutMatches() {
		return teamsWithDaysWithoutMatches;
	}

	public void setTeamsWithDaysWithoutMatches(int teamsWithDaysWithoutMatches) {
		this.teamsWithDaysWithoutMatches = teamsWithDaysWithoutMatches;
	}

	public int getMaximumTeamDailyMatchDifference() {
		return maximumTeamDailyMatchDifference;
	}

	public void setMaximumTeamDailyMatchDifference(int maximumTeamDailyMatchDifference) {
		this.maximumTeamDailyMatchDifference = maximumTeamDailyMatchDifference;
	}

	public double getAverageTeamDailyMatchDifference() {
		return averageTeamDailyMatchDifference;
	}

	public void setAverageTeamDailyMatchDifference(double averageTeamDailyMatchDifference) {
		this.averageTeamDailyMatchDifference = averageTeamDailyMatchDifference;
	}

	public int getAllocatedLeagueMatches() {
		return allocatedLeagueMatches;
	}

	public void setAllocatedLeagueMatches(int allocatedLeagueMatches) {
		this.allocatedLeagueMatches = allocatedLeagueMatches;
	}

	public int getAllocatedPlayoffMatches() {
		return allocatedPlayoffMatches;
	}

	public void setAllocatedPlayoffMatches(int allocatedPlayoffMatches) {
		this.allocatedPlayoffMatches = allocatedPlayoffMatches;
	}

	public int getTotalAllocatedMatches() {
		return totalAllocatedMatches;
	}

	public void setTotalAllocatedMatches(int totalAllocatedMatches) {
		this.totalAllocatedMatches = totalAllocatedMatches;
	}

	public int getUnallocatedMatches() {
		return unallocatedMatches;
	}

	public void setUnallocatedMatches(int unallocatedMatches) {
		this.unallocatedMatches = unallocatedMatches;
	}

	public boolean isAllocationSuccessful() {
		return allocationSuccessful;
	}

	public void setAllocationSuccessful(boolean allocationSuccessful) {
		this.allocationSuccessful = allocationSuccessful;
	}

	public boolean isValidationPerformed() {
		return validationPerformed;
	}

	public void setValidationPerformed(boolean validationPerformed) {
		this.validationPerformed = validationPerformed;
	}

	public boolean isEqualLeagueMatchDistribution() {
		return equalLeagueMatchDistribution;
	}

	public void setEqualLeagueMatchDistribution(boolean equalLeagueMatchDistribution) {
		this.equalLeagueMatchDistribution = equalLeagueMatchDistribution;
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

	public boolean isNoTeamOverlaps() {
		return noTeamOverlaps;
	}

	public void setNoTeamOverlaps(boolean noTeamOverlaps) {
		this.noTeamOverlaps = noTeamOverlaps;
	}

	public boolean isNoGroundOverlaps() {
		return noGroundOverlaps;
	}

	public void setNoGroundOverlaps(boolean noGroundOverlaps) {
		this.noGroundOverlaps = noGroundOverlaps;
	}

	public boolean isAllMandatoryConstraintsSatisfied() {
		return allMandatoryConstraintsSatisfied;
	}

	public void setAllMandatoryConstraintsSatisfied(boolean allMandatoryConstraintsSatisfied) {
		this.allMandatoryConstraintsSatisfied = allMandatoryConstraintsSatisfied;
	}

	public boolean isPlayoffsEnabled() {
		return playoffsEnabled;
	}

	public void setPlayoffsEnabled(boolean playoffsEnabled) {
		this.playoffsEnabled = playoffsEnabled;
	}

	public boolean isPlayoffAllocationSuccessful() {
		return playoffAllocationSuccessful;
	}

	public void setPlayoffAllocationSuccessful(boolean playoffAllocationSuccessful) {
		this.playoffAllocationSuccessful = playoffAllocationSuccessful;
	}

	public boolean isPlayoffDependenciesSatisfied() {
		return playoffDependenciesSatisfied;
	}

	public void setPlayoffDependenciesSatisfied(boolean playoffDependenciesSatisfied) {
		this.playoffDependenciesSatisfied = playoffDependenciesSatisfied;
	}

	public LocalDateTime getLeagueCompletionTime() {
		return leagueCompletionTime;
	}

	public void setLeagueCompletionTime(LocalDateTime leagueCompletionTime) {
		this.leagueCompletionTime = leagueCompletionTime;
	}

	public LocalDateTime getFirstPlayoffStartTime() {
		return firstPlayoffStartTime;
	}

	public void setFirstPlayoffStartTime(LocalDateTime firstPlayoffStartTime) {
		this.firstPlayoffStartTime = firstPlayoffStartTime;
	}

	public LocalDateTime getFinalMatchCompletionTime() {
		return finalMatchCompletionTime;
	}

	public void setFinalMatchCompletionTime(LocalDateTime finalMatchCompletionTime) {
		this.finalMatchCompletionTime = finalMatchCompletionTime;
	}

	public Long getLeagueToPlayoffRestMinutes() {
		return leagueToPlayoffRestMinutes;
	}

	public void setLeagueToPlayoffRestMinutes(Long leagueToPlayoffRestMinutes) {
		this.leagueToPlayoffRestMinutes = leagueToPlayoffRestMinutes;
	}

	public Boolean getLeagueToPlayoffRestSatisfied() {
		return leagueToPlayoffRestSatisfied;
	}

	public void setLeagueToPlayoffRestSatisfied(Boolean leagueToPlayoffRestSatisfied) {
		this.leagueToPlayoffRestSatisfied = leagueToPlayoffRestSatisfied;
	}

	public Double getDayBalanceScore() {
		return dayBalanceScore;
	}

	public void setDayBalanceScore(Double dayBalanceScore) {
		this.dayBalanceScore = dayBalanceScore;
	}

	public Double getTeamBalanceScore() {
		return teamBalanceScore;
	}

	public void setTeamBalanceScore(Double teamBalanceScore) {
		this.teamBalanceScore = teamBalanceScore;
	}

	public Double getOverallBalanceScore() {
		return overallBalanceScore;
	}

	public void setOverallBalanceScore(Double overallBalanceScore) {
		this.overallBalanceScore = overallBalanceScore;
	}

	public String getBalanceRating() {
		return balanceRating;
	}

	public void setBalanceRating(String balanceRating) {
		this.balanceRating = balanceRating;
	}

	public List<String> getStrengths() {
		return strengths;
	}

	public void setStrengths(List<String> strengths) {
		this.strengths = strengths;
	}

	public List<String> getObservations() {
		return observations;
	}

	public void setObservations(List<String> observations) {
		this.observations = observations;
	}

	public List<String> getWarnings() {
		return warnings;
	}

	public void setWarnings(List<String> warnings) {
		this.warnings = warnings;
	}

	public List<String> getErrors() {
		return errors;
	}

	public void setErrors(List<String> errors) {
		this.errors = errors;
	}

}