package com.auction.matchschedule.entity;

import com.auction.entity.BaseEntity;
import com.auction.matchschedule.enums.FixturePreferenceType;
import com.auction.tournamentteam.entity.TournamentTeam;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "match_schedule_fixture_preferences")
public class MatchScheduleFixturePreference extends BaseEntity {

    // =====================================================
    // 1. MATCH SCHEDULE REFERENCE
    // =====================================================

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "match_schedule_id",
            nullable = false
    )
    private MatchSchedule matchSchedule;

    // =====================================================
    // 2. FIRST TOURNAMENT TEAM
    // =====================================================

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "team1_id",
            nullable = false
    )
    private TournamentTeam team1;

    // =====================================================
    // 3. SECOND TOURNAMENT TEAM
    // =====================================================

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "team2_id",
            nullable = false
    )
    private TournamentTeam team2;

    // =====================================================
    // 4. FIXTURE PREFERENCE TYPE
    // =====================================================

    @Enumerated(EnumType.STRING)
    @Column(
            name = "preference_type",
            nullable = false,
            length = 30
    )
    private FixturePreferenceType preferenceType;

    // =====================================================
    // 5. MINIMUM MATCH POSITION
    // =====================================================

    @Column(
            name = "minimum_position",
            nullable = false
    )
    private Integer minimumPosition;

    // =====================================================
    // 6. MAXIMUM MATCH POSITION
    // =====================================================

    @Column(
            name = "maximum_position",
            nullable = false
    )
    private Integer maximumPosition;

    // =====================================================
    // 7. MANDATORY PREFERENCE
    // =====================================================

    @Column(
            name = "mandatory",
            nullable = false
    )
    private Boolean mandatory = Boolean.TRUE;

    // =====================================================
    // 8. HELPER METHODS
    // =====================================================

    public boolean isExactPosition() {

        return FixturePreferenceType.EXACT_MATCH_POSITION
                .equals(preferenceType);
    }

    public boolean isPositionRange() {

        return FixturePreferenceType.MATCH_POSITION_RANGE
                .equals(preferenceType);
    }

    public boolean isMandatoryPreference() {

        return Boolean.TRUE.equals(mandatory);
    }

    public boolean allowsPosition(int matchPosition) {

        return minimumPosition != null
                && maximumPosition != null
                && matchPosition >= minimumPosition
                && matchPosition <= maximumPosition;
    }

	public MatchSchedule getMatchSchedule() {
		return matchSchedule;
	}

	public void setMatchSchedule(MatchSchedule matchSchedule) {
		this.matchSchedule = matchSchedule;
	}

	public TournamentTeam getTeam1() {
		return team1;
	}

	public void setTeam1(TournamentTeam team1) {
		this.team1 = team1;
	}

	public TournamentTeam getTeam2() {
		return team2;
	}

	public void setTeam2(TournamentTeam team2) {
		this.team2 = team2;
	}

	public FixturePreferenceType getPreferenceType() {
		return preferenceType;
	}

	public void setPreferenceType(FixturePreferenceType preferenceType) {
		this.preferenceType = preferenceType;
	}

	public Integer getMinimumPosition() {
		return minimumPosition;
	}

	public void setMinimumPosition(Integer minimumPosition) {
		this.minimumPosition = minimumPosition;
	}

	public Integer getMaximumPosition() {
		return maximumPosition;
	}

	public void setMaximumPosition(Integer maximumPosition) {
		this.maximumPosition = maximumPosition;
	}

	public Boolean getMandatory() {
		return mandatory;
	}

	public void setMandatory(Boolean mandatory) {
		this.mandatory = mandatory;
	}

}