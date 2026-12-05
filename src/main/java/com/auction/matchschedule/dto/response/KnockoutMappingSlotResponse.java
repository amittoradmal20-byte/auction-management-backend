package com.auction.matchschedule.dto.response;

import com.auction.matchschedule.enums.KnockoutParticipantSide;

public class KnockoutMappingSlotResponse {

    // ==========================================
    // 1. FIELDS
    // ==========================================
    private Integer bracketMatchNumber;

    private KnockoutParticipantSide participantSide;

    private QualificationSlotResponse qualificationSlot;

    // ==========================================
    // 2. GETTERS AND SETTERS
    // ==========================================

    public Integer getBracketMatchNumber() {
        return bracketMatchNumber;
    }

    public void setBracketMatchNumber(Integer bracketMatchNumber) {
        this.bracketMatchNumber = bracketMatchNumber;
    }

    public KnockoutParticipantSide getParticipantSide() {
        return participantSide;
    }

    public void setParticipantSide(KnockoutParticipantSide participantSide) {
        this.participantSide = participantSide;
    }

    public QualificationSlotResponse getQualificationSlot() {
        return qualificationSlot;
    }

    public void setQualificationSlot(QualificationSlotResponse qualificationSlot) {
        this.qualificationSlot = qualificationSlot;
    }

}
