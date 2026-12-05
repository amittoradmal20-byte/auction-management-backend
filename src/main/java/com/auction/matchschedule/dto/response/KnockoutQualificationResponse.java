package com.auction.matchschedule.dto.response;

import java.util.UUID;
import java.util.List;

public class KnockoutQualificationResponse {

    // ==========================================
    // 1. FIELDS
    // ==========================================
    private UUID matchScheduleId;

    private UUID groupConfigurationId;

    private Long groupConfigurationVersion;

    private Long version;

    private Integer qualifiersPerGroup;

    private Integer totalQualifiers;

    private List<QualificationSlotResponse> qualificationSlots;

    // ==========================================
    // 2. GETTERS AND SETTERS
    // ==========================================

    public UUID getMatchScheduleId() {
        return matchScheduleId;
    }

    public void setMatchScheduleId(UUID matchScheduleId) {
        this.matchScheduleId = matchScheduleId;
    }

    public UUID getGroupConfigurationId() {
        return groupConfigurationId;
    }

    public void setGroupConfigurationId(UUID groupConfigurationId) {
        this.groupConfigurationId = groupConfigurationId;
    }

    public Long getGroupConfigurationVersion() {
        return groupConfigurationVersion;
    }

    public void setGroupConfigurationVersion(Long groupConfigurationVersion) {
        this.groupConfigurationVersion = groupConfigurationVersion;
    }

    public Long getVersion() {
        return version;
    }

    public void setVersion(Long version) {
        this.version = version;
    }

    public Integer getQualifiersPerGroup() {
        return qualifiersPerGroup;
    }

    public void setQualifiersPerGroup(Integer qualifiersPerGroup) {
        this.qualifiersPerGroup = qualifiersPerGroup;
    }

    public Integer getTotalQualifiers() {
        return totalQualifiers;
    }

    public void setTotalQualifiers(Integer totalQualifiers) {
        this.totalQualifiers = totalQualifiers;
    }

    public List<QualificationSlotResponse> getQualificationSlots() {
        return qualificationSlots;
    }

    public void setQualificationSlots(List<QualificationSlotResponse> qualificationSlots) {
        this.qualificationSlots = qualificationSlots;
    }

}
