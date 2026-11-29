package com.auction.matchschedule.engine;

import java.time.LocalDate;
import java.util.List;

import org.springframework.stereotype.Component;

import com.auction.matchschedule.engine.CalendarFixtureAllocator.AllocatedFixture;
import com.auction.matchschedule.engine.LeagueMatchCountCalculator.LeagueMatchCountResult;
import com.auction.matchschedule.engine.MatchTimeSlotGenerator.MatchTimeSlot;
import com.auction.matchschedule.engine.PlayoffFixtureAllocator.AllocatedPlayoffFixture;
import com.auction.matchschedule.engine.PlayoffFixtureGenerator.PlayoffMatch;
import com.auction.matchschedule.engine.RoundRobinGenerator.RoundRobinMatch;
import com.auction.matchschedule.enums.PlayoffFormat;
import com.auction.tournamentteam.entity.TournamentTeam;

@Component
public class ScheduleSimulationEngine {

    // ==========================================
    // ENGINE DEPENDENCIES
    // ==========================================

    private final LeagueMatchCountCalculator
            leagueMatchCountCalculator;

    private final RoundRobinGenerator
            roundRobinGenerator;

    private final PartialRoundRobinGenerator
            partialRoundRobinGenerator;

    private final LeaguePairingValidator
            leaguePairingValidator;

    private final FairMatchOrderingEngine
            fairMatchOrderingEngine;

    private final AllowedPlayingDateGenerator
            allowedPlayingDateGenerator;

    private final MatchTimeSlotGenerator
            matchTimeSlotGenerator;

    private final CalendarFixtureAllocator
            calendarFixtureAllocator;

    private final AllocatedFixtureValidator
            allocatedFixtureValidator;

    private final PlayoffFixtureGenerator
            playoffFixtureGenerator;

    private final PlayoffFixtureAllocator
            playoffFixtureAllocator;

    private final PlayoffFixtureValidator
            playoffFixtureValidator;

    // ==========================================
    // CONSTRUCTOR INJECTION
    // ==========================================

    public ScheduleSimulationEngine(
            LeagueMatchCountCalculator leagueMatchCountCalculator,
            RoundRobinGenerator roundRobinGenerator,
            PartialRoundRobinGenerator partialRoundRobinGenerator,
            LeaguePairingValidator leaguePairingValidator,
            FairMatchOrderingEngine fairMatchOrderingEngine,
            AllowedPlayingDateGenerator allowedPlayingDateGenerator,
            MatchTimeSlotGenerator matchTimeSlotGenerator,
            CalendarFixtureAllocator calendarFixtureAllocator,
            AllocatedFixtureValidator allocatedFixtureValidator,
            PlayoffFixtureGenerator playoffFixtureGenerator,
            PlayoffFixtureAllocator playoffFixtureAllocator,
            PlayoffFixtureValidator playoffFixtureValidator) {

        this.leagueMatchCountCalculator =
                leagueMatchCountCalculator;

        this.roundRobinGenerator =
                roundRobinGenerator;

        this.partialRoundRobinGenerator =
                partialRoundRobinGenerator;

        this.leaguePairingValidator =
                leaguePairingValidator;

        this.fairMatchOrderingEngine =
                fairMatchOrderingEngine;

        this.allowedPlayingDateGenerator =
                allowedPlayingDateGenerator;

        this.matchTimeSlotGenerator =
                matchTimeSlotGenerator;

        this.calendarFixtureAllocator =
                calendarFixtureAllocator;

        this.allocatedFixtureValidator =
                allocatedFixtureValidator;

        this.playoffFixtureGenerator =
                playoffFixtureGenerator;

        this.playoffFixtureAllocator =
                playoffFixtureAllocator;

        this.playoffFixtureValidator =
                playoffFixtureValidator;
    }

    // ==========================================
    // SIMULATE COMPLETE MATCH SCHEDULE
    // ==========================================

