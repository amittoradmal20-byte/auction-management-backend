package com.auction.matchschedule.service.support;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.auction.matchschedule.engine.group.GroupScheduleSimulationValidator;
import com.auction.matchschedule.engine.group.model.GroupScheduleSimulationResult;
import com.auction.matchschedule.engine.group.model.AllocatedGroupFixture;

import com.auction.matchschedule.engine.knockout.model.DynamicKnockoutMatch;
import com.auction.matchschedule.engine.knockout.model.KnockoutParticipantSource;

import com.auction.matchschedule.engine.MatchTimeSlotGenerator.MatchTimeSlot;

import com.auction.matchschedule.entity.MatchSchedule;
import com.auction.matchschedule.entity.MatchScheduleFixture;
import com.auction.matchschedule.entity.MatchScheduleTeamDraw;

import com.auction.matchschedule.enums.MatchFixtureStatus;
import com.auction.matchschedule.enums.CompetitionFormat;
import com.auction.matchschedule.enums.MatchStage;
import com.auction.matchschedule.enums.ParticipantSourceType;

import com.auction.matchschedule.repository.MatchScheduleFixtureRepository;
import com.auction.matchschedule.repository.MatchScheduleTeamDrawRepository;

import com.auction.tournamentgroup.entity.TournamentGroup;
import com.auction.tournamentgroup.enums.TournamentGroupConfigurationStatus;

import com.auction.tournamentteam.entity.TournamentTeam;

import jakarta.persistence.EntityManager;

/**
 * Persists validated group-based match schedule fixtures.
 *
 * Responsibilities:
 *
 * 1. Validate schedule and simulation identity.
 * 2. Persist randomized team draws.
 * 3. Persist group league fixtures.
 * 4. Persist dynamic knockout fixtures.
 * 5. Resolve structured participant sources.
 * 6. Maintain global match numbering.
 *
 * The caller owns the transaction, tournament locking,
 * regeneration cleanup and schedule status transitions.
 */
@Service
@Transactional(propagation = Propagation.MANDATORY)
public class GroupScheduleFixturePersistenceService {

    // ==========================================
    // 1. LOGGER
    // ==========================================

    private static final Logger log =
            LoggerFactory.getLogger(
                    GroupScheduleFixturePersistenceService.class
            );

    // ==========================================
    // 2. DEPENDENCIES
    // ==========================================

    private final MatchScheduleFixtureRepository
            fixtureRepository;

    private final MatchScheduleTeamDrawRepository
            teamDrawRepository;

    private final GroupScheduleSimulationValidator
            simulationValidator;

    private final EntityManager entityManager;

    // ==========================================
    // 3. CONSTRUCTOR
    // ==========================================

    public GroupScheduleFixturePersistenceService(
            MatchScheduleFixtureRepository fixtureRepository,
            MatchScheduleTeamDrawRepository teamDrawRepository,
            GroupScheduleSimulationValidator simulationValidator,
            EntityManager entityManager) {

        this.fixtureRepository =
                Objects.requireNonNull(fixtureRepository);

        this.teamDrawRepository =
                Objects.requireNonNull(teamDrawRepository);

        this.simulationValidator =
                Objects.requireNonNull(simulationValidator);

        this.entityManager =
                Objects.requireNonNull(entityManager);
    }

    // ==========================================
    // 4. PERSIST COMPLETE GROUP SCHEDULE
    // ==========================================

