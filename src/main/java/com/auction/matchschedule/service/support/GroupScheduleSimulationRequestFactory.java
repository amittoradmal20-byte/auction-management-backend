package com.auction.matchschedule.service.support;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.auction.matchschedule.engine.SchedulingCalendarConfig;
import com.auction.matchschedule.engine.group.GroupLeaguePairingRequest;
import com.auction.matchschedule.engine.group.model.GroupPairingInput;
import com.auction.matchschedule.engine.group.model.GroupScheduleSimulationRequest;

import com.auction.matchschedule.engine.knockout.KnockoutMappingValidator;
import com.auction.matchschedule.engine.knockout.model.DynamicKnockoutBracketRequest;
import com.auction.matchschedule.engine.knockout.model.KnockoutGroupInput;
import com.auction.matchschedule.engine.knockout.model.KnockoutMappingRequest;
import com.auction.matchschedule.engine.knockout.model.KnockoutMappingResult;
import com.auction.matchschedule.engine.knockout.model.KnockoutMappingSlot;
import com.auction.matchschedule.engine.knockout.model.QualificationSlot;

import com.auction.matchschedule.entity.MatchSchedule;
import com.auction.matchschedule.entity.MatchScheduleKnockoutConfig;

import com.auction.matchschedule.enums.CompetitionFormat;
import com.auction.matchschedule.enums.KnockoutMappingStatus;
import com.auction.matchschedule.enums.KnockoutMappingTiming;
import com.auction.matchschedule.enums.KnockoutRestStage;
import com.auction.matchschedule.enums.MatchStage;
import com.auction.matchschedule.enums.PlayoffFormat;
import com.auction.matchschedule.enums.QualificationMethod;
import com.auction.matchschedule.enums.SchedulingType;

import com.auction.matchschedule.repository.MatchScheduleExcludedDateRepository;
import com.auction.matchschedule.repository.MatchScheduleKnockoutConfigRepository;
import com.auction.matchschedule.repository.MatchScheduleKnockoutMappingRepository;
import com.auction.matchschedule.repository.MatchScheduleStageRestConfigRepository;

import com.auction.matchschedule.validator.MatchScheduleConfigurationValidator;

import com.auction.tournamentgroup.entity.TournamentGroupConfiguration;
import com.auction.tournamentgroup.enums.TournamentGroupConfigurationStatus;
import com.auction.tournamentgroup.service.support.TournamentGroupServiceSupport;
import com.auction.tournamentgroup.service.support.TournamentGroupServiceSupport.ConfigurationSnapshot;
import com.auction.tournamentgroup.validator.TournamentGroupConfigurationValidator;

import com.auction.tournamentteam.entity.TournamentTeam;

/**
 * Builds a complete group schedule simulation request from
 * persisted match schedule configuration.
 *
 * This component performs no database writes.
 *
 * The caller owns the transaction and must acquire the
 * tournament write lock before loading mutable configuration
 * when generating and persisting fixtures.
 */
@Component
@Transactional(propagation = Propagation.MANDATORY)
public class GroupScheduleSimulationRequestFactory {

    // ==========================================
    // 1. DEPENDENCIES
    // ==========================================

    private final TournamentGroupServiceSupport groupSupport;

    private final TournamentGroupConfigurationValidator groupValidator;

    private final MatchScheduleConfigurationValidator scheduleValidator;

    private final MatchScheduleExcludedDateRepository excludedDateRepository;

    private final MatchScheduleKnockoutConfigRepository knockoutConfigRepository;

    private final MatchScheduleKnockoutMappingRepository knockoutMappingRepository;

    private final MatchScheduleStageRestConfigRepository stageRestConfigRepository;

    private final KnockoutMappingValidator knockoutMappingValidator;

    // ==========================================
    // 2. CONSTRUCTOR
    // ==========================================

    public GroupScheduleSimulationRequestFactory(
            TournamentGroupServiceSupport groupSupport,
            TournamentGroupConfigurationValidator groupValidator,
            MatchScheduleConfigurationValidator scheduleValidator,
            MatchScheduleExcludedDateRepository excludedDateRepository,
            MatchScheduleKnockoutConfigRepository knockoutConfigRepository,
            MatchScheduleKnockoutMappingRepository knockoutMappingRepository,
            MatchScheduleStageRestConfigRepository stageRestConfigRepository,
            KnockoutMappingValidator knockoutMappingValidator) {

        this.groupSupport = groupSupport;
        this.groupValidator = groupValidator;
        this.scheduleValidator = scheduleValidator;
        this.excludedDateRepository = excludedDateRepository;
        this.knockoutConfigRepository = knockoutConfigRepository;
        this.knockoutMappingRepository = knockoutMappingRepository;
        this.stageRestConfigRepository = stageRestConfigRepository;
        this.knockoutMappingValidator = knockoutMappingValidator;
    }

