package com.auction.matchschedule.dto.response;

import com.auction.matchschedule.enums.MatchStage;

public class DynamicKnockoutMatchResponse {

    // ==========================================
    // 1. FIELDS
    // ==========================================
    private Integer bracketMatchNumber;

    private Integer roundNumber;

    private MatchStage matchStage;

    private KnockoutParticipantSourceResponse homeSource;

    private KnockoutParticipantSourceResponse awaySource;

    // ==========================================
    // 2. GETTERS AND SETTERS
    // ==========================================

    public Integer getBracketMatchNumber() {
        return bracketMatchNumber;
    }

    public void setBracketMatchNumber(Integer bracketMatchNumber) {
        this.bracketMatchNumber = bracketMatchNumber;
    }

    public Integer getRoundNumber() {
        return roundNumber;
    }

    public void setRoundNumber(Integer roundNumber) {
        this.roundNumber = roundNumber;
    }

    public MatchStage getMatchStage() {
        return matchStage;
    }

    public void setMatchStage(MatchStage matchStage) {
        this.matchStage = matchStage;
    }

    public KnockoutParticipantSourceResponse getHomeSource() {
        return homeSource;
    }

    public void setHomeSource(KnockoutParticipantSourceResponse homeSource) {
        this.homeSource = homeSource;
    }

    public KnockoutParticipantSourceResponse getAwaySource() {
        return awaySource;
    }

    public void setAwaySource(KnockoutParticipantSourceResponse awaySource) {
        this.awaySource = awaySource;
    }

}
