package com.auction.tournamentgroup.dto.response;

import java.util.UUID;

public class TournamentGroupEligibleTeamResponse {

    // ==========================================
    // 1. TEAM DETAILS
    // ==========================================
    private UUID tournamentTeamId;

    private UUID teamId;

    private String teamName;

    private String teamShortName;

    private String teamLogoUrl;

    private String status;

    // ==========================================
    // 2. CURRENT ALLOCATION
    // ==========================================
    private UUID groupId;

    private String groupName;

    private boolean allocated;

    // ==========================================
    // 3. CONSTRUCTOR
    // ==========================================
    public TournamentGroupEligibleTeamResponse() {
    }

    // ==========================================
    // 4. GETTERS AND SETTERS
    // ==========================================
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

    public UUID getGroupId() {
        return groupId;
    }

    public void setGroupId(UUID groupId) {
        this.groupId = groupId;
    }

    public String getGroupName() {
        return groupName;
    }

    public void setGroupName(String groupName) {
        this.groupName = groupName;
    }

    public boolean isAllocated() {
        return allocated;
    }

    public void setAllocated(boolean allocated) {
        this.allocated = allocated;
    }
}
