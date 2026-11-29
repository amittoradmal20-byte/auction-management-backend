package com.auction.matchschedule.engine;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import com.auction.matchschedule.engine.CalendarFixtureAllocator.AllocatedFixture;
import com.auction.matchschedule.engine.MatchTimeSlotGenerator.MatchTimeSlot;
import com.auction.matchschedule.engine.PlayoffFixtureAllocator.AllocatedPlayoffFixture;
import com.auction.tournamentteam.entity.TournamentTeam;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ScheduleSimulationResult {

    // ==========================================
    // TOURNAMENT CONFIGURATION
    // ==========================================

    private UUID tournamentId;

    private long randomSeed;

    // ==========================================
    // RANDOMIZED TEAM DRAWS
    // ==========================================

    private List<TournamentTeam> randomizedTeams =
            List.of();

    // ==========================================
    // AVAILABLE PLAYING DATES
    // ==========================================

    private List<LocalDate> playingDates =
            List.of();

    // ==========================================
    // AVAILABLE MATCH TIME SLOTS
    // ==========================================

    private List<MatchTimeSlot> availableSlots =
            List.of();

    // ==========================================
    // ALLOCATED LEAGUE FIXTURES
    // ==========================================

    private List<AllocatedFixture> allocatedFixtures =
            List.of();

    // ==========================================
    // ALLOCATED PLAYOFF FIXTURES
    // ==========================================

    private List<AllocatedPlayoffFixture>
            allocatedPlayoffFixtures = List.of();

    // ==========================================
    // DEFENSIVE COPY OF RESULT COLLECTIONS
    // ==========================================

    public void setRandomizedTeams(
            List<TournamentTeam> randomizedTeams) {

        this.randomizedTeams =
                copyList(randomizedTeams, "Randomized teams");
    }

    public void setPlayingDates(
            List<LocalDate> playingDates) {

        this.playingDates =
                copyList(playingDates, "Playing dates");
    }

    public void setAvailableSlots(
            List<MatchTimeSlot> availableSlots) {

        this.availableSlots =
                copyList(availableSlots, "Available slots");
    }

    public void setAllocatedFixtures(
            List<AllocatedFixture> allocatedFixtures) {

        this.allocatedFixtures =
                copyList(allocatedFixtures, "League fixtures");
    }

    public void setAllocatedPlayoffFixtures(
            List<AllocatedPlayoffFixture>
                    allocatedPlayoffFixtures) {

        this.allocatedPlayoffFixtures =
                copyList(
                        allocatedPlayoffFixtures,
                        "Playoff fixtures");
    }

    // ==========================================
    // DERIVED RESULT COUNTS
    // ==========================================

    public int getTotalTeams() {

        return randomizedTeams.size();
    }

    public int getTotalPlayingDays() {

        return playingDates.size();
    }

    public long getTotalAvailableSlots() {

        return availableSlots.size();
    }

    public int getTotalLeagueMatches() {

        return allocatedFixtures.size();
    }

    public int getTotalPlayoffMatches() {

        return allocatedPlayoffFixtures.size();
    }

    public int getTotalMatches() {

        return Math.addExact(
                getTotalLeagueMatches(),
                getTotalPlayoffMatches());
    }

    // ==========================================
    // COMMON DEFENSIVE COPY METHOD
    // ==========================================

    private <T> List<T> copyList(
            List<T> source,
            String fieldName) {

        if (source == null) {

            throw new IllegalArgumentException(
                    fieldName + " cannot be null.");
        }

        if (source.stream().anyMatch(item -> item == null)) {

            throw new IllegalArgumentException(
                    fieldName + " cannot contain null values.");
        }

        return List.copyOf(source);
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

	public List<TournamentTeam> getRandomizedTeams() {
		return randomizedTeams;
	}

	public List<LocalDate> getPlayingDates() {
		return playingDates;
	}

	public List<MatchTimeSlot> getAvailableSlots() {
		return availableSlots;
	}

	public List<AllocatedFixture> getAllocatedFixtures() {
		return allocatedFixtures;
	}

	public List<AllocatedPlayoffFixture> getAllocatedPlayoffFixtures() {
		return allocatedPlayoffFixtures;
	}
    
    

}