    // ==========================================
    // 3. CREATE GROUP SIMULATION REQUEST
    // ==========================================

    public GroupScheduleSimulationRequest create(
            MatchSchedule schedule,
            long randomSeed,
            int minimumGap) {

        validateSchedule(schedule, minimumGap);

        TournamentGroupConfiguration configuration =
                requireLockedGroupConfiguration(schedule);

        ConfigurationSnapshot snapshot =
                groupSupport.loadSnapshot(configuration);

        validateGroupReadiness(configuration, snapshot);

        List<GroupPairingInput> groupInputs =
                buildGroupInputs(snapshot);

        GroupLeaguePairingRequest pairingRequest =
                new GroupLeaguePairingRequest(
                        schedule.getTournament().getId(),
                        configuration.getId(),
                        configuration.getVersion(),
                        randomSeed,
                        groupInputs
                );

        SchedulingCalendarConfig calendarConfig =
                buildCalendarConfig(schedule, minimumGap);

        DynamicKnockoutBracketRequest bracketRequest =
                buildKnockoutBracketRequest(
                        schedule,
                        pairingRequest
                );

        Map<MatchStage, Integer> stageRestMinutes =
                buildStageRestConfiguration(schedule);

        return new GroupScheduleSimulationRequest(
                pairingRequest,
                calendarConfig,
                bracketRequest,
                Boolean.TRUE.equals(
                        schedule.getStageSpecificRestEnabled()),
                schedule.getLeagueToKnockoutGapMinutes(),
                stageRestMinutes
        );
    }

    // ==========================================
    // 4. VALIDATE MATCH SCHEDULE
    // ==========================================

    private void validateSchedule(
            MatchSchedule schedule,
            int minimumGap) {

        if (schedule == null || schedule.getId() == null) {

            throw new IllegalArgumentException(
                    "Persisted match schedule is required.");
        }

        if (schedule.getTournament() == null
                || schedule.getTournament().getId() == null) {

            throw conflict(
                    "Match schedule tournament is required.");
        }

        if (schedule.getCompetitionFormat()
                != CompetitionFormat.GROUP_BASED_LEAGUE) {

            throw new IllegalArgumentException(
                    "Group-Based League schedule is required.");
        }

        String leagueFormat =
                scheduleValidator.validateLeagueConfiguration(
                        schedule.getLeagueFormat(),
                        schedule.getOpponentsToSkip()
                );

        if (!"SINGLE_ROUND_ROBIN".equals(leagueFormat)) {

            throw conflict(
                    "Group-Based League requires Single Round Robin.");
        }

        PlayoffFormat playoffFormat =
                scheduleValidator.validatePlayoffConfiguration(
                        schedule.getPlayoffFormat());

        if (playoffFormat != PlayoffFormat.NONE
                && playoffFormat != PlayoffFormat.SINGLE_ELIMINATION) {

            throw conflict(
                    "Unsupported group-based playoff format.");
        }

        if (schedule.getStageSpecificRestEnabled() == null) {

            throw conflict(
                    "Stage-specific rest configuration is required.");
        }

        scheduleValidator.validateMinimumMatchGap(minimumGap);
    }

    // ==========================================
    // 5. VALIDATE LOCKED GROUP CONFIGURATION
    // ==========================================

    private TournamentGroupConfiguration requireLockedGroupConfiguration(
            MatchSchedule schedule) {

        TournamentGroupConfiguration configuration =
                schedule.getGroupConfiguration();

        if (configuration == null
                || configuration.getId() == null) {

            throw conflict(
                    "Tournament group configuration is required.");
        }

        if (configuration.getTournament() == null
                || !schedule.getTournament().getId().equals(
                        configuration.getTournament().getId())) {

            throw conflict(
                    "Group configuration belongs to another tournament.");
        }

        if (configuration.getStatus()
                != TournamentGroupConfigurationStatus.LOCKED) {

            throw conflict(
                    "Tournament group configuration must be locked.");
        }

        if (configuration.getVersion() == null
                || !Objects.equals(
                        configuration.getVersion(),
                        schedule.getGroupConfigurationVersion())) {

            throw conflict(
                    "Tournament group configuration version has changed.");
        }

        return configuration;
    }