    public GroupFixturePersistenceResult persist(
            MatchSchedule schedule,
            GroupScheduleSimulationResult simulationResult) {

        validateSchedule(
                schedule,
                simulationResult
        );

        simulationValidator.validate(simulationResult);

        validateExistingData(schedule.getId());

        log.info(
                "Starting group fixture persistence. "
                        + "Schedule ID: {}, League matches: {}, "
                        + "Knockout matches: {}",
                schedule.getId(),
                simulationResult.totalLeagueMatches(),
                simulationResult.totalKnockoutMatches()
        );

        // ==========================================
        // STEP 1: LOAD GROUP REFERENCES
        // ==========================================

        Map<UUID, TournamentGroup> groupsById =
                buildGroupReferences(
                        simulationResult
                );

        // ==========================================
        // STEP 2: LOAD TEAM REFERENCES
        // ==========================================

        Map<UUID, TournamentTeam> teamsById =
                buildTeamReferences(
                        simulationResult
                );

        // ==========================================
        // STEP 3: BUILD RANDOMIZED TEAM DRAWS
        // ==========================================

        List<MatchScheduleTeamDraw> teamDraws =
                buildTeamDraws(
                        schedule,
                        simulationResult,
                        teamsById
                );

        // ==========================================
        // STEP 4: BUILD GROUP LEAGUE FIXTURES
        // ==========================================

        List<MatchScheduleFixture> leagueFixtures =
                buildLeagueFixtures(
                        schedule,
                        simulationResult,
                        groupsById,
                        teamsById
                );

        // ==========================================
        // STEP 5: SAVE TEAM DRAWS
        // ==========================================

        List<MatchScheduleTeamDraw> savedTeamDraws =
                teamDrawRepository.saveAll(teamDraws);

        // ==========================================
        // STEP 6: SAVE GROUP LEAGUE FIXTURES
        // ==========================================

        List<MatchScheduleFixture> savedLeagueFixtures =
                fixtureRepository.saveAll(
                        leagueFixtures
                );

        // ==========================================
        // STEP 7: SAVE KNOCKOUT FIXTURES
        // ==========================================

        List<MatchScheduleFixture> savedKnockoutFixtures =
                persistKnockoutFixtures(
                        schedule,
                        simulationResult,
                        groupsById
                );

        // ==========================================
        // STEP 8: FLUSH PERSISTED DATA
        // ==========================================

        teamDrawRepository.flush();

        fixtureRepository.flush();

        // ==========================================
        // STEP 9: BUILD PERSISTENCE RESULT
        // ==========================================

        List<MatchScheduleFixture> allFixtures =
                new ArrayList<>();

        allFixtures.addAll(savedLeagueFixtures);

        allFixtures.addAll(savedKnockoutFixtures);

        allFixtures.sort(
                Comparator.comparingInt(
                        MatchScheduleFixture::getMatchNumber
                )
        );

        validatePersistedFixtures(
                simulationResult,
                savedTeamDraws,
                allFixtures
        );

        log.info(
                "Group fixture persistence completed. "
                        + "Schedule ID: {}, Teams: {}, "
                        + "League matches: {}, Knockout matches: {}, "
                        + "Total matches: {}",
                schedule.getId(),
                savedTeamDraws.size(),
                savedLeagueFixtures.size(),
                savedKnockoutFixtures.size(),
                allFixtures.size()
        );

        return new GroupFixturePersistenceResult(
                savedTeamDraws,
                allFixtures,
                savedLeagueFixtures.size(),
                savedKnockoutFixtures.size()
        );
    }

    // ==========================================
    // 5. VALIDATE SCHEDULE AND SIMULATION
    // ==========================================

    private void validateSchedule(
            MatchSchedule schedule,
            GroupScheduleSimulationResult result) {

        if (schedule == null
                || schedule.getId() == null
                || result == null) {

            throw new IllegalArgumentException(
                    "Persisted schedule and simulation "
                            + "result are required."
            );
        }

        if (!entityManager.contains(schedule)) {

            throw new IllegalArgumentException(
                    "Match schedule must be managed "
                            + "by the current transaction."
            );
        }

        if (schedule.getCompetitionFormat()
                != CompetitionFormat.GROUP_BASED_LEAGUE) {

            throw new IllegalArgumentException(
                    "Group-Based League schedule is required."
            );
        }

        var pairingRequest =
                result.request().pairingRequest();

        if (schedule.getTournament() == null
                || !Objects.equals(
                        schedule.getTournament().getId(),
                        pairingRequest.tournamentId())) {

            throw new IllegalStateException(
                    "Simulation tournament mismatch."
            );
        }

        var configuration =
                schedule.getGroupConfiguration();

        if (configuration == null
                || !Objects.equals(
                        configuration.getId(),
                        pairingRequest.groupConfigurationId())) {

            throw new IllegalStateException(
                    "Simulation group configuration mismatch."
            );
        }

        if (configuration.getStatus()
                != TournamentGroupConfigurationStatus.LOCKED) {

            throw new IllegalStateException(
                    "Group configuration must be locked."
            );
        }

        if (!Objects.equals(
                configuration.getVersion(),
                pairingRequest.groupConfigurationVersion())
                || !Objects.equals(
                        schedule.getGroupConfigurationVersion(),
                        pairingRequest.groupConfigurationVersion())) {

            throw new IllegalStateException(
                    "Simulation group configuration version mismatch."
            );
        }
    }

