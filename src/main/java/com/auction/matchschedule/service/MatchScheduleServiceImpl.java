package com.auction.matchschedule.service;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.auction.matchschedule.dto.request.FixturePreferenceRequest;
import com.auction.matchschedule.dto.request.MatchScheduleCreateRequest;
import com.auction.matchschedule.dto.request.MatchScheduleGenerateRequest;
import com.auction.matchschedule.dto.request.MatchScheduleKnockoutConfigRequest;
import com.auction.matchschedule.dto.request.MatchScheduleStageRestConfigRequest;
import com.auction.matchschedule.dto.response.MatchScheduleFixtureResponse;
import com.auction.matchschedule.dto.response.MatchScheduleGenerationResponse;
import com.auction.matchschedule.dto.response.MatchScheduleKnockoutConfigResponse;
import com.auction.matchschedule.dto.response.MatchScheduleResponse;
import com.auction.matchschedule.dto.response.MatchScheduleTeamDrawResponse;

import com.auction.matchschedule.engine.RandomTeamDrawGenerator;
import com.auction.matchschedule.service.support.GroupScheduleFixturePersistenceService;
import com.auction.matchschedule.engine.SchedulingCalendarConfig;
import com.auction.matchschedule.engine.ScheduleSimulationEngine;
import com.auction.matchschedule.engine.ScheduleSimulationRequest;
import com.auction.matchschedule.engine.ScheduleSimulationResult;

import com.auction.matchschedule.engine.CalendarFixtureAllocator.AllocatedFixture;

import com.auction.matchschedule.entity.MatchSchedule;
import com.auction.matchschedule.entity.MatchScheduleExcludedDate;
import com.auction.matchschedule.entity.MatchScheduleFixture;
import com.auction.matchschedule.entity.MatchScheduleKnockoutConfig;
import com.auction.matchschedule.entity.MatchScheduleStageRestConfig;
import com.auction.matchschedule.entity.MatchScheduleTeamDraw;

import com.auction.matchschedule.enums.MatchFixtureStatus;
import com.auction.matchschedule.enums.MatchScheduleStatus;
import com.auction.matchschedule.enums.CompetitionFormat;
import com.auction.matchschedule.enums.FixturePreferenceType;
import com.auction.matchschedule.enums.KnockoutMappingStatus;
import com.auction.matchschedule.service.support.MatchScheduleGroupLockingService;
import com.auction.matchschedule.service.support.MatchScheduleGroupUnlockingService;
import com.auction.matchschedule.validator.MatchScheduleGroupConfigurationValidator.ValidatedGroupConfiguration;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import com.auction.matchschedule.enums.MatchStage;
import com.auction.matchschedule.enums.SchedulingType;

import com.auction.matchschedule.mapper.MatchScheduleMapper;

import com.auction.matchschedule.repository.MatchScheduleExcludedDateRepository;
import com.auction.matchschedule.repository.MatchScheduleFixtureRepository;
import com.auction.matchschedule.repository.MatchScheduleRepository;
import com.auction.matchschedule.repository.MatchScheduleKnockoutConfigRepository;
import com.auction.matchschedule.repository.MatchScheduleStageRestConfigRepository;
import com.auction.matchschedule.repository.MatchScheduleTeamDrawRepository;

import com.auction.matchschedule.validator.MatchScheduleConfigurationValidator;

import com.auction.tournament.entity.Tournament;
import com.auction.tournament.repository.TournamentRepository;
import com.auction.matchschedule.enums.PlayoffFormat;
import com.auction.tournamentteam.entity.TournamentTeam;

import com.auction.matchschedule.engine.PlayoffFixtureAllocator.AllocatedPlayoffFixture;

@Service
@Transactional
public class MatchScheduleServiceImpl implements MatchScheduleService {

        // ==========================================
        // REPOSITORIES
        // ==========================================

        private final MatchScheduleRepository scheduleRepository;
        private final MatchScheduleFixtureRepository fixtureRepository;
        private final MatchScheduleTeamDrawRepository teamDrawRepository;
        private final MatchScheduleExcludedDateRepository excludedDateRepository;
        private final MatchScheduleStageRestConfigRepository stageRestConfigRepository;
        private final MatchScheduleKnockoutConfigRepository knockoutConfigRepository;
        private final TournamentRepository tournamentRepository;

        // ==========================================
        // MAPPER
        // ==========================================

        private final MatchScheduleMapper mapper;

        // ==========================================
        // SCHEDULING ENGINES
        // ==========================================

        private final RandomTeamDrawGenerator randomTeamDrawGenerator;

        private final ScheduleSimulationEngine scheduleSimulationEngine;
        private final GroupMatchScheduleService groupMatchScheduleService;
        private final MatchScheduleFixturePreferenceService fixturePreferenceService;
        private final GroupScheduleFixturePersistenceService groupFixturePersistenceService;

        // ==========================================
        // VALIDATORS
        // ==========================================

        private final MatchScheduleConfigurationValidator configurationValidator;
        private final MatchScheduleGroupLockingService groupLockingService;
        private final MatchScheduleGroupUnlockingService groupUnlockingService;

        // ==========================================
        // CONSTRUCTOR
        // ==========================================

