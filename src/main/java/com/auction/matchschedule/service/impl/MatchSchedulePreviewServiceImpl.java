package com.auction.matchschedule.service.impl;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.concurrent.TimeUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.transaction.annotation.Transactional;

import com.auction.matchschedule.dto.request.MatchScheduleCreateRequest;
import com.auction.matchschedule.dto.response.preview.MatchSchedulePreviewResponse;
import com.auction.matchschedule.dto.response.preview.ScheduleAnalysisResponse;
import com.auction.matchschedule.dto.response.preview.ScheduleCapacityResponse;
import com.auction.matchschedule.dto.response.preview.SchedulePreviewFixtureResponse;
import com.auction.matchschedule.dto.response.preview.SchedulePreviewTeamDrawResponse;
import com.auction.matchschedule.engine.CalendarFixtureAllocator.AllocatedFixture;
import com.auction.matchschedule.engine.PlayoffFixtureAllocator.AllocatedPlayoffFixture;
import com.auction.matchschedule.engine.RandomTeamDrawGenerator;
import com.auction.matchschedule.engine.ScheduleAnalysisEngine;
import com.auction.matchschedule.engine.ScheduleCapacityCalculator;
import com.auction.matchschedule.engine.ScheduleSimulationEngine;
import com.auction.matchschedule.engine.ScheduleRecommendationEngine;
import com.auction.matchschedule.engine.ScheduleSimulationRequest;
import com.auction.matchschedule.engine.ScheduleSimulationResult;
import com.auction.matchschedule.engine.SchedulingCalendarConfig;
import com.auction.matchschedule.engine.SchedulingCalendarConfigFactory;
import com.auction.matchschedule.enums.MatchStage;
import com.auction.matchschedule.enums.CompetitionFormat;
import com.auction.matchschedule.enums.PlayoffFormat;
import com.auction.matchschedule.service.MatchSchedulePreviewService;
import com.auction.matchschedule.validator.MatchScheduleConfigurationValidator;
import com.auction.team.entity.Team;
import com.auction.tournament.entity.Tournament;
import com.auction.tournament.repository.TournamentRepository;
import com.auction.tournamentteam.entity.TournamentTeam;

@Service
@Transactional(readOnly = true)
public class MatchSchedulePreviewServiceImpl implements MatchSchedulePreviewService {

    // ==========================================
    // REPOSITORIES
    // ==========================================
    private final TournamentRepository tournamentRepository;

    // ==========================================
    // SCHEDULING ENGINES
    // ==========================================
    private final RandomTeamDrawGenerator randomTeamDrawGenerator;
    private final ScheduleCapacityCalculator scheduleCapacityCalculator;
    private final SchedulingCalendarConfigFactory schedulingCalendarConfigFactory;
    private final ScheduleSimulationEngine scheduleSimulationEngine;
    private final ScheduleAnalysisEngine scheduleAnalysisEngine;
    private final ScheduleRecommendationEngine scheduleRecommendationEngine;

    // ==========================================
    // VALIDATORS
    // ==========================================
    private final MatchScheduleConfigurationValidator configurationValidator;

    // ==========================================
    // CONSTRUCTOR
    // ==========================================
    public MatchSchedulePreviewServiceImpl(
            TournamentRepository tournamentRepository,
            RandomTeamDrawGenerator randomTeamDrawGenerator,
            ScheduleCapacityCalculator scheduleCapacityCalculator,
            SchedulingCalendarConfigFactory schedulingCalendarConfigFactory,
            ScheduleSimulationEngine scheduleSimulationEngine,
            ScheduleAnalysisEngine scheduleAnalysisEngine,
            ScheduleRecommendationEngine scheduleRecommendationEngine,
            MatchScheduleConfigurationValidator configurationValidator) {
        this.tournamentRepository = tournamentRepository;
        this.randomTeamDrawGenerator = randomTeamDrawGenerator;
        this.scheduleCapacityCalculator = scheduleCapacityCalculator;
        this.schedulingCalendarConfigFactory = schedulingCalendarConfigFactory;
        this.scheduleSimulationEngine = scheduleSimulationEngine;
        this.scheduleAnalysisEngine = scheduleAnalysisEngine;
        this.scheduleRecommendationEngine = scheduleRecommendationEngine;
        this.configurationValidator = configurationValidator;
    }

