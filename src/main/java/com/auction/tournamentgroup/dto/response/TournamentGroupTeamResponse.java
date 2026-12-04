package com.auction.tournamentgroup.dto.response;

import java.time.LocalDateTime;
import java.util.UUID;

public class TournamentGroupTeamResponse {

    // ==========================================
    // 1. ALLOCATION DETAILS
    // ==========================================
    private UUID id;

    private UUID configurationId;

    private UUID groupId;

    private Integer displayOrder;

    // ==========================================
    // 2. TEAM DETAILS
    // ==========================================
    private UUID tournamentTeamId;

    private UUID teamId;

    private String teamName;

    private String teamShortName;

    private String teamLogoUrl;

    private String status;

    // ==========================================
    // 3. AUDIT
    // ==========================================
    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    // ==========================================
    // 4. CONSTRUCTOR
    // ==========================================
    public TournamentGroupTeamResponse() {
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

    public UUID getGroupId() {
        return groupId;
    }

    public void setGroupId(UUID groupId) {
        this.groupId = groupId;
    }

    public Integer getDisplayOrder() {
        return displayOrder;
    }

    public void setDisplayOrder(Integer displayOrder) {
        this.displayOrder = displayOrder;
    }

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

    public String getTeamLogoUrl() {
        return teamLogoUrl;
    }

    public void setTeamLogoUrl(String teamLogoUrl) {
        this.teamLogoUrl = teamLogoUrl;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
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
