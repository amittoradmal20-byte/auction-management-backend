package com.auction.matchschedule.dto.response;

import java.util.UUID;

public class QualificationSlotResponse {

    // ==========================================
    // 1. FIELDS
    // ==========================================
    private UUID groupId;

    private String groupName;

    private Integer qualificationRank;

    // ==========================================
    // 2. GETTERS AND SETTERS
    // ==========================================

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

    public Integer getQualificationRank() {
        return qualificationRank;
    }

    public void setQualificationRank(Integer qualificationRank) {
        this.qualificationRank = qualificationRank;
    }

}