    // ==========================================
    // 1. PREVIEW MATCH SCHEDULE
    // ==========================================
    @Override
    public MatchSchedulePreviewResponse previewSchedule(MatchScheduleCreateRequest request) {
        long startedAt = System.nanoTime();
        // STEP 1: VALIDATE PREVIEW CONFIGURATION
        configurationValidator.validateScheduleConfiguration(request);

        // Temporary compatibility guards until the group-aware engine is integrated.
        if (request.getCompetitionFormat() == CompetitionFormat.GROUP_BASED_LEAGUE) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Group-based schedule preview is not available yet.");
        }
        if (Boolean.TRUE.equals(request.getStageSpecificRestEnabled())
                && ((request.getLeagueToKnockoutGapMinutes() != null
                        && request.getLeagueToKnockoutGapMinutes() > 0)
                    || request.getStageRestConfigs().stream()
                            .anyMatch(rule -> rule.getMinimumRestMinutes() > 0))) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Stage-specific rest enforcement is not available yet.");
        }

        String leagueFormat = configurationValidator.validateLeagueConfiguration(
                request.getLeagueFormat(), request.getOpponentsToSkip());
        PlayoffFormat playoffFormat = configurationValidator.validatePlayoffConfiguration(
                request.getPlayoffFormat());
        configurationValidator.validateMinimumMatchGap(request.getMinimumMatchesBetweenAppearances());

        // STEP 2: RETRIEVE TOURNAMENT DETAILS
        Tournament tournament = tournamentRepository.findById(request.getTournamentId())
                .orElseThrow(() -> new IllegalArgumentException(
                        "Tournament not found: " + request.getTournamentId()));

        // STEP 3: RESOLVE RANDOM SEED
        long seed = request.getRandomSeed() != null
                ? request.getRandomSeed() : ThreadLocalRandom.current().nextLong();

        // STEP 4: GENERATE RANDOM TEAM DRAW
        List<TournamentTeam> randomizedTeams = randomTeamDrawGenerator.generateRandomDraw(
                tournament.getId(), seed);
        int totalTeams = randomizedTeams.size();

        // STEP 4A: VALIDATE PARTIAL ROUND ROBIN
        if ("PARTIAL_ROUND_ROBIN".equals(leagueFormat)) {
            configurationValidator.validatePartialRoundRobinTeamCount(
                    totalTeams, request.getOpponentsToSkip());
        }

        // STEP 4B: VALIDATE PLAYOFF TEAM COUNT
        configurationValidator.validatePlayoffTeamCount(playoffFormat, totalTeams);

        // STEP 5: CALCULATE SCHEDULE CAPACITY
        ScheduleCapacityResponse capacity = scheduleCapacityCalculator.calculate(request, totalTeams);

        // STEP 6: VALIDATE CAPACITY SUFFICIENCY
        if (capacity.getTotalAvailableSlots() < capacity.getTotalRequiredMatches()) {
            return buildFailureResponse(request, tournament, randomizedTeams, seed,
                    capacity, false, "INSUFFICIENT_CAPACITY",
                    "Insufficient schedule capacity. Required matches: "
                            + capacity.getTotalRequiredMatches() + ", available slots: "
                            + capacity.getTotalAvailableSlots(), startedAt);
        }

        // STEP 7: BUILD SIMULATION REQUEST
        ScheduleSimulationRequest simulationRequest = buildSimulationRequest(
                request, tournament, randomizedTeams, leagueFormat, playoffFormat, seed);

        // STEP 8: EXECUTE SCHEDULE SIMULATION
        ScheduleSimulationResult simulationResult;
        try {
            simulationResult = scheduleSimulationEngine.simulate(simulationRequest);
        } catch (IllegalStateException ex) {
            if (!isExpectedAllocationFailure(ex)) {
                throw ex;
            }
            return buildFailureResponse(request, tournament, randomizedTeams, seed,
                    capacity, true, "SIMULATION_FAILED", ex.getMessage(), startedAt);
        }

        // STEP 9: PREPARE PREVIEW TEAM DRAWS
        List<SchedulePreviewTeamDrawResponse> teamDraws = buildPreviewTeamDraws(
                simulationResult.getRandomizedTeams());

        // STEP 10: PREPARE PREVIEW FIXTURES
        List<SchedulePreviewFixtureResponse> fixtures = buildPreviewFixtures(simulationResult);

        // ==========================================
        // STEP 11: PREPARE PREVIEW ANALYSIS
        // ==========================================
        ScheduleAnalysisResponse analysis = scheduleAnalysisEngine.analyze(
                simulationResult, simulationRequest.getCalendarConfig(), capacity);

        // STEP 12: PREPARE PREVIEW RESPONSE
        return buildPreviewResponse(request, tournament, simulationResult,
                capacity, teamDraws, fixtures, analysis, startedAt);
    }

    // ==========================================
    // 2. IDENTIFY EXPECTED ALLOCATION FAILURES
    // ==========================================
    private boolean isExpectedAllocationFailure(IllegalStateException ex) {
        String message = ex.getMessage();
        return message != null && (message.startsWith("Unable to allocate match ")
                || message.startsWith("Unable to allocate playoff match ")
                || message.startsWith("Unable to generate a schedule without consecutive matches"));
    }

    // ==========================================
    // 3. BUILD SCHEDULE SIMULATION REQUEST
    // ==========================================
    private ScheduleSimulationRequest buildSimulationRequest(
            MatchScheduleCreateRequest request, Tournament tournament,
            List<TournamentTeam> randomizedTeams, String leagueFormat,
            PlayoffFormat playoffFormat, long seed) {
        SchedulingCalendarConfig calendarConfig = schedulingCalendarConfigFactory.fromRequest(request);
        ScheduleSimulationRequest simulationRequest = new ScheduleSimulationRequest();
        simulationRequest.setTournamentId(tournament.getId());
        simulationRequest.setRandomSeed(seed);
        simulationRequest.setRandomizedTeams(randomizedTeams);
        simulationRequest.setLeagueFormat(leagueFormat);
        simulationRequest.setOpponentsToSkip(request.getOpponentsToSkip());
        simulationRequest.setPlayoffFormat(playoffFormat);
        simulationRequest.setCalendarConfig(calendarConfig);
        return simulationRequest;
    }

    // ==========================================
    // 4. BUILD PREVIEW TEAM DRAWS
    // ==========================================
    private List<SchedulePreviewTeamDrawResponse> buildPreviewTeamDraws(
            List<TournamentTeam> randomizedTeams) {
        List<SchedulePreviewTeamDrawResponse> teamDraws = new ArrayList<>(randomizedTeams.size());
        for (int i = 0; i < randomizedTeams.size(); i++) {
            TournamentTeam tournamentTeam = randomizedTeams.get(i);
            Team team = tournamentTeam.getTeam();
            SchedulePreviewTeamDrawResponse response = new SchedulePreviewTeamDrawResponse();
            response.setTournamentTeamId(tournamentTeam.getId());
            response.setTeamId(team.getId());
            response.setTeamName(team.getName());
            response.setTeamShortName(team.getShortName());
            response.setTeamLogoUrl(team.getLogoUrl());
            response.setRandomNumber(i + 1);
            teamDraws.add(response);
        }
        return teamDraws;
    }

    // ==========================================
    // 5. BUILD PREVIEW FIXTURES
    // ==========================================
    private List<SchedulePreviewFixtureResponse> buildPreviewFixtures(ScheduleSimulationResult simulationResult) {
        Map<UUID, TournamentTeam> teamById = buildTournamentTeamLookup(simulationResult.getRandomizedTeams());
        Map<LocalDate, Integer> dayNumberByDate = buildPlayingDayLookup(simulationResult.getPlayingDates());
        List<SchedulePreviewFixtureResponse> fixtures = new ArrayList<>(simulationResult.getTotalMatches());
        for (AllocatedFixture allocated : simulationResult.getAllocatedFixtures()) {
            fixtures.add(buildPreviewLeagueFixture(allocated, teamById, dayNumberByDate));
        }
        for (AllocatedPlayoffFixture allocated : simulationResult.getAllocatedPlayoffFixtures()) {
            fixtures.add(buildPreviewPlayoffFixture(allocated, dayNumberByDate));
        }
        fixtures.sort(Comparator.comparingInt(SchedulePreviewFixtureResponse::getMatchNumber));
        return fixtures;
    }

    // ==========================================
    // 6. BUILD TOURNAMENT TEAM LOOKUP
    // ==========================================
    private Map<UUID, TournamentTeam> buildTournamentTeamLookup(List<TournamentTeam> randomizedTeams) {
        Map<UUID, TournamentTeam> teamById = new HashMap<>();
        for (TournamentTeam tournamentTeam : randomizedTeams) {
            teamById.put(tournamentTeam.getId(), tournamentTeam);
        }
        return teamById;
    }

    // ==========================================
    // 7. BUILD PLAYING DAY LOOKUP
    // ==========================================
    private Map<LocalDate, Integer> buildPlayingDayLookup(List<LocalDate> playingDates) {
        Map<LocalDate, Integer> dayNumberByDate = new HashMap<>();
        List<LocalDate> sortedPlayingDates = playingDates.stream().distinct().sorted().toList();
        for (int i = 0; i < sortedPlayingDates.size(); i++) {
            dayNumberByDate.put(sortedPlayingDates.get(i), i + 1);
        }
        return dayNumberByDate;
    }

    // ==========================================
    // 8. BUILD PREVIEW LEAGUE FIXTURE
    // ==========================================
    private SchedulePreviewFixtureResponse buildPreviewLeagueFixture(
            AllocatedFixture allocated, Map<UUID, TournamentTeam> teamById,
            Map<LocalDate, Integer> dayNumberByDate) {
        TournamentTeam homeTournamentTeam = teamById.get(allocated.homeTournamentTeamId());
        TournamentTeam awayTournamentTeam = teamById.get(allocated.awayTournamentTeamId());
        if (homeTournamentTeam == null || awayTournamentTeam == null) {
            throw new IllegalStateException("Generated fixture references an unknown tournament team.");
        }
        Team homeTeam = homeTournamentTeam.getTeam();
        Team awayTeam = awayTournamentTeam.getTeam();
        SchedulePreviewFixtureResponse response = new SchedulePreviewFixtureResponse();
        response.setMatchNumber(allocated.matchNumber());
        response.setRoundNumber(allocated.roundNumber());
        response.setMatchStage(MatchStage.fromValue("LEAGUE"));
        response.setHomeTournamentTeamId(homeTournamentTeam.getId());
        response.setHomeTeamId(homeTeam.getId());
        response.setHomeTeamName(homeTeam.getName());
        response.setHomeTeamShortName(homeTeam.getShortName());
        response.setHomeTeamLogoUrl(homeTeam.getLogoUrl());
        response.setAwayTournamentTeamId(awayTournamentTeam.getId());
        response.setAwayTeamId(awayTeam.getId());
        response.setAwayTeamName(awayTeam.getName());
        response.setAwayTeamShortName(awayTeam.getShortName());
        response.setAwayTeamLogoUrl(awayTeam.getLogoUrl());
        response.setDayNumber(resolveDayNumber(allocated.matchDate(), dayNumberByDate));
        response.setMatchDate(allocated.matchDate());
        response.setStartTime(allocated.startTime());
        response.setEndTime(allocated.endTime());
        response.setGroundNumber(allocated.groundNumber());
        return response;
    }

    // ==========================================
    // 9. BUILD PREVIEW PLAYOFF FIXTURE
    // ==========================================
    private SchedulePreviewFixtureResponse buildPreviewPlayoffFixture(
            AllocatedPlayoffFixture allocated, Map<LocalDate, Integer> dayNumberByDate) {
        SchedulePreviewFixtureResponse response = new SchedulePreviewFixtureResponse();
        response.setMatchNumber(allocated.matchNumber());
        response.setRoundNumber(allocated.roundNumber());
        response.setMatchStage(allocated.matchStage());
        response.setHomeTeamSource(allocated.homeTeamSource());
        response.setAwayTeamSource(allocated.awayTeamSource());
        response.setDayNumber(resolveDayNumber(allocated.matchDate(), dayNumberByDate));
        response.setMatchDate(allocated.matchDate());
        response.setStartTime(allocated.startTime());
        response.setEndTime(allocated.endTime());
        response.setGroundNumber(allocated.groundNumber());
        return response;
    }

    // ==========================================
    // 10. RESOLVE PLAYING DAY NUMBER
    // ==========================================
    private int resolveDayNumber(LocalDate matchDate, Map<LocalDate, Integer> dayNumberByDate) {
        Integer dayNumber = dayNumberByDate.get(matchDate);
        if (dayNumber == null) {
            throw new IllegalStateException("Generated fixture references an invalid playing date: " + matchDate);
        }
        return dayNumber;
    }
    // ==========================================
    // 11. BUILD COMPLETE PREVIEW RESPONSE
    // ==========================================
    private MatchSchedulePreviewResponse buildPreviewResponse(
            MatchScheduleCreateRequest request,
            Tournament tournament,
            ScheduleSimulationResult simulationResult,
            ScheduleCapacityResponse capacity,
            List<SchedulePreviewTeamDrawResponse> teamDraws,
            List<SchedulePreviewFixtureResponse> fixtures,
            ScheduleAnalysisResponse analysis,
            long startedAt) {

        MatchSchedulePreviewResponse response = new MatchSchedulePreviewResponse();
        boolean ready = analysis.isValidationPerformed()
                && analysis.isAllocationSuccessful()
                && analysis.isAllMandatoryConstraintsSatisfied()
                && analysis.getErrors().isEmpty();

        response.setTournamentId(tournament.getId());
        response.setTournamentName(tournament.getName());
        response.setTournamentLogoUrl(tournament.getLogoUrl());
        response.setScheduleName(request.getName());

        response.setPreviewSuccessful(ready);
        response.setSimulationPerformed(true);
        response.setConfigurationValid(true);
        response.setReadyToCreate(ready);
        response.setPreviewStatus(ready ? "SUCCESS" : "VALIDATION_FAILED");
        response.setMessage(ready
                ? "Match schedule preview generated successfully."
                : "Match schedule preview generated with validation errors.");

        response.setConfiguration(request);
        response.setRandomSeed(simulationResult.getRandomSeed());
        response.setTotalTeams(simulationResult.getTotalTeams());
        response.setTotalLeagueMatches(capacity.getTotalLeagueMatches());
        response.setTotalPlayoffMatches(capacity.getTotalPlayoffMatches());
        response.setTotalMatches(capacity.getTotalRequiredMatches());
        response.setTotalAllocatedMatches(simulationResult.getTotalMatches());
        response.setTotalPlayingDays(simulationResult.getTotalPlayingDays());

        response.setTeamDraws(teamDraws);
        response.setFixtures(fixtures);
        response.setAnalysis(analysis);
        response.setWarnings(new ArrayList<>(analysis.getWarnings()));
        response.setErrors(new ArrayList<>(analysis.getErrors()));
        response.setRecommendations(scheduleRecommendationEngine.generateRecommendations(
                request, capacity, analysis, simulationResult.getRandomizedTeams(),
                simulationResult.getRandomSeed()));
        response.setPreviewGeneratedAt(LocalDateTime.now());
        response.setProcessingTimeMillis(
                TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startedAt));
        return response;
    }
    // ==========================================
    // 12. BUILD STRUCTURED FAILURE RESPONSE
    // ==========================================
    private MatchSchedulePreviewResponse buildFailureResponse(
            MatchScheduleCreateRequest request, Tournament tournament,
            List<TournamentTeam> randomizedTeams, long seed,
            ScheduleCapacityResponse capacity, boolean simulationPerformed,
            String status, String message, long startedAt) {
        MatchSchedulePreviewResponse response = new MatchSchedulePreviewResponse();
        response.setTournamentId(tournament.getId());
        response.setTournamentName(tournament.getName());
        response.setTournamentLogoUrl(tournament.getLogoUrl());
        response.setScheduleName(request.getName());
        response.setConfiguration(request);
        response.setRandomSeed(seed);
        response.setConfigurationValid(true);
        response.setPreviewSuccessful(false);
        response.setReadyToCreate(false);
        response.setSimulationPerformed(simulationPerformed);
        response.setPreviewStatus(status);
        response.setMessage(message);
        response.setTotalTeams(capacity.getTotalTeams());
        response.setTotalLeagueMatches(capacity.getTotalLeagueMatches());
        response.setTotalPlayoffMatches(capacity.getTotalPlayoffMatches());
        response.setTotalMatches(capacity.getTotalRequiredMatches());
        response.setTotalAllocatedMatches(0);
        response.setTotalPlayingDays(capacity.getAvailablePlayingDays());
        response.setTeamDraws(buildPreviewTeamDraws(randomizedTeams));
        response.setFixtures(new ArrayList<>());
        response.setErrors(new ArrayList<>(List.of(message)));
        ScheduleAnalysisResponse analysis = new ScheduleAnalysisResponse();
        analysis.setCapacity(capacity);
        analysis.setUnallocatedMatches(capacity.getTotalRequiredMatches());
        analysis.setAllocationSuccessful(false);
        analysis.setValidationPerformed(false);
        analysis.setAllMandatoryConstraintsSatisfied(false);
        analysis.setErrors(new ArrayList<>(List.of(message)));
        response.setAnalysis(analysis);
        // No baseline fixture analysis exists for a failed original simulation.
        response.setRecommendations(scheduleRecommendationEngine.generateRecommendations(
                request, capacity, null, randomizedTeams, seed));
        if (simulationPerformed && response.getRecommendations().isEmpty()) {
            response.setWarnings(new ArrayList<>(List.of(
                    "Capacity alone does not guarantee feasibility. Review playing dates, rest constraints and the random seed.")));
        }
        response.setPreviewGeneratedAt(LocalDateTime.now());
        response.setProcessingTimeMillis(TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startedAt));
        return response;
    }
}
