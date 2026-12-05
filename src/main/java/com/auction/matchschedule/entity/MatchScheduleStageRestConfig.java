package com.auction.matchschedule.entity;

import com.auction.entity.BaseEntity;
import com.auction.matchschedule.enums.KnockoutRestStage;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "match_schedule_stage_rest_configs",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_stage_rest_config_schedule_stage",
                columnNames = {"match_schedule_id", "match_stage"}))
public class MatchScheduleStageRestConfig extends BaseEntity {

    // ==========================================
    // 1. PARENT MATCH SCHEDULE
    // ==========================================

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "match_schedule_id", nullable = false)
    private MatchSchedule matchSchedule;

    // ==========================================
    // 2. STAGE-SPECIFIC REST CONFIGURATION
    // ==========================================

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "match_stage", nullable = false, length = 50)
    private KnockoutRestStage matchStage;

    @NotNull
    @Min(value = 0, message = "Minimum rest minutes cannot be negative")
    @Column(name = "minimum_rest_minutes", nullable = false)
    private Integer minimumRestMinutes;

    // ==========================================
    // 3. GETTERS AND SETTERS
    // ==========================================

    public MatchSchedule getMatchSchedule() {
        return matchSchedule;
    }

    public void setMatchSchedule(MatchSchedule matchSchedule) {
        this.matchSchedule = matchSchedule;
    }

    public KnockoutRestStage getMatchStage() {
        return matchStage;
    }

    public void setMatchStage(KnockoutRestStage matchStage) {
        this.matchStage = matchStage;
    }

    public Integer getMinimumRestMinutes() {
        return minimumRestMinutes;
    }

    public void setMinimumRestMinutes(Integer minimumRestMinutes) {
        this.minimumRestMinutes = minimumRestMinutes;
    }
}
