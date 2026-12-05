package com.auction.matchschedule.dto.request;

import java.util.UUID;
import com.auction.matchschedule.enums.KnockoutParticipantSide;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Max;

public class KnockoutMappingSlotRequest {

    // ==========================================
    // 1. FIELDS
    // ==========================================
    @NotNull
    private UUID groupId;

    @NotNull @Min(1)
    private Integer qualificationRank;

    @NotNull @Min(1) @Max(16)
    private Integer bracketMatchNumber;

    @NotNull
    private KnockoutParticipantSide participantSide;

    // ==========================================
    // 2. GETTERS AND SETTERS
    // ==========================================

    public UUID getGroupId() {
        return groupId;
    }

    public void setGroupId(UUID groupId) {
        this.groupId = groupId;
    }

    public Integer getQualificationRank() {
        return qualificationRank;
    }

    public void setQualificationRank(Integer qualificationRank) {
        this.qualificationRank = qualificationRank;
    }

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

}
