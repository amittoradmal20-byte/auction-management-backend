package com.auction.tournamentgroup.dto.response;

import com.auction.tournamentgroup.enums.GroupAllocationMethod;
import com.auction.tournamentgroup.enums.TournamentGroupConfigurationStatus;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class TournamentGroupAllocationResponse {

    // ==========================================
    // 1. CONFIGURATION
    // ==========================================
    private UUID configurationId;

    private Long version;

    private GroupAllocationMethod allocationMethod;

    private Long randomSeed;

    private TournamentGroupConfigurationStatus status;

    // ==========================================
    // 2. ALLOCATION SUMMARY
    // ==========================================
    private long totalGroups;

    private long totalEligibleTeams;

    private long totalAllocatedTeams;

    private long totalUnallocatedTeams;

    // ==========================================
    // 3. ALLOCATIONS
    // ==========================================
    private List<TournamentGroupResponse> groups = new ArrayList<>();

    private List<TournamentGroupEligibleTeamResponse> unallocatedTeams = new ArrayList<>();

    // ==========================================
    // 4. CONSTRUCTOR
    // ==========================================
    public TournamentGroupAllocationResponse() {
    }

    // ==========================================
    // 5. GETTERS AND SETTERS
    // ==========================================
    public UUID getConfigurationId() {
        return configurationId;
    }

    public void setConfigurationId(UUID configurationId) {
        this.configurationId = configurationId;
    }

    public Long getVersion() {
        return version;
    }

    public void setVersion(Long version) {
        this.version = version;
    }

    public GroupAllocationMethod getAllocationMethod() {
        return allocationMethod;
    }

    public void setAllocationMethod(GroupAllocationMethod allocationMethod) {
        this.allocationMethod = allocationMethod;
    }

    public Long getRandomSeed() {
        return randomSeed;
    }

    public void setRandomSeed(Long randomSeed) {
        this.randomSeed = randomSeed;
    }

    public TournamentGroupConfigurationStatus getStatus() {
        return status;
    }

    public void setStatus(TournamentGroupConfigurationStatus status) {
        this.status = status;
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

    public List<TournamentGroupResponse> getGroups() {
        return groups;
    }

    public void setGroups(List<TournamentGroupResponse> groups) {
        this.groups = groups;
    }

    public List<TournamentGroupEligibleTeamResponse> getUnallocatedTeams() {
        return unallocatedTeams;
    }

    public void setUnallocatedTeams(List<TournamentGroupEligibleTeamResponse> unallocatedTeams) {
        this.unallocatedTeams = unallocatedTeams;
    }
}