    // ==========================================
    // 6. VALIDATE EXISTING GENERATED DATA
    // ==========================================

    private void validateExistingData(
            UUID scheduleId) {

        long existingFixtures =
                fixtureRepository.countByMatchScheduleId(
                        scheduleId
                );

        long existingTeamDraws =
                teamDrawRepository.countByMatchScheduleId(
                        scheduleId
                );

        if (existingFixtures > 0
                || existingTeamDraws > 0) {

            throw new IllegalStateException(
                    "Existing generated schedule data must "
                            + "be removed before persistence."
            );
        }
    }

    // ==========================================
    // 7. BUILD GROUP REFERENCES
    // ==========================================

    private Map<UUID, TournamentGroup> buildGroupReferences(
            GroupScheduleSimulationResult result) {

        Map<UUID, TournamentGroup> groupsById =
                new HashMap<>();

        for (var group :
                result.pairingResult().randomizedGroups()) {

            TournamentGroup groupReference =
                    entityManager.getReference(
                            TournamentGroup.class,
                            group.groupId()
                    );

            if (groupsById.putIfAbsent(
                    group.groupId(),
                    groupReference) != null) {

                throw new IllegalStateException(
                        "Duplicate tournament group reference."
                );
            }
        }

        return groupsById;
    }

    // ==========================================
    // 8. BUILD TEAM REFERENCES
    // ==========================================

    private Map<UUID, TournamentTeam> buildTeamReferences(
            GroupScheduleSimulationResult result) {

        Map<UUID, TournamentTeam> teamsById =
                new HashMap<>();

        for (var group :
                result.pairingResult().randomizedGroups()) {

            for (TournamentTeam team : group.teams()) {

                TournamentTeam teamReference =
                        entityManager.getReference(
                                TournamentTeam.class,
                                team.getId()
                        );

                if (teamsById.putIfAbsent(
                        team.getId(),
                        teamReference) != null) {

                    throw new IllegalStateException(
                            "Duplicate tournament team reference."
                    );
                }
            }
        }

        if (teamsById.size()
                != result.pairingResult().totalTeams()) {

            throw new IllegalStateException(
                    "Tournament team reference count mismatch."
            );
        }

        return teamsById;
    }

    // ==========================================
    // 9. BUILD RANDOMIZED TEAM DRAWS
    // ==========================================

    private List<MatchScheduleTeamDraw> buildTeamDraws(
            MatchSchedule schedule,
            GroupScheduleSimulationResult result,
            Map<UUID, TournamentTeam> teamsById) {

        List<MatchScheduleTeamDraw> teamDraws =
                new ArrayList<>();

        int randomNumber = 1;

        for (var group :
                result.pairingResult().randomizedGroups()) {

            for (TournamentTeam team : group.teams()) {

                MatchScheduleTeamDraw draw =
                        new MatchScheduleTeamDraw();

                draw.setMatchSchedule(schedule);

                draw.setTournamentTeam(
                        requireTeam(
                                teamsById,
                                team.getId()
                        )
                );

                draw.setRandomNumber(randomNumber++);

                teamDraws.add(draw);
            }
        }

        return teamDraws;
    }

    // ==========================================
    // 10. BUILD GROUP LEAGUE FIXTURES
    // ==========================================

