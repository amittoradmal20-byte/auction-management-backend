package com.auction.matchschedule.dto.response.preview;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.auction.matchschedule.dto.request.MatchScheduleCreateRequest;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class MatchSchedulePreviewResponse {

    // ==========================================
    // TOURNAMENT INFORMATION
    // ==========================================

    private UUID tournamentId;

    private String tournamentName;

    private String tournamentLogoUrl;

    private String scheduleName;

    // ==========================================
    // PREVIEW STATUS
    // ==========================================

    private boolean previewSuccessful;

    private boolean simulationPerformed;

    private boolean configurationValid;

    private boolean readyToCreate;

    private String previewStatus;

    private String message;

    // ==========================================
    // PREVIEW CONFIGURATION
    // ==========================================

    private MatchScheduleCreateRequest configuration;

    private Long randomSeed;

    // ==========================================
    // MATCH SUMMARY
    // ==========================================

    private int totalTeams;

    private int totalLeagueMatches;

    private int totalPlayoffMatches;

    private int totalMatches;

    private int totalAllocatedMatches;

    private int totalPlayingDays;

    // ==========================================
    // TEMPORARY TEAM DRAWS
    // ==========================================

    private List<SchedulePreviewTeamDrawResponse> teamDraws =
            new ArrayList<>();

    // ==========================================
    // TEMPORARY MATCH FIXTURES
    // ==========================================

    private List<SchedulePreviewFixtureResponse> fixtures =
            new ArrayList<>();

    // ==========================================
    // CONSOLIDATED SCHEDULE ANALYSIS
    // ==========================================

    private ScheduleAnalysisResponse analysis;

    // ==========================================
    // SMART RECOMMENDATIONS
    // ==========================================

    private List<ScheduleRecommendationResponse> recommendations =
            new ArrayList<>();

    // ==========================================
    // PREVIEW MESSAGES
    // ==========================================

    private List<String> warnings =
            new ArrayList<>();

    private List<String> errors =
            new ArrayList<>();

    // ==========================================
    // PREVIEW METADATA
    // ==========================================

    private LocalDateTime previewGeneratedAt;

    private long processingTimeMillis;

	public UUID getTournamentId() {
		return tournamentId;
	}

	public void setTournamentId(UUID tournamentId) {
		this.tournamentId = tournamentId;
	}

	public String getTournamentName() {
		return tournamentName;
	}

	public void setTournamentName(String tournamentName) {
		this.tournamentName = tournamentName;
	}

	public String getTournamentLogoUrl() {
		return tournamentLogoUrl;
	}

	public void setTournamentLogoUrl(String tournamentLogoUrl) {
		this.tournamentLogoUrl = tournamentLogoUrl;
	}

	public String getScheduleName() {
		return scheduleName;
	}

	public void setScheduleName(String scheduleName) {
		this.scheduleName = scheduleName;
	}

	public boolean isPreviewSuccessful() {
		return previewSuccessful;
	}

	public void setPreviewSuccessful(boolean previewSuccessful) {
		this.previewSuccessful = previewSuccessful;
	}

	public boolean isSimulationPerformed() {
		return simulationPerformed;
	}

	public void setSimulationPerformed(boolean simulationPerformed) {
		this.simulationPerformed = simulationPerformed;
	}

	public boolean isConfigurationValid() {
		return configurationValid;
	}

	public void setConfigurationValid(boolean configurationValid) {
		this.configurationValid = configurationValid;
	}

	public boolean isReadyToCreate() {
		return readyToCreate;
	}

	public void setReadyToCreate(boolean readyToCreate) {
		this.readyToCreate = readyToCreate;
	}

	public String getPreviewStatus() {
		return previewStatus;
	}

	public void setPreviewStatus(String previewStatus) {
		this.previewStatus = previewStatus;
	}

	public String getMessage() {
		return message;
	}

	public void setMessage(String message) {
		this.message = message;
	}

	public MatchScheduleCreateRequest getConfiguration() {
		return configuration;
	}

	public void setConfiguration(MatchScheduleCreateRequest configuration) {
		this.configuration = configuration;
	}

	public Long getRandomSeed() {
		return randomSeed;
	}

	public void setRandomSeed(Long randomSeed) {
		this.randomSeed = randomSeed;
	}

	public int getTotalTeams() {
		return totalTeams;
	}

	public void setTotalTeams(int totalTeams) {
		this.totalTeams = totalTeams;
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

	public int getTotalMatches() {
		return totalMatches;
	}

	public void setTotalMatches(int totalMatches) {
		this.totalMatches = totalMatches;
	}

	public int getTotalAllocatedMatches() {
		return totalAllocatedMatches;
	}

	public void setTotalAllocatedMatches(int totalAllocatedMatches) {
		this.totalAllocatedMatches = totalAllocatedMatches;
	}

	public int getTotalPlayingDays() {
		return totalPlayingDays;
	}

	public void setTotalPlayingDays(int totalPlayingDays) {
		this.totalPlayingDays = totalPlayingDays;
	}

	public List<SchedulePreviewTeamDrawResponse> getTeamDraws() {
		return teamDraws;
	}

	public void setTeamDraws(List<SchedulePreviewTeamDrawResponse> teamDraws) {
		this.teamDraws = teamDraws;
	}

	public List<SchedulePreviewFixtureResponse> getFixtures() {
		return fixtures;
	}

	public void setFixtures(List<SchedulePreviewFixtureResponse> fixtures) {
		this.fixtures = fixtures;
	}

	public ScheduleAnalysisResponse getAnalysis() {
		return analysis;
	}

	public void setAnalysis(ScheduleAnalysisResponse analysis) {
		this.analysis = analysis;
	}

	public List<ScheduleRecommendationResponse> getRecommendations() {
		return recommendations;
	}

	public void setRecommendations(List<ScheduleRecommendationResponse> recommendations) {
		this.recommendations = recommendations;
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

	public LocalDateTime getPreviewGeneratedAt() {
		return previewGeneratedAt;
	}

	public void setPreviewGeneratedAt(LocalDateTime previewGeneratedAt) {
		this.previewGeneratedAt = previewGeneratedAt;
	}

	public long getProcessingTimeMillis() {
		return processingTimeMillis;
	}

	public void setProcessingTimeMillis(long processingTimeMillis) {
		this.processingTimeMillis = processingTimeMillis;
	}

}