        public MatchScheduleServiceImpl(MatchScheduleRepository scheduleRepository,
                        MatchScheduleFixtureRepository fixtureRepository, MatchScheduleTeamDrawRepository teamDrawRepository,
                        MatchScheduleExcludedDateRepository excludedDateRepository, TournamentRepository tournamentRepository,
                        MatchScheduleMapper mapper, RandomTeamDrawGenerator randomTeamDrawGenerator,
                        ScheduleSimulationEngine scheduleSimulationEngine,
                        MatchScheduleConfigurationValidator configurationValidator,
                        MatchScheduleGroupLockingService groupLockingService,
                        MatchScheduleStageRestConfigRepository stageRestConfigRepository,
                        MatchScheduleKnockoutConfigRepository knockoutConfigRepository,
                        MatchScheduleGroupUnlockingService groupUnlockingService,
                        GroupMatchScheduleService groupMatchScheduleService,
                        GroupScheduleFixturePersistenceService groupFixturePersistenceService,
                        MatchScheduleFixturePreferenceService fixturePreferenceService) {

                this.scheduleRepository = scheduleRepository;
                this.fixtureRepository = fixtureRepository;
                this.teamDrawRepository = teamDrawRepository;
                this.excludedDateRepository = excludedDateRepository;
                this.tournamentRepository = tournamentRepository;
                this.mapper = mapper;

                this.randomTeamDrawGenerator = randomTeamDrawGenerator;

                this.scheduleSimulationEngine = scheduleSimulationEngine;
                this.groupMatchScheduleService = groupMatchScheduleService;
                this.fixturePreferenceService = fixturePreferenceService;
                this.groupFixturePersistenceService = groupFixturePersistenceService;
                this.configurationValidator = configurationValidator;
                this.groupLockingService = groupLockingService;
                this.groupUnlockingService = groupUnlockingService;
                this.stageRestConfigRepository = stageRestConfigRepository;
                this.knockoutConfigRepository = knockoutConfigRepository;
        }

        // ==========================================
        // 1. CREATE DRAFT SCHEDULE
        // ==========================================

        @Override
        public MatchScheduleResponse createSchedule(MatchScheduleCreateRequest request) {

                configurationValidator.validateScheduleConfiguration(request);

                // ==========================================
                // VALIDATE LEAGUE CONFIGURATION
                // ==========================================

                String normalizedLeagueFormat = configurationValidator.validateLeagueConfiguration(request.getLeagueFormat(),
                                request.getOpponentsToSkip());

                // ==========================================
                // VALIDATE PLAYOFF CONFIGURATION
                // ==========================================

                PlayoffFormat playoffFormat = configurationValidator.validatePlayoffConfiguration(request.getPlayoffFormat());

                // Acquire the tournament lock before loading the group configuration.
                ValidatedGroupConfiguration validatedGroup = groupLockingService.lockForScheduleCreation(request);

                Tournament tournament = tournamentRepository.findById(request.getTournamentId())
                                .orElseThrow(() -> new IllegalArgumentException("Tournament not found: " + request.getTournamentId()));

                MatchSchedule schedule = new MatchSchedule();

                schedule.setTournament(tournament);
                schedule.setName(request.getName());

                schedule.setSchedulingType(request.getSchedulingType().name());

                schedule.setLeagueFormat(normalizedLeagueFormat);
                schedule.setOpponentsToSkip(request.getOpponentsToSkip());
                // ==========================================
                // PLAYOFF CONFIGURATION
                // ==========================================

                schedule.setPlayoffFormat(playoffFormat.name());

                schedule.setQualifyingTeamCount(playoffFormat.isDynamic()
                ? playoffFormat.getQualifyingTeamCount(request.getQualifyingTeamCount())
                : playoffFormat.getQualifyingTeamCount());

        // ==========================================
        // COMPETITION AND GROUP CONFIGURATION
        // ==========================================
        schedule.setCompetitionFormat(request.getCompetitionFormat());
        if (validatedGroup != null) {
            schedule.setGroupConfiguration(validatedGroup.configuration());
            schedule.setGroupConfigurationVersion(validatedGroup.configuration().getVersion());
        }
        schedule.setQualificationMethod(request.getQualificationMethod());
        schedule.setQualifiersPerGroup(request.getQualifiersPerGroup());
        schedule.setStageSpecificRestEnabled(request.getStageSpecificRestEnabled());
        schedule.setLeagueToKnockoutGapMinutes(request.getLeagueToKnockoutGapMinutes());

                schedule.setStartDate(request.getStartDate());
                schedule.setEndDate(request.getEndDate());

                schedule.setAllowedDaysOfWeek(serializeDays(request.getAllowedDaysOfWeek()));

                schedule.setSelectedDates(serializeDates(request.getSelectedDates()));

                schedule.setDailyStartTime(request.getDailyStartTime());
                schedule.setDailyEndTime(request.getDailyEndTime());

                schedule.setMatchDurationMinutes(request.getMatchDurationMinutes());

                schedule.setBreakBetweenMatchesMinutes(request.getBreakBetweenMatchesMinutes());

                schedule.setMinimumRestMinutes(request.getMinimumRestMinutes());

                schedule.setMinimumMatchesBetweenAppearances(request.getMinimumMatchesBetweenAppearances());

                schedule.setMaxMatchesPerTeamPerDay(request.getMaxMatchesPerTeamPerDay());

                schedule.setNumberOfGrounds(request.getNumberOfGrounds());

                schedule.setRandomSeed(
                                request.getRandomSeed() != null ? request.getRandomSeed() : ThreadLocalRandom.current().nextLong());

                schedule.setGenerationNumber(1);
                schedule.setStatus(MatchScheduleStatus.DRAFT);

                MatchSchedule saved = scheduleRepository.save(schedule);

                if (request.getExcludedDates() != null) {

                        for (LocalDate date : request.getExcludedDates()) {

                                MatchScheduleExcludedDate excluded = new MatchScheduleExcludedDate();

                                excluded.setMatchSchedule(saved);
                                excluded.setExcludedDate(date);

                                excludedDateRepository.save(excluded);
                        }
                }

                persistStageRestConfigs(saved, request);
                persistKnockoutConfig(saved, request);

                return buildScheduleResponse(saved);
        }