    private List<MatchScheduleFixture> buildLeagueFixtures(
            MatchSchedule schedule,
            GroupScheduleSimulationResult result,
            Map<UUID, TournamentGroup> groupsById,
            Map<UUID, TournamentTeam> teamsById) {

        List<MatchScheduleFixture> fixtures =
                new ArrayList<>();

        List<AllocatedGroupFixture> allocatedFixtures =
                result.leagueFixtures()
                        .stream()
                        .sorted(
                                Comparator.comparingInt(
                                        AllocatedGroupFixture::matchNumber
                                )
                        )
                        .toList();

        for (AllocatedGroupFixture groupFixture :
                allocatedFixtures) {

            var allocated =
                    groupFixture.fixture();

            MatchScheduleFixture fixture =
                    new MatchScheduleFixture();

            fixture.setMatchSchedule(schedule);

            fixture.setMatchNumber(
                    allocated.matchNumber());

            fixture.setRoundNumber(
                    allocated.roundNumber());

            fixture.setMatchStage(
                    MatchStage.LEAGUE.name());

            fixture.setTournamentGroup(
                    requireGroup(
                            groupsById,
                            groupFixture.groupId()
                    )
            );

            fixture.setHomeTournamentTeam(
                    requireTeam(
                            teamsById,
                            allocated.homeTournamentTeamId()
                    )
            );

            fixture.setAwayTournamentTeam(
                    requireTeam(
                            teamsById,
                            allocated.awayTournamentTeamId()
                    )
            );

            fixture.setHomeSourceType(
                    ParticipantSourceType.TOURNAMENT_TEAM);

            fixture.setAwaySourceType(
                    ParticipantSourceType.TOURNAMENT_TEAM);

            fixture.setMatchDate(
                    allocated.matchDate());

            fixture.setStartTime(
                    allocated.startTime());

            fixture.setEndTime(
                    allocated.endTime());

            fixture.setGroundNumber(
                    allocated.groundNumber());

            fixture.setStatus(MatchFixtureStatus.SCHEDULED);

            fixtures.add(fixture);
        }

        return fixtures;
    }

    // ==========================================
    // 11. PERSIST KNOCKOUT FIXTURES
    // ==========================================

    private List<MatchScheduleFixture> persistKnockoutFixtures(
            MatchSchedule schedule,
            GroupScheduleSimulationResult result,
            Map<UUID, TournamentGroup> groupsById) {

        if (result.bracketResult() == null) {

            return List.of();
        }

        List<MatchScheduleFixture> savedFixtures =
                new ArrayList<>();

        Map<Integer, MatchScheduleFixture>
                fixturesByBracketNumber =
                        new HashMap<>();

        List<DynamicKnockoutMatch> knockoutMatches =
                result.bracketResult()
                        .matches()
                        .stream()
                        .sorted(
                                Comparator.comparingInt(
                                        DynamicKnockoutMatch::bracketMatchNumber
                                )
                        )
                        .toList();

        for (DynamicKnockoutMatch match :
                knockoutMatches) {

            MatchTimeSlot slot =
                    result.knockoutSlots().get(
                            match.bracketMatchNumber()
                    );

            if (slot == null) {

                throw new IllegalStateException(
                        "Missing knockout calendar slot."
                );
            }

            MatchScheduleFixture fixture =
                    buildKnockoutFixture(
                            schedule,
                            result,
                            match,
                            slot,
                            groupsById,
                            fixturesByBracketNumber
                    );

            // Save in dependency order so that previous
            // fixtures are managed before being referenced.

            MatchScheduleFixture savedFixture =
                    fixtureRepository.save(fixture);

            if (fixturesByBracketNumber.putIfAbsent(
                    match.bracketMatchNumber(),
                    savedFixture) != null) {

                throw new IllegalStateException(
                        "Duplicate knockout bracket match."
                );
            }

            savedFixtures.add(savedFixture);
        }

        return savedFixtures;
    }

    // ==========================================
    // 12. BUILD KNOCKOUT FIXTURE
    // ==========================================