    // ==========================================
    // 6. VALIDATE GROUP READINESS
    // ==========================================

    private void validateGroupReadiness(
            TournamentGroupConfiguration configuration,
            ConfigurationSnapshot snapshot) {

        var readiness =
                groupValidator.validateReadiness(
                        configuration,
                        snapshot.groups(),
                        snapshot.eligibleTeams(),
                        snapshot.allocations()
                );

        if (!readiness.isConfigurationValid()) {

            throw conflict(
                    "Group configuration is no longer ready: "
                            + String.join(
                                    "; ",
                                    readiness.getErrors()
                            )
            );
        }
    }

    // ==========================================
    // 7. BUILD GROUP-WISE TEAM INPUTS
    // ==========================================

    private List<GroupPairingInput> buildGroupInputs(
            ConfigurationSnapshot snapshot) {

        Map<UUID, TournamentTeam> eligibleTeams =
                new HashMap<>();

        for (TournamentTeam team : snapshot.eligibleTeams()) {

            eligibleTeams.put(team.getId(), team);
        }

        Map<UUID, List<TournamentTeam>> teamsByGroup =
                new HashMap<>();

        for (var group : snapshot.groups()) {

            teamsByGroup.put(
                    group.getId(),
                    new ArrayList<>()
            );
        }

        Set<UUID> allocatedTeamIds =
                new HashSet<>();

        for (var allocation : snapshot.allocations()) {

            UUID groupId =
                    allocation.getGroup().getId();

            UUID teamId =
                    allocation.getTournamentTeam().getId();

            List<TournamentTeam> groupTeams =
                    teamsByGroup.get(groupId);

            if (groupTeams == null) {

                throw conflict(
                        "Team allocation references an unknown group.");
            }

            TournamentTeam eligibleTeam =
                    eligibleTeams.get(teamId);

            if (eligibleTeam == null) {

                throw conflict(
                        "Inactive or ineligible tournament team: "
                                + teamId);
            }

            if (!allocatedTeamIds.add(teamId)) {

                throw conflict(
                        "Duplicate tournament team allocation: "
                                + teamId);
            }

            groupTeams.add(eligibleTeam);
        }

        if (!allocatedTeamIds.equals(eligibleTeams.keySet())) {

            throw conflict(
                    "All eligible tournament teams must be allocated.");
        }

        List<GroupPairingInput> groupInputs =
                new ArrayList<>();

        for (var group : snapshot.groups()) {

            List<TournamentTeam> groupTeams =
                    teamsByGroup.get(group.getId());

            if (groupTeams.size() < 2) {

                throw conflict(
                        "At least two teams are required in group: "
                                + group.getName());
            }

            groupInputs.add(
                    new GroupPairingInput(
                            group.getId(),
                            group.getName(),
                            group.getDisplayOrder(),
                            groupTeams
                    )
            );
        }

        return List.copyOf(groupInputs);
    }

    // ==========================================
    // 8. BUILD CALENDAR CONFIGURATION
    // ==========================================

    private SchedulingCalendarConfig buildCalendarConfig(
            MatchSchedule schedule,
            int minimumGap) {

        SchedulingCalendarConfig config =
                new SchedulingCalendarConfig();

        config.setSchedulingType(
                SchedulingType.valueOf(
                        schedule.getSchedulingType()));

        config.setStartDate(
                schedule.getStartDate());

        config.setEndDate(
                schedule.getEndDate());

        config.setAllowedDaysOfWeek(
                parseAllowedDays(
                        schedule.getAllowedDaysOfWeek()));

        config.setSelectedDates(
                parseSelectedDates(
                        schedule.getSelectedDates()));

        Set<LocalDate> excludedDates =
                new HashSet<>();

        var exclusions =
                excludedDateRepository
                        .findByMatchScheduleIdOrderByExcludedDateAsc(
                                schedule.getId());

        for (var exclusion : exclusions) {

            excludedDates.add(
                    exclusion.getExcludedDate());
        }

        config.setExcludedDates(excludedDates);

        config.setDailyStartTime(
                schedule.getDailyStartTime());

        config.setDailyEndTime(
                schedule.getDailyEndTime());

        config.setMatchDurationMinutes(
                schedule.getMatchDurationMinutes());

        config.setBreakBetweenMatchesMinutes(
                schedule.getBreakBetweenMatchesMinutes());

        config.setMinimumRestMinutes(
                schedule.getMinimumRestMinutes());

        config.setMinimumMatchesBetweenAppearances(
                minimumGap);

        config.setMaxMatchesPerTeamPerDay(
                schedule.getMaxMatchesPerTeamPerDay());

        config.setNumberOfGrounds(
                schedule.getNumberOfGrounds());

        return config;
    }

