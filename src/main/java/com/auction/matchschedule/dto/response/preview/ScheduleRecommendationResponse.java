package com.auction.matchschedule.dto.response.preview;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.auction.matchschedule.dto.request.MatchScheduleCreateRequest;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ScheduleRecommendationResponse {

    // ==========================================
    // RECOMMENDATION IDENTIFICATION
    // ==========================================

    private String recommendationCode;

    private String category;

    private String severity;

    private int priority;

    // ==========================================
    // RECOMMENDATION DETAILS
    // ==========================================

    private String title;

    private String description;

    private String reason;

    private String expectedBenefit;

    // ==========================================
    // CONFIGURATION CHANGES
    // ==========================================

    private Map<String, Object> currentValues =
            new LinkedHashMap<>();

    private Map<String, Object> recommendedValues =
            new LinkedHashMap<>();

    private MatchScheduleCreateRequest recommendedConfiguration;

    // ==========================================
    // SIMULATION RESULT
    // ==========================================

    private boolean simulationPerformed;

    private Boolean simulationSuccessful;

    private String simulationMessage;

    // ==========================================
    // CAPACITY COMPARISON
    // ==========================================

    private ScheduleCapacityResponse currentCapacity;

    private ScheduleCapacityResponse recommendedCapacity;

    // ==========================================
    // DAY-WISE DISTRIBUTION COMPARISON
    // ==========================================

    private List<ScheduleDayAnalysisResponse> currentDayAnalysis =
            new ArrayList<>();

    private List<ScheduleDayAnalysisResponse> recommendedDayAnalysis =
            new ArrayList<>();

    // ==========================================
    // TEAM-WISE DISTRIBUTION COMPARISON
    // ==========================================

    private List<ScheduleTeamAnalysisResponse> currentTeamAnalysis =
            new ArrayList<>();

    private List<ScheduleTeamAnalysisResponse> recommendedTeamAnalysis =
            new ArrayList<>();

    // ==========================================
    // IMPROVEMENT ANALYSIS
    // ==========================================

    private Double currentBalanceScore;

    private Double recommendedBalanceScore;

    private Double improvementPercentage;

    private boolean improvementVerified;

    // ==========================================
    // RECOMMENDATION ACTION
    // ==========================================

    private boolean applicable;

    private boolean requiresOrganizerApproval = true;

    private List<String> benefits =
            new ArrayList<>();

    private List<String> warnings =
            new ArrayList<>();

	public String getRecommendationCode() {
		return recommendationCode;
	}

	public void setRecommendationCode(String recommendationCode) {
		this.recommendationCode = recommendationCode;
	}

	public String getCategory() {
		return category;
	}

	public void setCategory(String category) {
		this.category = category;
	}

	public String getSeverity() {
		return severity;
	}

	public void setSeverity(String severity) {
		this.severity = severity;
	}

	public int getPriority() {
		return priority;
	}

	public void setPriority(int priority) {
		this.priority = priority;
	}

	public String getTitle() {
		return title;
	}

	public void setTitle(String title) {
		this.title = title;
	}

	public String getDescription() {
		return description;
	}

	public void setDescription(String description) {
		this.description = description;
	}

	public String getReason() {
		return reason;
	}

	public void setReason(String reason) {
		this.reason = reason;
	}

	public String getExpectedBenefit() {
		return expectedBenefit;
	}

	public void setExpectedBenefit(String expectedBenefit) {
		this.expectedBenefit = expectedBenefit;
	}

	public Map<String, Object> getCurrentValues() {
		return currentValues;
	}

	public void setCurrentValues(Map<String, Object> currentValues) {
		this.currentValues = currentValues;
	}

	public Map<String, Object> getRecommendedValues() {
		return recommendedValues;
	}

	public void setRecommendedValues(Map<String, Object> recommendedValues) {
		this.recommendedValues = recommendedValues;
	}

	public MatchScheduleCreateRequest getRecommendedConfiguration() {
		return recommendedConfiguration;
	}

	public void setRecommendedConfiguration(MatchScheduleCreateRequest recommendedConfiguration) {
		this.recommendedConfiguration = recommendedConfiguration;
	}

	public boolean isSimulationPerformed() {
		return simulationPerformed;
	}

	public void setSimulationPerformed(boolean simulationPerformed) {
		this.simulationPerformed = simulationPerformed;
	}

	public Boolean getSimulationSuccessful() {
		return simulationSuccessful;
	}

	public void setSimulationSuccessful(Boolean simulationSuccessful) {
		this.simulationSuccessful = simulationSuccessful;
	}

	public String getSimulationMessage() {
		return simulationMessage;
	}

	public void setSimulationMessage(String simulationMessage) {
		this.simulationMessage = simulationMessage;
	}

	public ScheduleCapacityResponse getCurrentCapacity() {
		return currentCapacity;
	}

	public void setCurrentCapacity(ScheduleCapacityResponse currentCapacity) {
		this.currentCapacity = currentCapacity;
	}

	public ScheduleCapacityResponse getRecommendedCapacity() {
		return recommendedCapacity;
	}

	public void setRecommendedCapacity(ScheduleCapacityResponse recommendedCapacity) {
		this.recommendedCapacity = recommendedCapacity;
	}

	public List<ScheduleDayAnalysisResponse> getCurrentDayAnalysis() {
		return currentDayAnalysis;
	}

	public void setCurrentDayAnalysis(List<ScheduleDayAnalysisResponse> currentDayAnalysis) {
		this.currentDayAnalysis = currentDayAnalysis;
	}

	public List<ScheduleDayAnalysisResponse> getRecommendedDayAnalysis() {
		return recommendedDayAnalysis;
	}

	public void setRecommendedDayAnalysis(List<ScheduleDayAnalysisResponse> recommendedDayAnalysis) {
		this.recommendedDayAnalysis = recommendedDayAnalysis;
	}

	public List<ScheduleTeamAnalysisResponse> getCurrentTeamAnalysis() {
		return currentTeamAnalysis;
	}

	public void setCurrentTeamAnalysis(List<ScheduleTeamAnalysisResponse> currentTeamAnalysis) {
		this.currentTeamAnalysis = currentTeamAnalysis;
	}

	public List<ScheduleTeamAnalysisResponse> getRecommendedTeamAnalysis() {
		return recommendedTeamAnalysis;
	}

	public void setRecommendedTeamAnalysis(List<ScheduleTeamAnalysisResponse> recommendedTeamAnalysis) {
		this.recommendedTeamAnalysis = recommendedTeamAnalysis;
	}

	public Double getCurrentBalanceScore() {
		return currentBalanceScore;
	}

	public void setCurrentBalanceScore(Double currentBalanceScore) {
		this.currentBalanceScore = currentBalanceScore;
	}

	public Double getRecommendedBalanceScore() {
		return recommendedBalanceScore;
	}

	public void setRecommendedBalanceScore(Double recommendedBalanceScore) {
		this.recommendedBalanceScore = recommendedBalanceScore;
	}

	public Double getImprovementPercentage() {
		return improvementPercentage;
	}

	public void setImprovementPercentage(Double improvementPercentage) {
		this.improvementPercentage = improvementPercentage;
	}

	public boolean isImprovementVerified() {
		return improvementVerified;
	}

	public void setImprovementVerified(boolean improvementVerified) {
		this.improvementVerified = improvementVerified;
	}

	public boolean isApplicable() {
		return applicable;
	}

	public void setApplicable(boolean applicable) {
		this.applicable = applicable;
	}

	public boolean isRequiresOrganizerApproval() {
		return requiresOrganizerApproval;
	}

	public void setRequiresOrganizerApproval(boolean requiresOrganizerApproval) {
		this.requiresOrganizerApproval = requiresOrganizerApproval;
	}

	public List<String> getBenefits() {
		return benefits;
	}

	public void setBenefits(List<String> benefits) {
		this.benefits = benefits;
	}

	public List<String> getWarnings() {
		return warnings;
	}

	public void setWarnings(List<String> warnings) {
		this.warnings = warnings;
	}

}