package com.auction.matchschedule.engine;

import java.util.List;
import java.util.UUID;

import com.auction.matchschedule.enums.PlayoffFormat;
import com.auction.tournamentteam.entity.TournamentTeam;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ScheduleSimulationRequest {

    // ==========================================
    // TOURNAMENT CONFIGURATION
    // ==========================================

    private UUID tournamentId;

    // ==========================================
    // RANDOM DRAW CONFIGURATION
    // ==========================================

    private long randomSeed;

    private List<TournamentTeam> randomizedTeams =
            List.of();

    // ==========================================
    // LEAGUE CONFIGURATION
    // ==========================================

    private String leagueFormat;

    private Integer opponentsToSkip;

    // ==========================================
    // PLAYOFF CONFIGURATION
    // ==========================================

    private PlayoffFormat playoffFormat;

    // ==========================================
    // CALENDAR CONFIGURATION
    // ==========================================

    private SchedulingCalendarConfig calendarConfig;

    // ==========================================
    // DEFENSIVE COPY OF RANDOMIZED TEAMS
    // ==========================================

    public void setRandomizedTeams(
            List<TournamentTeam> randomizedTeams) {

        if (randomizedTeams == null) {

            throw new IllegalArgumentException(
                    "Randomized tournament teams are required.");
        }

        if (randomizedTeams.stream()
                .anyMatch(team -> team == null)) {

            throw new IllegalArgumentException(
                    "Randomized tournament teams "
                    + "cannot contain null values.");
        }

        this.randomizedTeams =
                List.copyOf(randomizedTeams);
    }

	public UUID getTournamentId() {
		return tournamentId;
	}

	public void setTournamentId(UUID tournamentId) {
		this.tournamentId = tournamentId;
	}

	public long getRandomSeed() {
		return randomSeed;
	}

	public void setRandomSeed(long randomSeed) {
		this.randomSeed = randomSeed;
	}

	public String getLeagueFormat() {
		return leagueFormat;
	}

	public void setLeagueFormat(String leagueFormat) {
		this.leagueFormat = leagueFormat;
	}

	public Integer getOpponentsToSkip() {
		return opponentsToSkip;
	}

	public void setOpponentsToSkip(Integer opponentsToSkip) {
		this.opponentsToSkip = opponentsToSkip;
	}

	public PlayoffFormat getPlayoffFormat() {
		return playoffFormat;
	}

	public void setPlayoffFormat(PlayoffFormat playoffFormat) {
		this.playoffFormat = playoffFormat;
	}

	public SchedulingCalendarConfig getCalendarConfig() {
		return calendarConfig;
	}

	public void setCalendarConfig(SchedulingCalendarConfig calendarConfig) {
		this.calendarConfig = calendarConfig;
	}

	public List<TournamentTeam> getRandomizedTeams() {
		return randomizedTeams;
	}

}