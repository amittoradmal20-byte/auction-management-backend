package com.auction.tournamentgroup.dto.response;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class TournamentGroupResponse {

    // ==========================================
    // 1. GROUP DETAILS
    // ==========================================
    private UUID id;

    private UUID configurationId;

    private String name;

    private String description;

    private Integer displayOrder;

    // ==========================================
    // 2. TEAM ALLOCATION
    // ==========================================
    private long totalTeams;

    private List<TournamentGroupTeamResponse> teams = new ArrayList<>();

    // ==========================================
    // 3. AUDIT
    // ==========================================
    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    // ==========================================
    // 4. CONSTRUCTOR
    // ==========================================
    public TournamentGroupResponse() {
    }

    // ==========================================
    // 5. GETTERS AND SETTERS
    // ==========================================
    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public UUID getConfigurationId() {
        return configurationId;
    }

    public void setConfigurationId(UUID configurationId) {
        this.configurationId = configurationId;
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

    public Integer getDisplayOrder() {
        return displayOrder;
    }

    public void setDisplayOrder(Integer displayOrder) {
        this.displayOrder = displayOrder;
    }

    public long getTotalTeams() {
        return totalTeams;
    }

    public void setTotalTeams(long totalTeams) {
        this.totalTeams = totalTeams;
    }

    public List<TournamentGroupTeamResponse> getTeams() {
        return teams;
    }

    public void setTeams(List<TournamentGroupTeamResponse> teams) {
        this.teams = teams;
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
