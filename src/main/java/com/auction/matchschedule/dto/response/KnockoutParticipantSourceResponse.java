package com.auction.matchschedule.dto.response;

import com.auction.matchschedule.enums.ParticipantSourceType;

public class KnockoutParticipantSourceResponse {

    // ==========================================
    // 1. FIELDS
    // ==========================================
    private ParticipantSourceType sourceType;

    private QualificationSlotResponse qualificationSlot;

    private Integer sourceMatchNumber;

    // ==========================================
    // 2. GETTERS AND SETTERS
    // ==========================================

    public ParticipantSourceType getSourceType() {
        return sourceType;
    }

    public void setSourceType(ParticipantSourceType sourceType) {
        this.sourceType = sourceType;
    }

    public QualificationSlotResponse getQualificationSlot() {
        return qualificationSlot;
    }

    public void setQualificationSlot(QualificationSlotResponse qualificationSlot) {
        this.qualificationSlot = qualificationSlot;
    }

    public Integer getSourceMatchNumber() {
        return sourceMatchNumber;
    }

    public void setSourceMatchNumber(Integer sourceMatchNumber) {
        this.sourceMatchNumber = sourceMatchNumber;
    }

}
