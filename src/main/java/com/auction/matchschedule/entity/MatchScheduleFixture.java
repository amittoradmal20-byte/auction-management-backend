package com.auction.matchschedule.entity;

import java.time.LocalDate;
import java.time.LocalTime;

import com.auction.entity.BaseEntity;
import com.auction.matchschedule.enums.MatchFixtureStatus;
import com.auction.matchschedule.enums.ParticipantSourceType;
import com.auction.tournamentgroup.entity.TournamentGroup;
import com.auction.tournamentteam.entity.TournamentTeam;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(
    name = "match_schedule_fixtures",
    uniqueConstraints = {
        @UniqueConstraint(
            name = "uk_match_fixture_number",
            columnNames = {
                "match_schedule_id",
                "match_number"
            }
        )
    }
)
public class MatchScheduleFixture extends BaseEntity {

    // ==========================================
    // MATCH SCHEDULE
    // ==========================================

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
        name = "match_schedule_id",
        nullable = false
    )
    private MatchSchedule matchSchedule;

    // ==========================================
    // MATCH DETAILS
    // ==========================================

    @Column(name = "match_number", nullable = false)
    private Integer matchNumber;

    @Column(name = "round_number", nullable = false)
    private Integer roundNumber;

    @Column(name = "match_stage", nullable = false, length = 30)
    private String matchStage;

    // ==========================================
    // PARTICIPATING TEAMS
    // ==========================================

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "home_tournament_team_id")
    private TournamentTeam homeTournamentTeam;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "away_tournament_team_id")
    private TournamentTeam awayTournamentTeam;

    // Used for playoff placeholders such as:
    // RANK_1, RANK_2, WINNER_MATCH_16, LOSER_MATCH_17

    @Column(name = "home_team_source", length = 100)
    private String homeTeamSource;

    @Column(name = "away_team_source", length = 100)
    private String awayTeamSource;

    // ==========================================
    // MATCH DATE AND TIME
    // ==========================================

    @Column(name = "match_date", nullable = false)
    private LocalDate matchDate;

    @Column(name = "start_time", nullable = false)
    private LocalTime startTime;

    @Column(name = "end_time", nullable = false)
    private LocalTime endTime;

    // ==========================================
    // GROUND DETAILS
    // ==========================================

    @Column(name = "ground_number", nullable = false)
    private Integer groundNumber = 1;

    // ==========================================
    // FIXTURE STATUS
    // ==========================================

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private MatchFixtureStatus status = MatchFixtureStatus.SCHEDULED;

    // ==========================================
    // 7. TOURNAMENT GROUP REFERENCE
    // ==========================================

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "tournament_group_id")
    private TournamentGroup tournamentGroup;

    // ==========================================
    // 8. HOME PARTICIPANT SOURCE
    // ==========================================

    @Enumerated(EnumType.STRING)
    @Column(name = "home_source_type", length = 30)
    private ParticipantSourceType homeSourceType;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "home_source_group_id")
    private TournamentGroup homeSourceGroup;

    @Column(name = "home_source_rank")
    private Integer homeSourceRank;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "home_source_match_id")
    private MatchScheduleFixture homeSourceMatch;

    // ==========================================
    // 9. AWAY PARTICIPANT SOURCE
    // ==========================================

    @Enumerated(EnumType.STRING)
    @Column(name = "away_source_type", length = 30)
    private ParticipantSourceType awaySourceType;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "away_source_group_id")
    private TournamentGroup awaySourceGroup;

    @Column(name = "away_source_rank")
    private Integer awaySourceRank;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "away_source_match_id")
    private MatchScheduleFixture awaySourceMatch;

        public MatchSchedule getMatchSchedule() {
                return matchSchedule;
        }

        public void setMatchSchedule(MatchSchedule matchSchedule) {
                this.matchSchedule = matchSchedule;
        }

        public Integer getMatchNumber() {
                return matchNumber;
        }

        public void setMatchNumber(Integer matchNumber) {
                this.matchNumber = matchNumber;
        }

        public Integer getRoundNumber() {
                return roundNumber;
        }

        public void setRoundNumber(Integer roundNumber) {
                this.roundNumber = roundNumber;
        }

        public String getMatchStage() {
                return matchStage;
        }

        public void setMatchStage(String matchStage) {
                this.matchStage = matchStage;
        }

        public TournamentTeam getHomeTournamentTeam() {
                return homeTournamentTeam;
        }

        public void setHomeTournamentTeam(TournamentTeam homeTournamentTeam) {
                this.homeTournamentTeam = homeTournamentTeam;
        }

        public TournamentTeam getAwayTournamentTeam() {
                return awayTournamentTeam;
        }

        public void setAwayTournamentTeam(TournamentTeam awayTournamentTeam) {
                this.awayTournamentTeam = awayTournamentTeam;
        }

        public String getHomeTeamSource() {
                return homeTeamSource;
        }

        public void setHomeTeamSource(String homeTeamSource) {
                this.homeTeamSource = homeTeamSource;
        }

        public String getAwayTeamSource() {
                return awayTeamSource;
        }

        public void setAwayTeamSource(String awayTeamSource) {
                this.awayTeamSource = awayTeamSource;
        }

        public LocalDate getMatchDate() {
                return matchDate;
        }

        public void setMatchDate(LocalDate matchDate) {
                this.matchDate = matchDate;
        }

        public LocalTime getStartTime() {
                return startTime;
        }

        public void setStartTime(LocalTime startTime) {
                this.startTime = startTime;
        }

        public LocalTime getEndTime() {
                return endTime;
        }

        public void setEndTime(LocalTime endTime) {
                this.endTime = endTime;
        }

        public Integer getGroundNumber() {
                return groundNumber;
        }

        public void setGroundNumber(Integer groundNumber) {
                this.groundNumber = groundNumber;
        }

        public MatchFixtureStatus getStatus() {
                return status;
        }

        public void setStatus(MatchFixtureStatus status) {
                this.status = status;
        }


    // ==========================================
    // 10. GROUP AND PARTICIPANT SOURCE ACCESSORS
    // ==========================================

    public TournamentGroup getTournamentGroup() {
        return tournamentGroup;
    }

    public void setTournamentGroup(TournamentGroup tournamentGroup) {
        this.tournamentGroup = tournamentGroup;
    }

    public ParticipantSourceType getHomeSourceType() {
        return homeSourceType;
    }

    public void setHomeSourceType(ParticipantSourceType homeSourceType) {
        this.homeSourceType = homeSourceType;
    }

    public TournamentGroup getHomeSourceGroup() {
        return homeSourceGroup;
    }

    public void setHomeSourceGroup(TournamentGroup homeSourceGroup) {
        this.homeSourceGroup = homeSourceGroup;
    }

    public Integer getHomeSourceRank() {
        return homeSourceRank;
    }

    public void setHomeSourceRank(Integer homeSourceRank) {
        this.homeSourceRank = homeSourceRank;
    }

    public MatchScheduleFixture getHomeSourceMatch() {
        return homeSourceMatch;
    }

    public void setHomeSourceMatch(MatchScheduleFixture homeSourceMatch) {
        this.homeSourceMatch = homeSourceMatch;
    }

    public ParticipantSourceType getAwaySourceType() {
        return awaySourceType;
    }

    public void setAwaySourceType(ParticipantSourceType awaySourceType) {
        this.awaySourceType = awaySourceType;
    }

    public TournamentGroup getAwaySourceGroup() {
        return awaySourceGroup;
    }

    public void setAwaySourceGroup(TournamentGroup awaySourceGroup) {
        this.awaySourceGroup = awaySourceGroup;
    }

    public Integer getAwaySourceRank() {
        return awaySourceRank;
    }

    public void setAwaySourceRank(Integer awaySourceRank) {
        this.awaySourceRank = awaySourceRank;
    }

    public MatchScheduleFixture getAwaySourceMatch() {
        return awaySourceMatch;
    }

    public void setAwaySourceMatch(MatchScheduleFixture awaySourceMatch) {
        this.awaySourceMatch = awaySourceMatch;
    }

}