        // ==========================================
        // 1A. PERSIST STAGE-SPECIFIC REST CONFIGURATION
        // ==========================================

        private void persistStageRestConfigs(MatchSchedule schedule, MatchScheduleCreateRequest request) {

                // The request has already passed stage-specific rest validation.
                if (!Boolean.TRUE.equals(request.getStageSpecificRestEnabled())
                                || request.getStageRestConfigs().isEmpty()) {
                        return;
                }

                List<MatchScheduleStageRestConfig> configs = new ArrayList<>();

                for (MatchScheduleStageRestConfigRequest rule : request.getStageRestConfigs()) {
                        MatchScheduleStageRestConfig config = new MatchScheduleStageRestConfig();
                        config.setMatchSchedule(schedule);
                        config.setMatchStage(rule.getMatchStage());
                        config.setMinimumRestMinutes(rule.getMinimumRestMinutes());
                        configs.add(config);
                }

                stageRestConfigRepository.saveAll(configs);
        }

        // ==========================================
        // 1B. PERSIST INITIAL KNOCKOUT CONFIGURATION
        // ==========================================

        private void persistKnockoutConfig(MatchSchedule schedule, MatchScheduleCreateRequest request) {

                if (schedule.getCompetitionFormat() != CompetitionFormat.GROUP_BASED_LEAGUE
                                || !PlayoffFormat.SINGLE_ELIMINATION.name().equals(schedule.getPlayoffFormat())) {
                        return;
                }

                // Required mapping preferences have already passed request validation.
                MatchScheduleKnockoutConfigRequest rule = request.getKnockoutConfig();
                MatchScheduleKnockoutConfig config = new MatchScheduleKnockoutConfig();
                config.setMatchSchedule(schedule);
                config.setMappingMethod(rule.getMappingMethod());
                config.setMappingTiming(rule.getMappingTiming());
                config.setAvoidSameGroupInFirstRound(rule.getAvoidSameGroupInFirstRound());
                config.setMappingStatus(KnockoutMappingStatus.PENDING);
                config.setRandomSeed(null);
                config.setConfirmedBy(null);
                config.setConfirmedAt(null);

                knockoutConfigRepository.save(config);
        }

        // ==========================================
        // 2. GET SCHEDULE BY ID
        // ==========================================

        @Override
        @Transactional(readOnly = true)
        public MatchScheduleResponse getScheduleById(UUID scheduleId) {

                MatchSchedule schedule = findSchedule(scheduleId);

                return buildScheduleResponse(schedule);
        }

        // ==========================================
        // 3. GET SCHEDULES BY TOURNAMENT
        // ==========================================

        @Override
        @Transactional(readOnly = true)
        public List<MatchScheduleResponse> getSchedulesByTournament(UUID tournamentId) {

                return scheduleRepository.findByTournamentIdOrderByCreatedAtDesc(tournamentId).stream()
                                .map(this::buildScheduleResponse).toList();
        }

        // ==========================================
        // 4. GENERATE / REGENERATE SCHEDULE
        // ==========================================

        @Override
        public MatchScheduleGenerationResponse generateSchedule(UUID scheduleId, MatchScheduleGenerateRequest request) {

                // Serialize generation and deletion for the same tournament.
                lockTournamentForSchedule(scheduleId);
                MatchSchedule schedule = findSchedule(scheduleId);

                boolean groupBased = schedule.getCompetitionFormat() == CompetitionFormat.GROUP_BASED_LEAGUE;

                List<FixturePreferenceRequest> preferences = request == null
                                || request.getFixturePreferences() == null
                                ? List.of() : request.getFixturePreferences();
                if (!groupBased && !preferences.isEmpty()) {
                        throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                                "Fixture preferences are supported only for group-based scheduling.");
                }

                // Standard engine does not enforce positive stage-specific rest rules.
                if (!groupBased && Boolean.TRUE.equals(schedule.getStageSpecificRestEnabled())
                        && ((schedule.getLeagueToKnockoutGapMinutes() != null
                                && schedule.getLeagueToKnockoutGapMinutes() > 0)
                            || stageRestConfigRepository.findByMatchSchedule_Id(scheduleId)
                                    .stream().anyMatch(rule -> rule.getMinimumRestMinutes() > 0))) {
                        throw new ResponseStatusException(HttpStatus.CONFLICT,
                                "Stage-specific rest enforcement is not available for standard scheduling yet.");
                }