    public ScheduleSimulationResult simulate(
            ScheduleSimulationRequest request) {

        // ==========================================
        // STEP 1: VALIDATE SIMULATION REQUEST
        // ==========================================

        validateRequest(request);

        List<TournamentTeam> randomizedTeams =
                request.getRandomizedTeams();

        long randomSeed =
                request.getRandomSeed();

        PlayoffFormat playoffFormat =
                request.getPlayoffFormat();

        SchedulingCalendarConfig config =
                request.getCalendarConfig();

        // ==========================================
        // STEP 2: VALIDATE LEAGUE CONFIGURATION
        // ==========================================

        LeagueMatchCountResult leagueCountResult =
                leagueMatchCountCalculator.calculate(
                        randomizedTeams.size(),
                        request.getLeagueFormat(),
                        request.getOpponentsToSkip());

        String leagueFormat =
                leagueCountResult.leagueFormat();

        Integer opponentsToSkip =
                leagueCountResult.opponentsToSkip();

        // ==========================================
        // STEP 3: VALIDATE PLAYOFF TEAM COUNT
        // ==========================================

        playoffFormat.validateTeamCount(
                randomizedTeams.size());

        // ==========================================
        // STEP 4: GENERATE LEAGUE PAIRINGS
        // ==========================================

        List<RoundRobinMatch> roundRobinMatches =
                switch (leagueFormat) {

                    case "SINGLE_ROUND_ROBIN" ->
                            roundRobinGenerator.generate(
                                    randomizedTeams,
                                    false);

                    case "DOUBLE_ROUND_ROBIN" ->
                            roundRobinGenerator.generate(
                                    randomizedTeams,
                                    true);

                    case "PARTIAL_ROUND_ROBIN" ->
                            partialRoundRobinGenerator.generate(
                                    randomizedTeams,
                                    opponentsToSkip,
                                    randomSeed);

                    default ->
                            throw new IllegalArgumentException(
                                    "Unsupported league format: "
                                    + leagueFormat);
                };

        // ==========================================
        // STEP 5: VALIDATE LEAGUE PAIRINGS
        // ==========================================

        leaguePairingValidator.validate(
                randomizedTeams,
                roundRobinMatches,
                leagueFormat,
                opponentsToSkip);

        // ==========================================
        // STEP 6: APPLY FAIR MATCH ORDERING
        // ==========================================

        List<RoundRobinMatch> orderedMatches =
                fairMatchOrderingEngine.arrange(
                        roundRobinMatches,
                        randomSeed);

        // ==========================================
        // STEP 7: GENERATE PLAYING DATES
        // ==========================================

        List<LocalDate> playingDates =
                allowedPlayingDateGenerator.generate(
                        config);

        // ==========================================
        // STEP 8: GENERATE AVAILABLE TIME SLOTS
        // ==========================================

        List<MatchTimeSlot> availableSlots =
                matchTimeSlotGenerator.generate(
                        playingDates,
                        config);

        // ==========================================
        // STEP 9: ALLOCATE LEAGUE FIXTURES
        // ==========================================

        List<AllocatedFixture> allocatedFixtures =
                calendarFixtureAllocator.allocate(
                        orderedMatches,
                        availableSlots,
                        config);

        // ==========================================
        // STEP 10: VALIDATE LEAGUE FIXTURES
        // ==========================================

        allocatedFixtureValidator.validate(
                allocatedFixtures,
                config);

        // ==========================================
        // STEP 11: RESOLVE LAST LEAGUE MATCH
        // AND ROUND NUMBERS
        // ==========================================

        int lastLeagueMatchNumber =
                allocatedFixtures.stream()
                        .mapToInt(
                                AllocatedFixture::matchNumber)
                        .max()
                        .orElse(0);

        int lastLeagueRoundNumber =
                allocatedFixtures.stream()
                        .mapToInt(
                                AllocatedFixture::roundNumber)
                        .max()
                        .orElse(0);

        // ==========================================
        // STEP 12: GENERATE PLAYOFF FIXTURES
        // ==========================================

        List<PlayoffMatch> playoffMatches =
                playoffFixtureGenerator.generate(
                        playoffFormat,
                        lastLeagueMatchNumber,
                        lastLeagueRoundNumber);

        // ==========================================
        // STEP 13: ALLOCATE PLAYOFF FIXTURES
        // ==========================================

        List<AllocatedPlayoffFixture>
                allocatedPlayoffFixtures =
                        playoffFixtureAllocator.allocate(
                                playoffMatches,
                                allocatedFixtures,
                                availableSlots,
                                config);

        // ==========================================
        // STEP 14: VALIDATE PLAYOFF FIXTURES
        // ==========================================

        playoffFixtureValidator.validate(
                playoffFormat,
                allocatedFixtures,
                allocatedPlayoffFixtures,
                config);

        // ==========================================
        // STEP 15: BUILD SIMULATION RESULT
        // ==========================================

        ScheduleSimulationResult result =
                new ScheduleSimulationResult();

        result.setTournamentId(
                request.getTournamentId());

        result.setRandomSeed(randomSeed);

        result.setRandomizedTeams(randomizedTeams);

        result.setPlayingDates(playingDates);

        result.setAvailableSlots(availableSlots);

        result.setAllocatedFixtures(
                allocatedFixtures);

        result.setAllocatedPlayoffFixtures(
                allocatedPlayoffFixtures);

        return result;
    }

    // ==========================================
    // VALIDATE SIMULATION REQUEST
    // ==========================================

    private void validateRequest(
            ScheduleSimulationRequest request) {

        if (request == null) {

            throw new IllegalArgumentException(
                    "Schedule simulation request is required.");
        }

        if (request.getTournamentId() == null) {

            throw new IllegalArgumentException(
                    "Tournament ID is required.");
        }

        List<TournamentTeam> randomizedTeams =
                request.getRandomizedTeams();

        if (randomizedTeams == null
                || randomizedTeams.size() < 2) {

            throw new IllegalArgumentException(
                    "At least two tournament teams are required.");
        }

        if (randomizedTeams.stream()
                .anyMatch(team -> team == null)) {

            throw new IllegalArgumentException(
                    "Tournament team list cannot contain null values.");
        }

        if (randomizedTeams.stream()
                .anyMatch(team -> team.getId() == null)) {

            throw new IllegalArgumentException(
                    "Every tournament team must have a valid ID.");
        }

        long uniqueTeamCount =
                randomizedTeams.stream()
                        .map(TournamentTeam::getId)
                        .distinct()
                        .count();

        if (uniqueTeamCount != randomizedTeams.size()) {

            throw new IllegalArgumentException(
                    "Duplicate tournament teams are not allowed.");
        }

        if (request.getPlayoffFormat() == null) {

            throw new IllegalArgumentException(
                    "Playoff format is required.");
        }

        if (request.getCalendarConfig() == null) {

            throw new IllegalArgumentException(
                    "Scheduling calendar configuration is required.");
        }

        Integer minimumGap =
                request.getCalendarConfig()
                        .getMinimumMatchesBetweenAppearances();

        if (minimumGap == null || minimumGap < 1) {

            throw new IllegalArgumentException(
                    "Minimum matches between appearances "
                    + "must be at least 1 for the current "
                    + "fairness ordering engine.");
        }
    }

}