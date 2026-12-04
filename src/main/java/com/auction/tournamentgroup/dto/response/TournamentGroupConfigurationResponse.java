package com.auction.tournamentgroup.dto.response;

import com.auction.tournamentgroup.enums.GroupAllocationMethod;
import com.auction.tournamentgroup.enums.TournamentGroupConfigurationStatus;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class TournamentGroupConfigurationResponse {

    // ==========================================
    // 1. IDENTIFICATION
    // ==========================================
    private UUID id;

    private UUID tournamentId;

    private String tournamentName;

    // ==========================================
    // 2. CONFIGURATION DETAILS
    // ==========================================
    private String name;

    private String description;

    private TournamentGroupConfigurationStatus status;

    private GroupAllocationMethod allocationMethod;

    private Long randomSeed;

    private Long version;

    // ==========================================
    // 3. ALLOCATION SUMMARY
    // ==========================================
    private long totalGroups;

    private long totalEligibleTeams;

    private long totalAllocatedTeams;

    private long totalUnallocatedTeams;

    // ==========================================
    // 4. GROUPS
    // ==========================================
    private List<TournamentGroupResponse> groups = new ArrayList<>();

    // ==========================================
    // 5. AUDIT
    // ==========================================
    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    // ==========================================
    // 6. CONSTRUCTOR
    // ==========================================
    public TournamentGroupConfigurationResponse() {
    }

    // ==========================================
    // 7. GETTERS AND SETTERS
    // ==========================================
    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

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

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public TournamentGroupConfigurationStatus getStatus() {
        return status;
    }

    public void setStatus(TournamentGroupConfigurationStatus status) {
        this.status = status;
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

    public Long getVersion() {
        return version;
    }

    public void setVersion(Long version) {
        this.version = version;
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

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