                // Only draft schedules can be generated.
                if (schedule.getStatus() != MatchScheduleStatus.DRAFT) {
                        throw new IllegalStateException("Only DRAFT schedules can be generated.");
                }

                boolean regenerate = request != null && Boolean.TRUE.equals(request.getRegenerate());

                long existingFixtures = fixtureRepository.countByMatchScheduleId(scheduleId);

                long existingDraws = teamDrawRepository.countByMatchScheduleId(scheduleId);

                boolean hasExistingData = existingFixtures > 0 || existingDraws > 0;

                if (hasExistingData && !regenerate) {
                        throw new IllegalStateException(
                                        "This schedule already has generated data. " + "Set regenerate=true to replace it.");
                }

                // ==========================================
                // STEP 1: RESOLVE GENERATION SETTINGS
                // ==========================================

                long seed = request != null && request.getRandomSeed() != null ? request.getRandomSeed()
                                : schedule.getRandomSeed();

                Integer minimumGap = schedule.getMinimumMatchesBetweenAppearances();

                if (request != null && request.getMinimumMatchesBetweenAppearances() != null) {
                        minimumGap = request.getMinimumMatchesBetweenAppearances();
                }

                configurationValidator.validateMinimumMatchGap(minimumGap);

                // ==========================================
                // STEP 1G: GROUP-BASED GENERATION
                // ==========================================
                if (groupBased) {
                        List<FixturePreferenceRequest> resolvedPreferences =
                                resolveFixturePreferences(scheduleId, preferences);
                        return generateGroupSchedule(schedule, seed, minimumGap, hasExistingData && regenerate, resolvedPreferences);
                }


                // ==========================================
                // STEP 1A: VALIDATE LEAGUE CONFIGURATION
                // ==========================================

                String leagueFormat = configurationValidator.validateLeagueConfiguration(schedule.getLeagueFormat(), schedule.getOpponentsToSkip());

                // ==========================================
                // STEP 1B: VALIDATE PLAYOFF CONFIGURATION
                // ==========================================

                PlayoffFormat playoffFormat = configurationValidator.validatePlayoffConfiguration(schedule.getPlayoffFormat());

                // Validate saved qualifying team count.

                if (!Integer.valueOf(playoffFormat.getQualifyingTeamCount()).equals(schedule.getQualifyingTeamCount())) {

                        throw new IllegalStateException(
                                        "Invalid qualifying team count for playoff format: " + playoffFormat.name());
                }

                // ==========================================
                // STEP 2: RANDOM TEAM DRAW
                // ==========================================

                List<TournamentTeam> randomizedTeams = randomTeamDrawGenerator
                                .generateRandomDraw(schedule.getTournament().getId(), seed);

                // ==========================================
                // STEP 2A: VALIDATE PARTIAL ROUND ROBIN
                // ==========================================

                // Validate against the actual active tournament teams.

                if ("PARTIAL_ROUND_ROBIN".equals(leagueFormat)) {

                        configurationValidator.validatePartialRoundRobinTeamCount(randomizedTeams.size(), schedule.getOpponentsToSkip());
                }

                // ==========================================
                // STEP 2B: VALIDATE PLAYOFF TEAM COUNT
                // ==========================================

                configurationValidator.validatePlayoffTeamCount(playoffFormat, randomizedTeams.size());

                // ==========================================
                // STEP 3: BUILD SIMULATION REQUEST
                // ==========================================

                ScheduleSimulationRequest simulationRequest = buildSimulationRequest(schedule, randomizedTeams,
                                leagueFormat, playoffFormat, seed, minimumGap);

                // ==========================================
                // STEP 4: SIMULATE COMPLETE MATCH SCHEDULE
                // ==========================================

                ScheduleSimulationResult simulationResult = scheduleSimulationEngine.simulate(simulationRequest);

                // ==========================================
                // STEP 5: EXTRACT VALIDATED LEAGUE FIXTURES
                // ==========================================

                List<AllocatedFixture> allocatedFixtures = simulationResult.getAllocatedFixtures();

                // ==========================================
                // STEP 6: EXTRACT VALIDATED PLAYOFF FIXTURES
                // ==========================================

                List<AllocatedPlayoffFixture> allocatedPlayoffFixtures = simulationResult.getAllocatedPlayoffFixtures();

                // ==========================================
                // STEP 10: DELETE PREVIOUS GENERATED DATA
                // ==========================================

                // Generation and replacement happen in the
                // same transaction. A failure rolls back changes.

                if (hasExistingData && regenerate) {

                        fixtureRepository.deleteByMatchScheduleId(scheduleId);

                        teamDrawRepository.deleteByMatchScheduleId(scheduleId);

                        // Ensure deletions are executed before
                        // inserting replacement rows.
                        fixtureRepository.flush();
                        teamDrawRepository.flush();
                }

                // ==========================================
                // STEP 11: SAVE RANDOMIZED TEAM DRAWS
                // ==========================================

                List<MatchScheduleTeamDraw> draws = new ArrayList<>();

                for (int i = 0; i < randomizedTeams.size(); i++) {

                        MatchScheduleTeamDraw draw = new MatchScheduleTeamDraw();

                        draw.setMatchSchedule(schedule);

                        draw.setTournamentTeam(randomizedTeams.get(i));

                        draw.setRandomNumber(i + 1);

                        draws.add(draw);
                }