    // ==========================================
    // 9. PARSE ALLOWED PLAYING DAYS
    // ==========================================

    private Set<DayOfWeek> parseAllowedDays(
            String serializedDays) {

        Set<DayOfWeek> days =
                new HashSet<>();

        if (serializedDays == null
                || serializedDays.isBlank()) {

            return days;
        }

        for (String day : serializedDays.split(",")) {

            days.add(
                    DayOfWeek.valueOf(day.trim()));
        }

        return days;
    }

    // ==========================================
    // 10. PARSE SELECTED PLAYING DATES
    // ==========================================

    private Set<LocalDate> parseSelectedDates(
            String serializedDates) {

        Set<LocalDate> dates =
                new HashSet<>();

        if (serializedDates == null
                || serializedDates.isBlank()) {

            return dates;
        }

        for (String date : serializedDates.split(",")) {

            dates.add(
                    LocalDate.parse(date.trim()));
        }

        return dates;
    }

    // ==========================================
    // 11. BUILD KNOCKOUT BRACKET REQUEST
    // ==========================================

    private DynamicKnockoutBracketRequest buildKnockoutBracketRequest(
            MatchSchedule schedule,
            GroupLeaguePairingRequest pairingRequest) {

        PlayoffFormat playoffFormat =
                scheduleValidator.validatePlayoffConfiguration(
                        schedule.getPlayoffFormat());

        var storedConfig =
                knockoutConfigRepository.findByMatchSchedule_Id(
                        schedule.getId());

        if (playoffFormat == PlayoffFormat.NONE) {

            if (storedConfig.isPresent()
                    || schedule.getQualificationMethod() != null
                    || schedule.getQualifiersPerGroup() != null
                    || !Integer.valueOf(0).equals(
                            schedule.getQualifyingTeamCount())) {

                throw conflict(
                        "Unexpected knockout configuration for league-only schedule.");
            }

            return null;
        }

        if (schedule.getQualificationMethod()
                != QualificationMethod.FIXED_PER_GROUP) {

            throw conflict(
                    "FIXED_PER_GROUP qualification is required.");
        }

        Integer qualifiersPerGroup =
                schedule.getQualifiersPerGroup();

        if (qualifiersPerGroup == null
                || qualifiersPerGroup < 1) {

            throw conflict(
                    "Qualifiers per group must be positive.");
        }

        MatchScheduleKnockoutConfig knockoutConfig =
                storedConfig.orElseThrow(
                        () -> conflict(
                                "Knockout configuration is required."));

        if (knockoutConfig.getMappingMethod() == null
                || knockoutConfig.getMappingTiming() == null
                || knockoutConfig.getMappingStatus() == null
                || knockoutConfig.getAvoidSameGroupInFirstRound() == null) {

            throw conflict(
                    "Knockout mapping configuration is incomplete.");
        }

        List<KnockoutGroupInput> knockoutGroups =
                pairingRequest.groups()
                        .stream()
                        .map(group -> new KnockoutGroupInput(
                                group.groupId(),
                                group.groupName(),
                                group.displayOrder(),
                                group.totalTeams()
                        ))
                        .toList();

        KnockoutMappingRequest mappingRequest =
                new KnockoutMappingRequest(
                        pairingRequest.tournamentId(),
                        pairingRequest.groupConfigurationId(),
                        pairingRequest.groupConfigurationVersion(),
                        knockoutGroups,
                        qualifiersPerGroup,
                        knockoutConfig.getAvoidSameGroupInFirstRound()
                );

        if (!Objects.equals(
                schedule.getQualifyingTeamCount(),
                mappingRequest.totalQualifiers())) {

            throw conflict(
                    "Configured qualifying team count does not match group qualification.");
        }

        scheduleValidator.validatePlayoffTeamCount(
                playoffFormat,
                pairingRequest.totalTeams(),
                mappingRequest.totalQualifiers()
        );

        KnockoutMappingResult confirmedMapping =
                resolveConfirmedMapping(
                        knockoutConfig,
                        mappingRequest
                );

        return new DynamicKnockoutBracketRequest(
                mappingRequest,
                confirmedMapping
        );
    }