    private MatchScheduleFixture buildKnockoutFixture(
            MatchSchedule schedule,
            GroupScheduleSimulationResult result,
            DynamicKnockoutMatch match,
            MatchTimeSlot slot,
            Map<UUID, TournamentGroup> groupsById,
            Map<Integer, MatchScheduleFixture>
                    fixturesByBracketNumber) {

        MatchScheduleFixture fixture =
                new MatchScheduleFixture();

        fixture.setMatchSchedule(schedule);

        fixture.setMatchNumber(
                result.globalKnockoutMatchNumber(
                        match.bracketMatchNumber()
                )
        );

        fixture.setRoundNumber(
                match.roundNumber());

        fixture.setMatchStage(
                match.matchStage().name());

        fixture.setMatchDate(
                slot.matchDate());

        fixture.setStartTime(
                slot.startTime());

        fixture.setEndTime(
                slot.endTime());

        fixture.setGroundNumber(
                slot.groundNumber());

        fixture.setStatus(MatchFixtureStatus.SCHEDULED);

        // Knockout fixtures do not belong to a league group.

        fixture.setTournamentGroup(null);

        // Actual participants will be resolved later.

        fixture.setHomeTournamentTeam(null);

        fixture.setAwayTournamentTeam(null);

        applyParticipantSource(
                fixture,
                match.homeSource(),
                true,
                groupsById,
                fixturesByBracketNumber
        );

        applyParticipantSource(
                fixture,
                match.awaySource(),
                false,
                groupsById,
                fixturesByBracketNumber
        );

        return fixture;
    }

    // ==========================================
    // 13. APPLY PARTICIPANT SOURCE
    // ==========================================

    private void applyParticipantSource(
            MatchScheduleFixture fixture,
            KnockoutParticipantSource source,
            boolean home,
            Map<UUID, TournamentGroup> groupsById,
            Map<Integer, MatchScheduleFixture>
                    fixturesByBracketNumber) {

        // Deferred first-round knockout participant.
        // V30 permits null structured source fields.

        if (source == null) {

            setParticipantSource(
                    fixture,
                    home,
                    null,
                    null,
                    null,
                    null,
                    "TBD"
            );

            return;
        }

        switch (source.sourceType()) {

            case GROUP_RANK -> {

                var qualification =
                        source.qualificationSlot();

                TournamentGroup group =
                        requireGroup(
                                groupsById,
                                qualification.groupId()
                        );

                String displaySource =
                        "GROUP_"
                                + qualification.groupName()
                                + "_RANK_"
                                + qualification.qualificationRank();

                setParticipantSource(
                        fixture,
                        home,
                        ParticipantSourceType.GROUP_RANK,
                        group,
                        qualification.qualificationRank(),
                        null,
                        displaySource
                );
            }

            case MATCH_WINNER, MATCH_LOSER -> {

                MatchScheduleFixture sourceFixture =
                        fixturesByBracketNumber.get(
                                source.sourceMatchNumber()
                        );

                if (sourceFixture == null) {

                    throw new IllegalStateException(
                            "Previous knockout fixture not found: "
                                    + source.sourceMatchNumber()
                    );
                }

                if (sourceFixture.getMatchNumber()
                        >= fixture.getMatchNumber()) {

                    throw new IllegalStateException(
                            "Knockout source fixture must "
                                    + "precede the dependent fixture."
                    );
                }

                String prefix =
                        source.sourceType()
                                == ParticipantSourceType.MATCH_WINNER
                                ? "WINNER_MATCH_"
                                : "LOSER_MATCH_";

                String displaySource =
                        prefix
                                + sourceFixture.getMatchNumber();

                setParticipantSource(
                        fixture,
                        home,
                        source.sourceType(),
                        null,
                        null,
                        sourceFixture,
                        displaySource
                );
            }

            default -> throw new IllegalStateException(
                    "Unsupported knockout participant source: "
                            + source.sourceType()
            );
        }
    }

    // ==========================================
    // 14. SET STRUCTURED PARTICIPANT SOURCE
    // ==========================================

    private void setParticipantSource(
            MatchScheduleFixture fixture,
            boolean home,
            ParticipantSourceType sourceType,
            TournamentGroup sourceGroup,
            Integer sourceRank,
            MatchScheduleFixture sourceMatch,
            String displaySource) {

        if (displaySource != null
                && displaySource.length() > 100) {

            throw new IllegalStateException(
                    "Participant display source exceeds "
                            + "the database column length."
            );
        }

        if (home) {

            fixture.setHomeSourceType(sourceType);

            fixture.setHomeSourceGroup(sourceGroup);

            fixture.setHomeSourceRank(sourceRank);

            fixture.setHomeSourceMatch(sourceMatch);

            fixture.setHomeTeamSource(displaySource);

        } else {

            fixture.setAwaySourceType(sourceType);

            fixture.setAwaySourceGroup(sourceGroup);

            fixture.setAwaySourceRank(sourceRank);

            fixture.setAwaySourceMatch(sourceMatch);

            fixture.setAwayTeamSource(displaySource);
        }
    }