                draws = teamDrawRepository.saveAll(draws);

                // ==========================================
                // STEP 12: BUILD TOURNAMENT TEAM LOOKUP
                // ==========================================

                Map<UUID, TournamentTeam> teamById = new HashMap<>();

                for (TournamentTeam team : randomizedTeams) {
                        teamById.put(team.getId(), team);
                }

                // ==========================================
                // STEP 13: SAVE LEAGUE FIXTURES
                // ==========================================

                List<MatchScheduleFixture> fixtures = new ArrayList<>();

                for (AllocatedFixture allocated : allocatedFixtures) {

                        TournamentTeam homeTeam = teamById.get(allocated.homeTournamentTeamId());

                        TournamentTeam awayTeam = teamById.get(allocated.awayTournamentTeamId());

                        if (homeTeam == null || awayTeam == null) {
                                throw new IllegalStateException("Generated fixture references an " + "unknown tournament team.");
                        }

                        MatchScheduleFixture fixture = new MatchScheduleFixture();

                        fixture.setMatchSchedule(schedule);

                        fixture.setMatchNumber(allocated.matchNumber());

                        fixture.setRoundNumber(allocated.roundNumber());

                        fixture.setMatchStage("LEAGUE");

                        fixture.setHomeTournamentTeam(homeTeam);
                        fixture.setAwayTournamentTeam(awayTeam);

                        fixture.setMatchDate(allocated.matchDate());

                        fixture.setStartTime(allocated.startTime());

                        fixture.setEndTime(allocated.endTime());

                        fixture.setGroundNumber(allocated.groundNumber());

                        fixture.setStatus(MatchFixtureStatus.SCHEDULED);

                        fixtures.add(fixture);
                }

                // ==========================================
                // STEP 13A: PREPARE PLAYOFF FIXTURES
                // ==========================================

                for (AllocatedPlayoffFixture allocated : allocatedPlayoffFixtures) {
                        MatchScheduleFixture fixture = new MatchScheduleFixture();
                        fixture.setMatchSchedule(schedule);
                        fixture.setMatchNumber(allocated.matchNumber());
                        fixture.setRoundNumber(allocated.roundNumber());
                        fixture.setMatchStage(allocated.matchStage().name());

                        // Actual teams are resolved after league standings and results.
                        fixture.setHomeTournamentTeam(null);
                        fixture.setAwayTournamentTeam(null);
                        fixture.setHomeTeamSource(allocated.homeTeamSource());
                        fixture.setAwayTeamSource(allocated.awayTeamSource());
                        fixture.setMatchDate(allocated.matchDate());
                        fixture.setStartTime(allocated.startTime());
                        fixture.setEndTime(allocated.endTime());
                        fixture.setGroundNumber(allocated.groundNumber());
                        fixture.setStatus(MatchFixtureStatus.SCHEDULED);
                        fixtures.add(fixture);
                }

                // ==========================================
                // STEP 13B: PERSIST ALL GENERATED FIXTURES
                // ==========================================

                fixtures = fixtureRepository.saveAll(fixtures);

                // ==========================================
                // STEP 14: UPDATE GENERATION METADATA
                // ==========================================

                schedule.setRandomSeed(seed);

                schedule.setMinimumMatchesBetweenAppearances(minimumGap);

                if (hasExistingData && regenerate) {

                        schedule.setGenerationNumber(schedule.getGenerationNumber() + 1);
                }

                scheduleRepository.save(schedule);

                // Flush before preparing the response so that
                // database constraint violations surface here.
                teamDrawRepository.flush();
                fixtureRepository.flush();
                scheduleRepository.flush();

                // ==========================================
                // STEP 15: PREPARE GENERATION RESPONSE
                // ==========================================

                MatchScheduleGenerationResponse response = new MatchScheduleGenerationResponse();

                response.setMatchScheduleId(schedule.getId());

                response.setTournamentId(schedule.getTournament().getId());

                response.setScheduleName(schedule.getName());

                response.setStatus(schedule.getStatus());

                response.setGenerationNumber(schedule.getGenerationNumber());

                response.setRandomSeed(seed);

                response.setRegenerated(hasExistingData && regenerate);

                response.setTotalTeams(draws.size());

                response.setTotalLeagueMatches(allocatedFixtures.size());
                response.setTotalPlayoffMatches(allocatedPlayoffFixtures.size());

                response.setTotalMatches(fixtures.size());

                response.setTeamDraws(mapper.toTeamDrawResponses(draws));

                response.setFixtures(mapper.toFixtureResponses(fixtures));

                response.setGeneratedAt(LocalDateTime.now());

