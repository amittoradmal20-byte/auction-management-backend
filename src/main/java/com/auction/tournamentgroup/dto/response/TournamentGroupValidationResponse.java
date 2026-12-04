package com.auction.tournamentgroup.dto.response;

import com.auction.tournamentgroup.enums.TournamentGroupConfigurationStatus;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class TournamentGroupValidationResponse {

    // ==========================================
    // 1. CONFIGURATION
    // ==========================================
    private UUID configurationId;

    private TournamentGroupConfigurationStatus status;

    private Long version;

    private boolean configurationValid;

    // ==========================================
    // 2. COUNTS
    // ==========================================
    private long totalGroups;

    private long totalEligibleTeams;

    private long totalAllocatedTeams;

    private long totalUnallocatedTeams;

    // ==========================================
    // 3. VALIDATION CHECKS
    // ==========================================
    private boolean duplicateTeamsFound;

    private boolean allTeamsEligible;

    private boolean minimumGroupSizeSatisfied;

    private boolean allTeamsAllocated;

    private boolean balancedGroupSizes;

    // ==========================================
    // 4. VALIDATION MESSAGES
    // ==========================================
    private List<String> warnings = new ArrayList<>();

    private List<String> errors = new ArrayList<>();

    // ==========================================
    // 5. CONSTRUCTOR
    // ==========================================
    public TournamentGroupValidationResponse() {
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

    public TournamentGroupConfigurationStatus getStatus() {
        return status;
    }

    public void setStatus(TournamentGroupConfigurationStatus status) {
        this.status = status;
    }

    public Long getVersion() {
        return version;
    }

    public void setVersion(Long version) {
        this.version = version;
    }

    public boolean isConfigurationValid() {
        return configurationValid;
    }

    public void setConfigurationValid(boolean configurationValid) {
        this.configurationValid = configurationValid;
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

    public boolean isDuplicateTeamsFound() {
        return duplicateTeamsFound;
    }

    public void setDuplicateTeamsFound(boolean duplicateTeamsFound) {
        this.duplicateTeamsFound = duplicateTeamsFound;
    }

    public boolean isAllTeamsEligible() {
        return allTeamsEligible;
    }

    public void setAllTeamsEligible(boolean allTeamsEligible) {
        this.allTeamsEligible = allTeamsEligible;
    }

    public boolean isMinimumGroupSizeSatisfied() {
        return minimumGroupSizeSatisfied;
    }

    public void setMinimumGroupSizeSatisfied(boolean minimumGroupSizeSatisfied) {
        this.minimumGroupSizeSatisfied = minimumGroupSizeSatisfied;
    }

    public boolean isAllTeamsAllocated() {
        return allTeamsAllocated;
    }

    public void setAllTeamsAllocated(boolean allTeamsAllocated) {
        this.allTeamsAllocated = allTeamsAllocated;
    }

    public boolean isBalancedGroupSizes() {
        return balancedGroupSizes;
    }

    public void setBalancedGroupSizes(boolean balancedGroupSizes) {
        this.balancedGroupSizes = balancedGroupSizes;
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