    // ==========================================
    // 12. RESOLVE CONFIRMED OR DEFERRED MAPPING
    // ==========================================

    private KnockoutMappingResult resolveConfirmedMapping(
            MatchScheduleKnockoutConfig knockoutConfig,
            KnockoutMappingRequest mappingRequest) {

        if (knockoutConfig.getMappingStatus()
                == KnockoutMappingStatus.LOCKED) {

            return loadConfirmedMapping(
                    knockoutConfig,
                    mappingRequest
            );
        }

        if (knockoutConfig.getMappingTiming()
                == KnockoutMappingTiming.BEFORE_LEAGUE) {

            throw conflict(
                    "Knockout mapping must be confirmed before fixture generation.");
        }

        if (knockoutConfig.getMappingTiming()
                == KnockoutMappingTiming.AFTER_LEAGUE) {

            // Mapping is intentionally deferred.
            // Knockout fixture slots can be generated without
            // confirmed first-round participants.

            return null;
        }

        throw conflict(
                "Unsupported knockout mapping timing.");
    }

    // ==========================================
    // 13. LOAD AND VALIDATE CONFIRMED MAPPING
    // ==========================================

    private KnockoutMappingResult loadConfirmedMapping(
            MatchScheduleKnockoutConfig knockoutConfig,
            KnockoutMappingRequest mappingRequest) {

        var rows =
                knockoutMappingRepository
                        .findByKnockoutConfig_IdOrderByBracketMatchNumberAscParticipantSideAsc(
                                knockoutConfig.getId());

        List<KnockoutMappingSlot> mappings =
                new ArrayList<>();

        try {

            for (var row : rows) {

                mappings.add(
                        new KnockoutMappingSlot(
                                row.getBracketMatchNumber(),
                                row.getParticipantSide(),
                                new QualificationSlot(
                                        row.getGroup().getId(),
                                        row.getGroup().getName(),
                                        row.getQualificationRank()
                                )
                        )
                );
            }

            return knockoutMappingValidator.validate(
                    mappingRequest,
                    knockoutConfig.getMappingMethod(),
                    knockoutConfig.getRandomSeed(),
                    mappings
            );

        } catch (IllegalArgumentException ex) {

            throw conflict(
                    "Stored knockout mapping is invalid: "
                            + ex.getMessage());
        }
    }

    // ==========================================
    // 14. BUILD STAGE-SPECIFIC REST CONFIGURATION
    // ==========================================

    private Map<MatchStage, Integer> buildStageRestConfiguration(
            MatchSchedule schedule) {

        Map<MatchStage, Integer> restMinutes =
                new EnumMap<>(MatchStage.class);

        var rules =
                stageRestConfigRepository.findByMatchSchedule_Id(
                        schedule.getId());

        for (var rule : rules) {

            if (rule.getMatchStage() == null
                    || rule.getMinimumRestMinutes() == null
                    || rule.getMinimumRestMinutes() < 0) {

                throw conflict(
                        "Invalid stored stage rest configuration.");
            }

            MatchStage stage =
                    convertRestStage(rule.getMatchStage());

            if (restMinutes.putIfAbsent(
                    stage,
                    rule.getMinimumRestMinutes()) != null) {

                throw conflict(
                        "Duplicate stage rest configuration: "
                                + stage);
            }
        }

        return Map.copyOf(restMinutes);
    }

    // ==========================================
    // 15. CONVERT PERSISTED REST STAGE
    // ==========================================

    private MatchStage convertRestStage(
            KnockoutRestStage stage) {

        return switch (stage) {

            case ROUND_OF_32 ->
                    MatchStage.ROUND_OF_32;

            case ROUND_OF_16 ->
                    MatchStage.ROUND_OF_16;

            case QUARTERFINAL ->
                    MatchStage.QUARTERFINAL;

            case SEMIFINAL ->
                    MatchStage.SEMIFINAL;

            case FINAL ->
                    MatchStage.FINAL;

            default ->
                    throw conflict(
                            "Unsupported group knockout rest stage: "
                                    + stage);
        };
    }

    // ==========================================
    // 16. CONFLICT EXCEPTION
    // ==========================================

    private ResponseStatusException conflict(
            String message) {

        return new ResponseStatusException(
                HttpStatus.CONFLICT,
                message
        );
    }
}