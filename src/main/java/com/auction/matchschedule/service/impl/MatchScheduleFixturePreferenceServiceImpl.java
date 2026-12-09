
package com.auction.matchschedule.service.impl;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.auction.matchschedule.dto.request.FixturePreferenceRequest;
import com.auction.matchschedule.dto.response.FixturePreferenceResponse;

import com.auction.matchschedule.engine.group.FixturePreferenceValidator;
import com.auction.matchschedule.engine.group.GroupLeaguePairingEngine;
import com.auction.matchschedule.engine.group.GroupLeaguePairingRequest;
import com.auction.matchschedule.engine.group.model.FixturePositionPreference;
import com.auction.matchschedule.engine.group.model.GroupLeaguePairing;
import com.auction.matchschedule.engine.group.model.GroupPairingInput;

import com.auction.matchschedule.entity.MatchSchedule;
import com.auction.matchschedule.entity.MatchScheduleFixturePreference;

import com.auction.matchschedule.enums.CompetitionFormat;
import com.auction.matchschedule.enums.MatchScheduleStatus;

import com.auction.matchschedule.repository.MatchScheduleRepository;
import com.auction.matchschedule.repository.MatchScheduleFixtureRepository;
import com.auction.matchschedule.repository.MatchScheduleFixturePreferenceRepository;

import com.auction.matchschedule.service.MatchScheduleFixturePreferenceService;

import com.auction.tournamentgroup.entity.TournamentGroupConfiguration;
import com.auction.tournamentgroup.enums.TournamentGroupConfigurationStatus;
import com.auction.tournamentgroup.repository.TournamentGroupTeamRepository;
import com.auction.tournamentgroup.service.support.TournamentGroupServiceSupport;
import com.auction.tournamentgroup.service.support.TournamentGroupServiceSupport.ConfigurationSnapshot;
import com.auction.tournamentgroup.validator.TournamentGroupConfigurationValidator;

import com.auction.tournamentteam.entity.TournamentTeam;

