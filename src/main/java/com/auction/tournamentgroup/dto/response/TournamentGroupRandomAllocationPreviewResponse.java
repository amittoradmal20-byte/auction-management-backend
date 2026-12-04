package com.auction.tournamentgroup.dto.response;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class TournamentGroupRandomAllocationPreviewResponse {

    // ==========================================
    // 1. PREVIEW DETAILS
    // ==========================================
    private UUID configurationId;

    private Long expectedVersion;

    private Long randomSeed;

    private boolean previewSuccessful;

    // ==========================================
    // 2. ALLOCATION SUMMARY
    // ==========================================
    private long totalGroups;

    private long totalEligibleTeams;

    private long totalAllocatedTeams;

    private long totalUnallocatedTeams;

    private boolean balancedGroupSizes;

    // ==========================================
    // 3. PROPOSED ALLOCATIONS
    // ==========================================
    private List<TournamentGroupResponse> groups = new ArrayList<>();

    // ==========================================
    // 4. VALIDATION MESSAGES
    // ==========================================
    private List<String> warnings = new ArrayList<>();

    private List<String> errors = new ArrayList<>();

    // ==========================================
    // 5. CONSTRUCTOR
    // ==========================================
    public TournamentGroupRandomAllocationPreviewResponse() {
    }

    // ==========================================
    // 6. GETTERS AND SETTERS
    // ==========================================
    public UUID getConfigurationId() {
        return configurationId;
    }

    public void setConfigurationId(UUID configurationId) {
        this.configurationId = configurationId;
    }

    public Long getExpectedVersion() {
        return expectedVersion;
    }

    public void setExpectedVersion(Long expectedVersion) {
        this.expectedVersion = expectedVersion;
    }

    public Long getRandomSeed() {
        return randomSeed;
    }

    public void setRandomSeed(Long randomSeed) {
        this.randomSeed = randomSeed;
    }

    public boolean isPreviewSuccessful() {
        return previewSuccessful;
    }

    public void setPreviewSuccessful(boolean previewSuccessful) {
        this.previewSuccessful = previewSuccessful;
    }

    public long getTotalGroups() {
        return totalGroups;
    }

    public void setTotalGroups(long totalGroups) {
        this.totalGroups = totalGroups;
    }

    public long getTotalEligibleTeams() {
        return totalEligibleTeams;
    }

    public void setTotalEligibleTeams(long totalEligibleTeams) {
        this.totalEligibleTeams = totalEligibleTeams;
    }

    public long getTotalAllocatedTeams() {
        return totalAllocatedTeams;
    }

    public void setTotalAllocatedTeams(long totalAllocatedTeams) {
        this.totalAllocatedTeams = totalAllocatedTeams;
    }

    public long getTotalUnallocatedTeams() {
        return totalUnallocatedTeams;
    }

    public void setTotalUnallocatedTeams(long totalUnallocatedTeams) {
        this.totalUnallocatedTeams = totalUnallocatedTeams;
    }

    public boolean isBalancedGroupSizes() {
        return balancedGroupSizes;
    }

    public void setBalancedGroupSizes(boolean balancedGroupSizes) {
        this.balancedGroupSizes = balancedGroupSizes;
    }

    public List<TournamentGroupResponse> getGroups() {
        return groups;
    }

    public void setGroups(List<TournamentGroupResponse> groups) {
        this.groups = groups;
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