    // ==========================================
    // 15. REQUIRE TOURNAMENT GROUP
    // ==========================================

    private TournamentGroup requireGroup(
            Map<UUID, TournamentGroup> groupsById,
            UUID groupId) {

        TournamentGroup group =
                groupsById.get(groupId);

        if (group == null) {

            throw new IllegalStateException(
                    "Unknown tournament group: " + groupId
            );
        }

        return group;
    }

    // ==========================================
    // 16. REQUIRE TOURNAMENT TEAM
    // ==========================================

    private TournamentTeam requireTeam(
            Map<UUID, TournamentTeam> teamsById,
            UUID teamId) {

        TournamentTeam team =
                teamsById.get(teamId);

        if (team == null) {

            throw new IllegalStateException(
                    "Unknown tournament team: " + teamId
            );
        }

        return team;
    }

    // ==========================================
    // 17. VALIDATE PERSISTED FIXTURES
    // ==========================================

    private void validatePersistedFixtures(
            GroupScheduleSimulationResult result,
            List<MatchScheduleTeamDraw> teamDraws,
            List<MatchScheduleFixture> fixtures) {

        if (teamDraws.size()
                != result.pairingResult().totalTeams()) {

            throw new IllegalStateException(
                    "Persisted team draw count mismatch."
            );
        }

        if (fixtures.size() != result.totalMatches()) {

            throw new IllegalStateException(
                    "Persisted fixture count mismatch."
            );
        }

        int expectedMatchNumber = 1;

        int leagueCount = 0;

        int knockoutCount = 0;

        for (MatchScheduleFixture fixture : fixtures) {

            if (fixture.getId() == null) {

                throw new IllegalStateException(
                        "Persisted fixture ID is missing."
                );
            }

            if (!Objects.equals(
                    fixture.getMatchNumber(),
                    expectedMatchNumber++)) {

                throw new IllegalStateException(
                        "Persisted fixture numbering is invalid."
                );
            }

            if (MatchStage.LEAGUE.name().equals(
                    fixture.getMatchStage())) {

                if (fixture.getTournamentGroup() == null
                        || fixture.getHomeTournamentTeam() == null
                        || fixture.getAwayTournamentTeam() == null) {

                    throw new IllegalStateException(
                            "Persisted group league fixture "
                                    + "is incomplete."
                    );
                }

                leagueCount++;

            } else {

                if (fixture.getTournamentGroup() != null) {

                    throw new IllegalStateException(
                            "Knockout fixture cannot belong "
                                    + "to a league group."
                    );
                }

                knockoutCount++;
            }
        }

        if (leagueCount != result.totalLeagueMatches()
                || knockoutCount != result.totalKnockoutMatches()) {

            throw new IllegalStateException(
                    "Persisted stage fixture counts mismatch."
            );
        }
    }

    // ==========================================
    // 18. PERSISTENCE RESULT
    // ==========================================

    public record GroupFixturePersistenceResult(
            List<MatchScheduleTeamDraw> teamDraws,
            List<MatchScheduleFixture> fixtures,
            int totalLeagueMatches,
            int totalKnockoutMatches) {

        public GroupFixturePersistenceResult {

            teamDraws = List.copyOf(teamDraws);

            fixtures = List.copyOf(fixtures);

            if (totalLeagueMatches < 0
                    || totalKnockoutMatches < 0
                    || fixtures.size() != Math.addExact(
                            totalLeagueMatches,
                            totalKnockoutMatches)) {

                throw new IllegalArgumentException(
                        "Invalid fixture persistence result."
                );
            }
        }

        public int totalTeams() {

            return teamDraws.size();
        }

        public int totalMatches() {

            return fixtures.size();
        }
    }
}
