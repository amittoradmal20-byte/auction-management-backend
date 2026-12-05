package com.auction.matchschedule.entity;

import com.auction.entity.BaseEntity;
import com.auction.matchschedule.enums.KnockoutParticipantSide;
import com.auction.tournamentgroup.entity.TournamentGroup;
import com.auction.tournamentgroup.entity.TournamentGroupConfiguration;

import jakarta.persistence.*;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

@Entity
@Table(name = "match_schedule_knockout_mappings",
        uniqueConstraints = {
            @UniqueConstraint(name = "uk_knockout_mapping_qualifier",
                    columnNames = {"knockout_config_id", "group_id", "qualification_rank"}),
            @UniqueConstraint(name = "uk_knockout_mapping_slot",
                    columnNames = {"knockout_config_id", "bracket_match_number", "participant_side"})
        })
public class MatchScheduleKnockoutMapping extends BaseEntity {

    // ==========================================
    // 1. PARENT KNOCKOUT CONFIGURATION AND SCHEDULE
    // ==========================================

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "knockout_config_id", nullable = false)
    private MatchScheduleKnockoutConfig knockoutConfig;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "match_schedule_id", nullable = false)
    private MatchSchedule matchSchedule;

    // ==========================================
    // 2. GROUP OWNERSHIP
    // ==========================================

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "group_configuration_id", nullable = false)
    private TournamentGroupConfiguration groupConfiguration;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "group_id", nullable = false)
    private TournamentGroup group;

    // ==========================================
    // 3. FIRST-ROUND QUALIFICATION SLOT
    // ==========================================

    @NotNull
    @Min(1)
    @Column(name = "qualification_rank", nullable = false)
    private Integer qualificationRank;

    @NotNull
    @Min(1)
    @Column(name = "bracket_match_number", nullable = false)
    private Integer bracketMatchNumber;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "participant_side", nullable = false, length = 10)
    private KnockoutParticipantSide participantSide;

    // ==========================================
    // 4. GETTERS AND SETTERS
    // ==========================================

    public MatchScheduleKnockoutConfig getKnockoutConfig() {
        return knockoutConfig;
    }

    public void setKnockoutConfig(MatchScheduleKnockoutConfig knockoutConfig) {
        this.knockoutConfig = knockoutConfig;
    }

    public MatchSchedule getMatchSchedule() {
        return matchSchedule;
    }

    public void setMatchSchedule(MatchSchedule matchSchedule) {
        this.matchSchedule = matchSchedule;
    }

    public TournamentGroupConfiguration getGroupConfiguration() {
        return groupConfiguration;
    }

    public void setGroupConfiguration(TournamentGroupConfiguration groupConfiguration) {
        this.groupConfiguration = groupConfiguration;
    }

    public TournamentGroup getGroup() {
        return group;
    }

    public void setGroup(TournamentGroup group) {
        this.group = group;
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