                return response;
        }

        // ==========================================
        // 4A. GENERATE / REGENERATE GROUP SCHEDULE
        // ==========================================
        private MatchScheduleGenerationResponse generateGroupSchedule(
                        MatchSchedule schedule, long seed, int minimumGap, boolean regenerated,
                        List<FixturePreferenceRequest> preferences) {

                // The public generation method owns the transaction and tournament lock.
                // Simulate before deleting any previous generated data.
                var simulation = groupMatchScheduleService.simulate(schedule, seed, minimumGap, preferences);

                if (regenerated) {
                        fixtureRepository.deleteByMatchScheduleId(schedule.getId());
                        teamDrawRepository.deleteByMatchScheduleId(schedule.getId());
                        fixtureRepository.flush();
                        teamDrawRepository.flush();
                }

                var persisted = groupFixturePersistenceService.persist(schedule, simulation);

                schedule.setRandomSeed(seed);
                schedule.setMinimumMatchesBetweenAppearances(minimumGap);
                if (regenerated) {
                        schedule.setGenerationNumber(schedule.getGenerationNumber() + 1);
                }
                scheduleRepository.saveAndFlush(schedule);

                MatchScheduleGenerationResponse response = new MatchScheduleGenerationResponse();
                response.setMatchScheduleId(schedule.getId());
                response.setTournamentId(schedule.getTournament().getId());
                response.setScheduleName(schedule.getName());
                response.setStatus(schedule.getStatus());
                response.setGenerationNumber(schedule.getGenerationNumber());
                response.setRandomSeed(seed);
                response.setRegenerated(regenerated);
                response.setTotalTeams(persisted.totalTeams());
                response.setTotalLeagueMatches(persisted.totalLeagueMatches());
                response.setTotalPlayoffMatches(persisted.totalKnockoutMatches());
                response.setTotalMatches(persisted.totalMatches());
                response.setTeamDraws(mapper.toTeamDrawResponses(persisted.teamDraws()));
                response.setFixtures(mapper.toFixtureResponses(persisted.fixtures()));
                response.setGeneratedAt(LocalDateTime.now());
                return response;
        }

        // ==========================================
        // 5. GET FIXTURES
        // ==========================================

        @Override
        @Transactional(readOnly = true)
        public List<MatchScheduleFixtureResponse> getFixtures(UUID scheduleId) {

                findSchedule(scheduleId);

                return mapper.toFixtureResponses(fixtureRepository.findByMatchScheduleIdOrderByMatchNumberAsc(scheduleId));
        }

        // ==========================================
        // 6. GET TEAM DRAWS
        // ==========================================

        @Override
        @Transactional(readOnly = true)
        public List<MatchScheduleTeamDrawResponse> getTeamDraws(UUID scheduleId) {

                findSchedule(scheduleId);

                return mapper.toTeamDrawResponses(teamDrawRepository.findByMatchScheduleIdOrderByRandomNumberAsc(scheduleId));
        }

        // ==========================================
        // 7. PUBLISH SCHEDULE
        // ==========================================

        @Override
        public MatchScheduleResponse publishSchedule(UUID scheduleId) {

                throw new UnsupportedOperationException("Schedule publication is not implemented yet.");
        }

        // ==========================================
        // 8. CANCEL SCHEDULE
        // ==========================================

        @Override
        public MatchScheduleResponse cancelSchedule(UUID scheduleId) {

                throw new UnsupportedOperationException("Schedule cancellation is not implemented yet.");
        }

        // ==========================================
        // 9. DELETE SCHEDULE
        // ==========================================

        @Override
        public void deleteSchedule(UUID scheduleId) {

                UUID tournamentId = lockTournamentForSchedule(scheduleId);
                MatchSchedule schedule = findSchedule(scheduleId);

                if (schedule.getStatus() != MatchScheduleStatus.DRAFT
                                && schedule.getStatus() != MatchScheduleStatus.CANCELLED) {
                        throw new ResponseStatusException(HttpStatus.CONFLICT,
                                        "Only DRAFT or CANCELLED schedules can be deleted.");
                }

                UUID configurationId = schedule.getGroupConfiguration() == null
                                ? null : schedule.getGroupConfiguration().getId();

                // V18 foreign keys do not cascade schedule deletion.
                fixtureRepository.deleteByMatchScheduleId(scheduleId);
                fixtureRepository.flush();
                teamDrawRepository.deleteByMatchScheduleId(scheduleId);
                teamDrawRepository.flush();
                excludedDateRepository.deleteAll(excludedDateRepository
                                .findByMatchScheduleIdOrderByExcludedDateAsc(scheduleId));
                excludedDateRepository.flush();

                // V27-V29 child configuration foreign keys cascade on deletion.
                scheduleRepository.delete(schedule);
                scheduleRepository.flush();

                groupUnlockingService.unlockAfterScheduleDeletion(tournamentId, configurationId);
        }

        // ==========================================
        // 10. FIND SCHEDULE
        // ==========================================

        // Acquire the parent lock before loading a mutable schedule.
        private UUID lockTournamentForSchedule(UUID scheduleId) {
                UUID tournamentId = scheduleRepository.findTournamentIdByScheduleId(scheduleId)
                                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                                                "Match schedule not found: " + scheduleId));
                tournamentRepository.findByIdForUpdate(tournamentId)
                                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                                                "Tournament not found: " + tournamentId));
                return tournamentId;
        }

        private MatchSchedule findSchedule(UUID scheduleId) {

                return scheduleRepository.findById(scheduleId)
                                .orElseThrow(() -> new IllegalArgumentException("Match schedule not found: " + scheduleId));
        }

        // ==========================================
        // 11. BUILD SCHEDULE RESPONSE
        // ==========================================

        private MatchScheduleResponse buildScheduleResponse(MatchSchedule schedule) {

                List<MatchScheduleStageRestConfig> stageRestConfigs =
                                Boolean.TRUE.equals(schedule.getStageSpecificRestEnabled())
                                                ? stageRestConfigRepository.findByMatchSchedule_Id(schedule.getId())
                                                : List.of();

                MatchScheduleKnockoutConfigResponse knockoutConfig = null;

                if (schedule.getCompetitionFormat() == CompetitionFormat.GROUP_BASED_LEAGUE
                                && PlayoffFormat.SINGLE_ELIMINATION.name().equals(schedule.getPlayoffFormat())) {
                        knockoutConfig = knockoutConfigRepository.findByMatchSchedule_Id(schedule.getId())
                                        .map(this::buildKnockoutConfigResponse)
                                        .orElse(null);
                }

                MatchScheduleResponse response = mapper.toResponse(schedule, stageRestConfigs, knockoutConfig);

                // ==========================================
                // EXCLUDED DATES
                // ==========================================

                Set<LocalDate> excludedDates = excludedDateRepository
                                .findByMatchScheduleIdOrderByExcludedDateAsc(schedule.getId()).stream()
                                .map(MatchScheduleExcludedDate::getExcludedDate).collect(Collectors.toSet());

                response.setExcludedDates(excludedDates);

                // ==========================================
                // TOTAL PARTICIPATING TEAMS
                // ==========================================

                response.setTotalTeams(Math.toIntExact(teamDrawRepository.countByMatchScheduleId(schedule.getId())));

                // ==========================================
                // FETCH GENERATED FIXTURES
                // ==========================================

                List<MatchScheduleFixture> fixtures = fixtureRepository
                                .findByMatchScheduleIdOrderByMatchNumberAsc(schedule.getId());

                // ==========================================
                // COUNT LEAGUE MATCHES
                // ==========================================

                int totalLeagueMatches = Math.toIntExact(
                                fixtures.stream().filter(fixture -> MatchStage.fromValue(fixture.getMatchStage()).isLeague()).count());

                // ==========================================
                // COUNT PLAYOFF MATCHES
                // ==========================================

                int totalPlayoffMatches = Math.toIntExact(
                                fixtures.stream().filter(fixture -> MatchStage.fromValue(fixture.getMatchStage()).isPlayoff()).count());

                // ==========================================
                // SET MATCH COUNTS
                // ==========================================

                response.setTotalLeagueMatches(totalLeagueMatches);

                response.setTotalPlayoffMatches(totalPlayoffMatches);

                response.setTotalMatches(fixtures.size());

                return response;
        }

        // ==========================================
        // 11A. BUILD KNOCKOUT CONFIGURATION RESPONSE
        // ==========================================

        private MatchScheduleKnockoutConfigResponse buildKnockoutConfigResponse(
                        MatchScheduleKnockoutConfig config) {

                MatchScheduleKnockoutConfigResponse response = new MatchScheduleKnockoutConfigResponse();
                response.setId(config.getId());
                response.setMappingMethod(config.getMappingMethod());
                response.setMappingTiming(config.getMappingTiming());
                response.setMappingStatus(config.getMappingStatus());
                response.setAvoidSameGroupInFirstRound(config.getAvoidSameGroupInFirstRound());
                response.setRandomSeed(config.getRandomSeed());
                response.setVersion(config.getVersion());
                response.setConfirmedBy(config.getConfirmedBy() == null ? null : config.getConfirmedBy().getId());
                response.setConfirmedAt(config.getConfirmedAt());
                return response;
        }

        // ==========================================
        // BUILD SCHEDULE SIMULATION REQUEST
        // ==========================================

        private ScheduleSimulationRequest buildSimulationRequest(MatchSchedule schedule,
                        List<TournamentTeam> randomizedTeams, String leagueFormat, PlayoffFormat playoffFormat,
                        long seed, int minimumGap) {

                SchedulingCalendarConfig config = buildCalendarConfig(schedule, minimumGap);

                ScheduleSimulationRequest simulationRequest = new ScheduleSimulationRequest();
                simulationRequest.setTournamentId(schedule.getTournament().getId());
                simulationRequest.setRandomSeed(seed);
                simulationRequest.setRandomizedTeams(randomizedTeams);
                simulationRequest.setLeagueFormat(leagueFormat);
                simulationRequest.setOpponentsToSkip(schedule.getOpponentsToSkip());
                simulationRequest.setPlayoffFormat(playoffFormat);
                simulationRequest.setCalendarConfig(config);

                return simulationRequest;
        }

        // ==========================================
        // 12. BUILD CALENDAR CONFIGURATION
        // ==========================================

        private SchedulingCalendarConfig buildCalendarConfig(MatchSchedule schedule, int minimumGap) {

                SchedulingCalendarConfig config = new SchedulingCalendarConfig();

                config.setSchedulingType(SchedulingType.valueOf(schedule.getSchedulingType()));

                config.setStartDate(schedule.getStartDate());

                config.setEndDate(schedule.getEndDate());

                // ------------------------------------------
                // ALLOWED WEEKDAYS
                // ------------------------------------------

                Set<DayOfWeek> allowedDays = new HashSet<>();

                if (schedule.getAllowedDaysOfWeek() != null && !schedule.getAllowedDaysOfWeek().isBlank()) {

                        for (String day : schedule.getAllowedDaysOfWeek().split(",")) {

                                allowedDays.add(DayOfWeek.valueOf(day.trim()));
                        }
                }

                config.setAllowedDaysOfWeek(allowedDays);

                // ------------------------------------------
                // SELECTED PLAYING DATES
                // ------------------------------------------

                Set<LocalDate> selectedDates = new HashSet<>();

                if (schedule.getSelectedDates() != null && !schedule.getSelectedDates().isBlank()) {

                        for (String date : schedule.getSelectedDates().split(",")) {

                                selectedDates.add(LocalDate.parse(date.trim()));
                        }
                }

                config.setSelectedDates(selectedDates);

                // ------------------------------------------
                // EXCLUDED DATES
                // ------------------------------------------

                Set<LocalDate> excludedDates = new HashSet<>();

                List<MatchScheduleExcludedDate> exclusions = excludedDateRepository
                                .findByMatchScheduleIdOrderByExcludedDateAsc(schedule.getId());

                for (MatchScheduleExcludedDate excluded : exclusions) {

                        excludedDates.add(excluded.getExcludedDate());
                }

                config.setExcludedDates(excludedDates);

                // ------------------------------------------
                // DAILY MATCH SETTINGS
                // ------------------------------------------

                config.setDailyStartTime(schedule.getDailyStartTime());

                config.setDailyEndTime(schedule.getDailyEndTime());

                config.setMatchDurationMinutes(schedule.getMatchDurationMinutes());

                config.setBreakBetweenMatchesMinutes(schedule.getBreakBetweenMatchesMinutes());

                config.setMinimumRestMinutes(schedule.getMinimumRestMinutes());

                // ------------------------------------------
                // FAIRNESS SETTINGS
                // ------------------------------------------

                config.setMinimumMatchesBetweenAppearances(minimumGap);

                config.setMaxMatchesPerTeamPerDay(schedule.getMaxMatchesPerTeamPerDay());

                // ------------------------------------------
                // GROUND SETTINGS
                // ------------------------------------------

                config.setNumberOfGrounds(schedule.getNumberOfGrounds());

                return config;
        }

        // ==========================================
        // 13. SERIALIZE ALLOWED DAYS
        // ==========================================

        private String serializeDays(Set<DayOfWeek> days) {

                if (days == null || days.isEmpty()) {
                        return null;
                }

                return days.stream().sorted().map(DayOfWeek::name).collect(Collectors.joining(","));
        }

        // ==========================================
        // 14. SERIALIZE SELECTED DATES
        // ==========================================

        private String serializeDates(Set<LocalDate> dates) {

                if (dates == null || dates.isEmpty()) {
                        return null;
                }

                return dates.stream().sorted().map(LocalDate::toString).collect(Collectors.joining(","));
        }


        // ==========================================
        // 15. RESOLVE SAVED AND REQUEST FIXTURE PREFERENCES
        // ==========================================

        private List<FixturePreferenceRequest> resolveFixturePreferences(
                        UUID scheduleId, List<FixturePreferenceRequest> requested) {

                List<FixturePreferenceRequest> saved =
                                fixturePreferenceService.loadGenerationPreferences(scheduleId);
                List<FixturePreferenceRequest> resolved = new ArrayList<>(saved);
                List<FixturePreferenceRequest> seen = new ArrayList<>();

                for (FixturePreferenceRequest candidate : requested) {
                        if (candidate == null || candidate.getTeam1Id() == null
                                        || candidate.getTeam2Id() == null) {
                                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                                                "Fixture preference requires both team IDs.");
                        }
                        if (seen.stream().anyMatch(previous -> samePreferencePair(previous, candidate))) {
                                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                                                "Duplicate fixture preference in generation request.");
                        }
                        seen.add(candidate);
                        var existing = saved.stream()
                                        .filter(value -> samePreferencePair(value, candidate))
                                        .findFirst();
                        if (existing.isEmpty()) {
                                resolved.add(candidate);
                        } else if (!samePreferenceDefinition(existing.get(), candidate)) {
                                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                                                "Generation preference conflicts with saved preference. "
                                                + "Update the saved preference before generating fixtures.");
                        }
                }
                return List.copyOf(resolved);
        }

        private boolean samePreferencePair(FixturePreferenceRequest first,
                        FixturePreferenceRequest second) {
                return (Objects.equals(first.getTeam1Id(), second.getTeam1Id())
                                && Objects.equals(first.getTeam2Id(), second.getTeam2Id()))
                        || (Objects.equals(first.getTeam1Id(), second.getTeam2Id())
                                && Objects.equals(first.getTeam2Id(), second.getTeam1Id()));
        }

        private boolean samePreferenceDefinition(FixturePreferenceRequest first,
                        FixturePreferenceRequest second) {
                return first.getPreferenceType() == second.getPreferenceType()
                        && Objects.equals(first.getMinimumPosition(), second.getMinimumPosition())
                        && Objects.equals(effectiveMaximum(first), effectiveMaximum(second))
                        && Objects.equals(first.getMandatory(), second.getMandatory());
        }

        private Integer effectiveMaximum(FixturePreferenceRequest preference) {
                if (preference.getPreferenceType() == FixturePreferenceType.EXACT_MATCH_POSITION
                                && preference.getMaximumPosition() == null) {
                        return preference.getMinimumPosition();
                }
                return preference.getMaximumPosition();
        }

}