@Service
@Transactional(readOnly = true)
public class MatchScheduleFixturePreferenceServiceImpl
        implements MatchScheduleFixturePreferenceService {

    // ==========================================
    // 1. DEPENDENCIES
    // ==========================================

    private final MatchScheduleRepository scheduleRepository;

    private final MatchScheduleFixtureRepository fixtureRepository;

    private final MatchScheduleFixturePreferenceRepository
            preferenceRepository;

    private final TournamentGroupTeamRepository allocationRepository;

    private final TournamentGroupServiceSupport groupSupport;

    private final TournamentGroupConfigurationValidator groupValidator;

    private final GroupLeaguePairingEngine pairingEngine;

    private final FixturePreferenceValidator preferenceValidator;

    // ==========================================
    // 2. CONSTRUCTOR
    // ==========================================

    public MatchScheduleFixturePreferenceServiceImpl(
            MatchScheduleRepository scheduleRepository,
            MatchScheduleFixtureRepository fixtureRepository,
            MatchScheduleFixturePreferenceRepository preferenceRepository,
            TournamentGroupTeamRepository allocationRepository,
            TournamentGroupServiceSupport groupSupport,
            TournamentGroupConfigurationValidator groupValidator,
            GroupLeaguePairingEngine pairingEngine,
            FixturePreferenceValidator preferenceValidator) {

        this.scheduleRepository = scheduleRepository;
        this.fixtureRepository = fixtureRepository;
        this.preferenceRepository = preferenceRepository;
        this.allocationRepository = allocationRepository;
        this.groupSupport = groupSupport;
        this.groupValidator = groupValidator;
        this.pairingEngine = pairingEngine;
        this.preferenceValidator = preferenceValidator;
    }

    // ==========================================
    // 3. CREATE FIXTURE PREFERENCE
    // ==========================================

    @Override
    @Transactional
    public FixturePreferenceResponse createPreference(
            UUID scheduleId,
            FixturePreferenceRequest request) {

        MatchSchedule schedule =
                requireScheduleForUpdate(scheduleId);

        validateEditableSchedule(schedule);

        List<GroupLeaguePairing> pairings =
                generateLeaguePairings(schedule);

        FixturePositionPreference normalized =
                validateCandidate(
                        scheduleId,
                        null,
                        request,
                        pairings
                );

        MatchScheduleFixturePreference preference =
                new MatchScheduleFixturePreference();

        preference.setMatchSchedule(schedule);

        applyPreference(
                preference,
                request,
                normalized,
                pairings
        );

        return toResponse(
                preferenceRepository.saveAndFlush(preference)
        );
    }

    // ==========================================
    // 4. UPDATE FIXTURE PREFERENCE
    // ==========================================

    @Override
    @Transactional
    public FixturePreferenceResponse updatePreference(
            UUID scheduleId,
            UUID preferenceId,
            FixturePreferenceRequest request) {

        MatchSchedule schedule =
                requireScheduleForUpdate(scheduleId);

        validateEditableSchedule(schedule);

        MatchScheduleFixturePreference preference =
                requirePreference(scheduleId, preferenceId);

        List<GroupLeaguePairing> pairings =
                generateLeaguePairings(schedule);

        FixturePositionPreference normalized =
                validateCandidate(
                        scheduleId,
                        preferenceId,
                        request,
                        pairings
                );

        applyPreference(
                preference,
                request,
                normalized,
                pairings
        );

        return toResponse(
                preferenceRepository.saveAndFlush(preference)
        );
    }

    // ==========================================
    // 5. GET FIXTURE PREFERENCE
    // ==========================================

    @Override
    public FixturePreferenceResponse getPreference(
            UUID scheduleId,
            UUID preferenceId) {

        requireSchedule(scheduleId);

        return toResponse(
                requirePreference(scheduleId, preferenceId)
        );
    }

    // ==========================================
    // 6. GET ALL FIXTURE PREFERENCES
    // ==========================================

    @Override
    public List<FixturePreferenceResponse> getPreferences(
            UUID scheduleId) {

        requireSchedule(scheduleId);

        return preferenceRepository
                .findByMatchSchedule_IdOrderByCreatedAtAscIdAsc(
                        scheduleId
                )
                .stream()
                .map(this::toResponse)
                .toList();
    }

    // ==========================================
    // 7. DELETE FIXTURE PREFERENCE
    // ==========================================

    @Override
    @Transactional
    public void deletePreference(
            UUID scheduleId,
            UUID preferenceId) {

        MatchSchedule schedule =
                requireScheduleForUpdate(scheduleId);

        validateEditableSchedule(schedule);

        MatchScheduleFixturePreference preference =
                requirePreference(scheduleId, preferenceId);

        preferenceRepository.delete(preference);

        preferenceRepository.flush();
    }

    // ==========================================
    // 8. LOAD SAVED GENERATION PREFERENCES
    // ==========================================

    @Override
    public List<FixturePreferenceRequest> loadGenerationPreferences(
            UUID scheduleId) {

        MatchSchedule schedule =
                requireSchedule(scheduleId);

        List<FixturePreferenceRequest> preferences =
                preferenceRepository
                        .findByMatchSchedule_IdOrderByCreatedAtAscIdAsc(
                                scheduleId
                        )
                        .stream()
                        .map(this::toRequest)
                        .toList();

        if (!preferences.isEmpty()
                && schedule.getCompetitionFormat()
                        != CompetitionFormat.GROUP_BASED_LEAGUE) {

            throw conflict(
                    "Standard league schedule contains "
                    + "unexpected fixture preferences."
            );
        }

        return preferences;
    }

    // ==========================================
    // 9. REQUIRE MATCH SCHEDULE
    // ==========================================

    private MatchSchedule requireSchedule(UUID scheduleId) {

        return scheduleRepository.findById(scheduleId)
                .orElseThrow(
                        () -> notFound(
                                "Match schedule not found: "
                                + scheduleId
                        )
                );
    }

    // ==========================================
    // 10. TOURNAMENT-FIRST WRITE LOCKING
    // ==========================================

    private MatchSchedule requireScheduleForUpdate(
            UUID scheduleId) {

        UUID tournamentId =
                scheduleRepository
                        .findTournamentIdByScheduleId(scheduleId)
                        .orElseThrow(
                                () -> notFound(
                                        "Match schedule not found: "
                                        + scheduleId
                                )
                        );

        // Acquire the same tournament write lock used
        // by schedule generation and group management.

        groupSupport.requireTournamentForUpdate(tournamentId);

        // Load mutable schedule only after locking.

        MatchSchedule schedule =
                requireSchedule(scheduleId);

        if (!tournamentId.equals(
                schedule.getTournament().getId())) {

            throw conflict(
                    "Match schedule tournament has changed."
            );
        }

        return schedule;
    }

    // ==========================================
    // 11. REQUIRE SCOPED FIXTURE PREFERENCE
    // ==========================================

    private MatchScheduleFixturePreference requirePreference(
            UUID scheduleId,
            UUID preferenceId) {

        return preferenceRepository
                .findByIdAndMatchSchedule_Id(
                        preferenceId,
                        scheduleId
                )
                .orElseThrow(
                        () -> notFound(
                                "Fixture preference not found: "
                                + preferenceId
                        )
                );
    }

    // ==========================================
    // 12. VALIDATE EDITABLE SCHEDULE
    // ==========================================

    private void validateEditableSchedule(
            MatchSchedule schedule) {

        if (schedule.getCompetitionFormat()
                != CompetitionFormat.GROUP_BASED_LEAGUE) {

            throw badRequest(
                    "Fixture preferences are supported "
                    + "only for group-based league schedules."
            );
        }

        if (schedule.getStatus()
                != MatchScheduleStatus.DRAFT) {

            throw conflict(
                    "Fixture preferences can be modified "
                    + "only for DRAFT schedules."
            );
        }

        if (fixtureRepository.countByMatchScheduleId(
                schedule.getId()) > 0) {

            throw conflict(
                    "Fixture preferences cannot be modified "
                    + "after fixtures have been generated."
            );
        }
    }

    // ==========================================
    // 13. VALIDATE GROUP CONFIGURATION
    // ==========================================

    private TournamentGroupConfiguration requireGroupConfiguration(
            MatchSchedule schedule) {

        TournamentGroupConfiguration configuration =
                schedule.getGroupConfiguration();

        if (configuration == null
                || configuration.getId() == null) {

            throw conflict(
                    "Tournament group configuration is required."
            );
        }

        if (!schedule.getTournament().getId().equals(
                configuration.getTournament().getId())) {

            throw conflict(
                    "Group configuration belongs "
                    + "to another tournament."
            );
        }

        if (configuration.getStatus()
                != TournamentGroupConfigurationStatus.LOCKED) {

            throw conflict(
                    "Tournament group configuration must be locked."
            );
        }

        if (configuration.getVersion() == null
                || !Objects.equals(
                        configuration.getVersion(),
                        schedule.getGroupConfigurationVersion())) {

            throw conflict(
                    "Tournament group configuration version "
                    + "has changed."
            );
        }

        if (!"SINGLE_ROUND_ROBIN".equals(
                schedule.getLeagueFormat())) {

            throw conflict(
                    "Group fixture preferences require "
                    + "Single Round Robin league format."
            );
        }

        if (!Integer.valueOf(0).equals(
                schedule.getOpponentsToSkip())) {

            throw conflict(
                    "Group fixture preferences do not support "
                    + "skipped league opponents."
            );
        }

        return configuration;
    }

    // ==========================================
    // 14. GENERATE VALID LEAGUE PAIRINGS
    // ==========================================

    private List<GroupLeaguePairing> generateLeaguePairings(
            MatchSchedule schedule) {

        TournamentGroupConfiguration configuration =
                requireGroupConfiguration(schedule);

        ConfigurationSnapshot snapshot =
                groupSupport.loadSnapshot(configuration);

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
                    + String.join("; ", readiness.getErrors())
            );
        }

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

        for (var allocation : snapshot.allocations()) {

            UUID groupId =
                    allocation.getGroup().getId();

            UUID teamId =
                    allocation.getTournamentTeam().getId();

            TournamentTeam team =
                    eligibleTeams.get(teamId);

            List<TournamentTeam> groupTeams =
                    teamsByGroup.get(groupId);

            if (team == null || groupTeams == null) {

                throw conflict(
                        "Invalid tournament group allocation."
                );
            }

            groupTeams.add(team);
        }

        List<GroupPairingInput> groupInputs =
                new ArrayList<>();

        for (var group : snapshot.groups()) {

            groupInputs.add(
                    new GroupPairingInput(
                            group.getId(),
                            group.getName(),
                            group.getDisplayOrder(),
                            teamsByGroup.get(group.getId())
                    )
            );
        }

        // No calendar simulation or knockout mapping
        // confirmation is required for this operation.

        GroupLeaguePairingRequest pairingRequest =
                new GroupLeaguePairingRequest(
                        schedule.getTournament().getId(),
                        configuration.getId(),
                        configuration.getVersion(),
                        schedule.getRandomSeed(),
                        groupInputs
                );

        return pairingEngine
                .generate(pairingRequest)
                .pairings();
    }

    // ==========================================
    // 15. VALIDATE CANDIDATE PREFERENCE
    // ==========================================

    private FixturePositionPreference validateCandidate(
            UUID scheduleId,
            UUID excludedPreferenceId,
            FixturePreferenceRequest request,
            List<GroupLeaguePairing> pairings) {

        if (request == null) {

            throw badRequest(
                    "Fixture preference request is required."
            );
        }

        List<FixturePreferenceRequest> allRequests =
                new ArrayList<>();

        var existingPreferences =
                preferenceRepository
                        .findByMatchSchedule_IdOrderByCreatedAtAscIdAsc(
                                scheduleId
                        );

        for (var existing : existingPreferences) {

            if (!Objects.equals(
                    existing.getId(),
                    excludedPreferenceId)) {

                allRequests.add(toRequest(existing));
            }
        }

        // Append the candidate so the final normalized
        // preference represents the create/update request.

        allRequests.add(request);

        try {

            List<FixturePositionPreference> validated =
                    preferenceValidator.validate(
                            allRequests,
                            pairings
                    );

            return validated.getLast();

        } catch (IllegalArgumentException ex) {

            throw badRequest(ex.getMessage());
        }
    }

    // ==========================================
    // 16. APPLY NORMALIZED PREFERENCE
    // ==========================================

    private void applyPreference(
            MatchScheduleFixturePreference preference,
            FixturePreferenceRequest request,
            FixturePositionPreference normalized,
            List<GroupLeaguePairing> pairings) {

        GroupLeaguePairing pairing =
                pairings.stream()
                        .filter(
                                candidate -> normalized.matches(
                                        candidate.homeTeamId(),
                                        candidate.awayTeamId()
                                )
                        )
                        .findFirst()
                        .orElseThrow(
                                () -> conflict(
                                        "Validated league pairing not found."
                                )
                        );

        // Persist the canonical unordered team pair.

        boolean homeIsTeam1 =
                normalized.team1Id().equals(
                        pairing.homeTeamId()
                );

        preference.setTeam1(
                homeIsTeam1
                        ? pairing.homeTeam()
                        : pairing.awayTeam()
        );

        preference.setTeam2(
                homeIsTeam1
                        ? pairing.awayTeam()
                        : pairing.homeTeam()
        );

        preference.setPreferenceType(
                request.getPreferenceType()
        );

        preference.setMinimumPosition(
                normalized.minimumPosition()
        );

        preference.setMaximumPosition(
                normalized.maximumPosition()
        );

        preference.setMandatory(
                normalized.mandatory()
        );
    }

    // ==========================================
    // 17. MAP ENTITY TO GENERATION REQUEST
    // ==========================================

    private FixturePreferenceRequest toRequest(
            MatchScheduleFixturePreference preference) {

        FixturePreferenceRequest request =
                new FixturePreferenceRequest();

        request.setTeam1Id(
                preference.getTeam1().getId()
        );

        request.setTeam2Id(
                preference.getTeam2().getId()
        );

        request.setPreferenceType(
                preference.getPreferenceType()
        );

        request.setMinimumPosition(
                preference.getMinimumPosition()
        );

        request.setMaximumPosition(
                preference.getMaximumPosition()
        );

        request.setMandatory(
                preference.getMandatory()
        );

        return request;
    }

    // ==========================================
    // 18. MAP ENTITY TO RESPONSE
    // ==========================================

    private FixturePreferenceResponse toResponse(
            MatchScheduleFixturePreference preference) {

        MatchSchedule schedule =
                preference.getMatchSchedule();

        TournamentTeam team1 =
                preference.getTeam1();

        TournamentTeam team2 =
                preference.getTeam2();

        TournamentGroupConfiguration configuration =
                schedule.getGroupConfiguration();

        if (configuration == null) {

            throw conflict(
                    "Fixture preference group configuration "
                    + "is missing."
            );
        }

        var allocation1 =
                allocationRepository
                        .findByConfiguration_IdAndTournamentTeam_Id(
                                configuration.getId(),
                                team1.getId()
                        )
                        .orElseThrow(
                                () -> conflict(
                                        "First team group allocation not found."
                                )
                        );

        var allocation2 =
                allocationRepository
                        .findByConfiguration_IdAndTournamentTeam_Id(
                                configuration.getId(),
                                team2.getId()
                        )
                        .orElseThrow(
                                () -> conflict(
                                        "Second team group allocation not found."
                                )
                        );

        if (!allocation1.getGroup().getId().equals(
                allocation2.getGroup().getId())) {

            throw conflict(
                    "Fixture preference teams no longer "
                    + "belong to the same group."
            );
        }

        var group = allocation1.getGroup();

        FixturePreferenceResponse response =
                new FixturePreferenceResponse();

        response.setId(preference.getId());

        response.setMatchScheduleId(schedule.getId());

        response.setGroupId(group.getId());

        response.setGroupName(group.getName());

        response.setTeam1Id(team1.getId());

        response.setTeam1Name(
                team1.getTeam().getName()
        );

        response.setTeam1ShortName(
                team1.getTeam().getShortName()
        );

        response.setTeam2Id(team2.getId());

        response.setTeam2Name(
                team2.getTeam().getName()
        );

        response.setTeam2ShortName(
                team2.getTeam().getShortName()
        );

        response.setPreferenceType(
                preference.getPreferenceType()
        );

        response.setMinimumPosition(
                preference.getMinimumPosition()
        );

        response.setMaximumPosition(
                preference.getMaximumPosition()
        );

        response.setMandatory(
                preference.getMandatory()
        );

        response.setCreatedAt(
                preference.getCreatedAt()
        );

        response.setUpdatedAt(
                preference.getUpdatedAt()
        );

        return response;
    }

    // ==========================================
    // 19. EXCEPTION HELPERS
    // ==========================================

    private ResponseStatusException badRequest(
            String message) {

        return new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                message
        );
    }

    private ResponseStatusException notFound(
            String message) {

        return new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                message
        );
    }

    private ResponseStatusException conflict(
            String message) {

        return new ResponseStatusException(
                HttpStatus.CONFLICT,
                message
        );
    }
}