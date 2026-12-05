package com.auction.matchschedule.entity;

import java.time.LocalDateTime;

import com.auction.entity.BaseEntity;
import com.auction.entity.UserAccount;
import com.auction.matchschedule.enums.KnockoutMappingMethod;
import com.auction.matchschedule.enums.KnockoutMappingTiming;
import com.auction.matchschedule.enums.KnockoutMappingStatus;

import jakarta.persistence.*;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

@Entity
@Table(name = "match_schedule_knockout_configs",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_knockout_config_schedule",
                columnNames = "match_schedule_id"))
public class MatchScheduleKnockoutConfig extends BaseEntity {

    // ==========================================
    // 1. PARENT MATCH SCHEDULE
    // ==========================================

    @NotNull
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "match_schedule_id", nullable = false)
    private MatchSchedule matchSchedule;


    // ==========================================
    // 2. MAPPING CONFIGURATION
    // ==========================================

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "mapping_method", nullable = false, length = 30)
    private KnockoutMappingMethod mappingMethod = KnockoutMappingMethod.MANUAL;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "mapping_timing", nullable = false, length = 30)
    private KnockoutMappingTiming mappingTiming = KnockoutMappingTiming.AFTER_LEAGUE;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "mapping_status", nullable = false, length = 30)
    private KnockoutMappingStatus mappingStatus = KnockoutMappingStatus.PENDING;

    @NotNull
    @Column(name = "avoid_same_group_in_first_round", nullable = false)
    private Boolean avoidSameGroupInFirstRound = true;

    @Column(name = "random_seed")
    private Long randomSeed;


    // ==========================================
    // 3. VERSION AND CONFIRMATION
    // ==========================================

    @Version
    @Min(0)
    @Column(name = "version", nullable = false)
    private Long version;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "confirmed_by")
    private UserAccount confirmedBy;

    @Column(name = "confirmed_at")
    private LocalDateTime confirmedAt;


    // ==========================================
    // 4. GETTERS AND SETTERS
    // ==========================================

    public MatchSchedule getMatchSchedule() {
        return matchSchedule;
    }

    public void setMatchSchedule(MatchSchedule matchSchedule) {
        this.matchSchedule = matchSchedule;
    }

    public KnockoutMappingMethod getMappingMethod() {
        return mappingMethod;
    }

    public void setMappingMethod(KnockoutMappingMethod mappingMethod) {
        this.mappingMethod = mappingMethod;
    }

    public KnockoutMappingTiming getMappingTiming() {
        return mappingTiming;
    }

    public void setMappingTiming(KnockoutMappingTiming mappingTiming) {
        this.mappingTiming = mappingTiming;
    }

    public KnockoutMappingStatus getMappingStatus() {
        return mappingStatus;
    }

    public void setMappingStatus(KnockoutMappingStatus mappingStatus) {
        this.mappingStatus = mappingStatus;
    }

    public Boolean getAvoidSameGroupInFirstRound() {
        return avoidSameGroupInFirstRound;
    }

    public void setAvoidSameGroupInFirstRound(Boolean avoidSameGroupInFirstRound) {
        this.avoidSameGroupInFirstRound = avoidSameGroupInFirstRound;
    }

    public Long getRandomSeed() {
        return randomSeed;
    }

    public void setRandomSeed(Long randomSeed) {
        this.randomSeed = randomSeed;
    }

    public Long getVersion() {
        return version;
    }

    public UserAccount getConfirmedBy() {
        return confirmedBy;
    }

    public void setConfirmedBy(UserAccount confirmedBy) {
        this.confirmedBy = confirmedBy;
    }

    public LocalDateTime getConfirmedAt() {
        return confirmedAt;
    }

    public void setConfirmedAt(LocalDateTime confirmedAt) {
        this.confirmedAt = confirmedAt;
    }

}
