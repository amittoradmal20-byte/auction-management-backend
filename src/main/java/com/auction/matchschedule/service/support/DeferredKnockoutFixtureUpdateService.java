package com.auction.matchschedule.service.support;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.auction.matchschedule.engine.knockout.DynamicKnockoutBracketGenerator;
import com.auction.matchschedule.engine.knockout.model.DynamicKnockoutBracketRequest;
import com.auction.matchschedule.engine.knockout.model.DynamicKnockoutMatch;
import com.auction.matchschedule.engine.knockout.model.KnockoutMappingResult;
import com.auction.matchschedule.engine.knockout.model.KnockoutParticipantSource;
import com.auction.matchschedule.engine.knockout.model.QualificationSlot;

import com.auction.matchschedule.entity.MatchSchedule;
import com.auction.matchschedule.entity.MatchScheduleFixture;
import com.auction.matchschedule.entity.MatchScheduleKnockoutConfig;

import com.auction.matchschedule.enums.CompetitionFormat;
import com.auction.matchschedule.enums.KnockoutMappingStatus;
import com.auction.matchschedule.enums.KnockoutMappingTiming;
import com.auction.matchschedule.enums.MatchFixtureStatus;
import com.auction.matchschedule.enums.MatchScheduleStatus;
import com.auction.matchschedule.enums.MatchStage;
import com.auction.matchschedule.enums.ParticipantSourceType;

import com.auction.matchschedule.repository.MatchScheduleFixtureRepository;
import com.auction.matchschedule.validator.LeagueCompletionValidator;

import com.auction.tournamentgroup.entity.TournamentGroup;
import com.auction.tournamentgroup.service.support.TournamentGroupServiceSupport;

import jakarta.persistence.EntityManager;

/**
 * Updates deferred knockout fixture participant sources
 * without regenerating existing match schedules.
 *
 * The caller owns tournament locking, verified result
 * validation and final knockout mapping confirmation.
 */
@Service
@Transactional(propagation = Propagation.MANDATORY)
public class DeferredKnockoutFixtureUpdateService {

    // ==========================================
    // 1. LOGGER
    // ==========================================

    private static final Logger log =
            LoggerFactory.getLogger(
                    DeferredKnockoutFixtureUpdateService.class);

    // ==========================================
    // 2. DEPENDENCIES
    // ==========================================

    private final MatchScheduleFixtureRepository fixtureRepository;

    private final DynamicKnockoutBracketGenerator bracketGenerator;

    private final LeagueCompletionValidator leagueCompletionValidator;

    private final TournamentGroupServiceSupport groupSupport;

    private final EntityManager entityManager;

    // ==========================================
    // 3. CONSTRUCTOR
    // ==========================================

    public DeferredKnockoutFixtureUpdateService(
            MatchScheduleFixtureRepository fixtureRepository,
            DynamicKnockoutBracketGenerator bracketGenerator,
            LeagueCompletionValidator leagueCompletionValidator,
            TournamentGroupServiceSupport groupSupport,
            EntityManager entityManager) {

        this.fixtureRepository =
                Objects.requireNonNull(fixtureRepository);

        this.bracketGenerator =
                Objects.requireNonNull(bracketGenerator);

        this.leagueCompletionValidator =
                Objects.requireNonNull(leagueCompletionValidator);

        this.groupSupport =
                Objects.requireNonNull(groupSupport);

        this.entityManager =
                Objects.requireNonNull(entityManager);
    }

    // ==========================================
    // 4. UPDATE DEFERRED KNOCKOUT FIXTURES
    // ==========================================

    public DeferredKnockoutUpdateResult update(
            MatchSchedule schedule,
            MatchScheduleKnockoutConfig config,
            KnockoutMappingResult mapping) {

        validateContext(
                schedule,
                config,
                mapping);

        var completion =
                leagueCompletionValidator
                        .requireCompleted(schedule);

        int leagueMatchCount =
                Math.toIntExact(
                        completion.generatedLeagueMatches());

        Map<UUID, TournamentGroup> groupsById =
                loadGroupReferences(
                        schedule,
                        mapping);

        // Generate the original deferred bracket.

        var deferredBracket =
                bracketGenerator.generate(
                        new DynamicKnockoutBracketRequest(
                                mapping.request(),
                                null));

        // Generate the bracket with confirmed mapping.

        var confirmedBracket =
                bracketGenerator.generate(
                        new DynamicKnockoutBracketRequest(
                                mapping.request(),
                                mapping));

        List<MatchScheduleFixture> fixtures =
                fixtureRepository
                        .findByMatchSchedule_IdAndMatchStageNotOrderByMatchNumberAsc(
                                schedule.getId(),
                                MatchStage.LEAGUE.name());

        Map<Integer, MatchScheduleFixture> fixturesByNumber =
                indexFixtures(
                        schedule,
                        fixtures,
                        leagueMatchCount,
                        deferredBracket.totalMatches());

        // Validate all existing knockout fixtures
        // before modifying any participant references.

        for (DynamicKnockoutMatch match :
                deferredBracket.matches()) {

            validateExistingFixture(
                    match,
                    fixturesByNumber);
        }

        // Validate all replacement sources.

        for (DynamicKnockoutMatch match :
                confirmedBracket.matches()) {

            if (match.roundNumber() == 1) {

                validateQualificationSource(
                        match.homeSource(),
                        groupsById);

                validateQualificationSource(
                        match.awaySource(),
                        groupsById);
            }
        }

        log.info(
                "Updating deferred knockout fixtures. "
                        + "Schedule ID: {}, League matches: {}, "
                        + "Knockout matches: {}",
                schedule.getId(),
                leagueMatchCount,
                fixtures.size());

        // Update first-round participants only.

        int updatedFixtures = 0;

        for (DynamicKnockoutMatch match :
                confirmedBracket.matches()) {

            if (match.roundNumber() != 1) {

                continue;
            }

            MatchScheduleFixture fixture =
                    fixturesByNumber.get(
                            match.bracketMatchNumber());

            applyQualificationSource(
                    fixture,
                    match.homeSource(),
                    true,
                    groupsById);

            applyQualificationSource(
                    fixture,
                    match.awaySource(),
                    false,
                    groupsById);

            updatedFixtures++;
        }

        if (updatedFixtures
                != mapping.request().firstRoundMatchCount()) {

            throw conflict(
                    "Updated knockout fixture count mismatch.");
        }

        // Managed entities are updated through
        // JPA dirty checking.

        fixtureRepository.flush();

        log.info(
                "Deferred knockout fixture update completed. "
                        + "Schedule ID: {}, Updated fixtures: {}",
                schedule.getId(),
                updatedFixtures);

        return new DeferredKnockoutUpdateResult(
                schedule.getId(),
                leagueMatchCount,
                fixtures.size(),
                updatedFixtures,
                Math.multiplyExact(updatedFixtures, 2));
    }

    // ==========================================
    // 5. VALIDATE UPDATE CONTEXT
    // ==========================================

    private void validateContext(
            MatchSchedule schedule,
            MatchScheduleKnockoutConfig config,
            KnockoutMappingResult mapping) {

        if (schedule == null
                || schedule.getId() == null
                || config == null
                || config.getId() == null
                || mapping == null) {

            throw conflict(
                    "Persisted schedule, knockout "
                            + "configuration and mapping are required.");
        }

        if (!entityManager.contains(schedule)
                || !entityManager.contains(config)) {

            throw conflict(
                    "Schedule and knockout configuration "
                            + "must be managed entities.");
        }

        if (schedule.getCompetitionFormat()
                != CompetitionFormat.GROUP_BASED_LEAGUE) {

            throw conflict(
                    "Group-based league schedule is required.");
        }

        if (!"SINGLE_ELIMINATION".equals(
                schedule.getPlayoffFormat())) {

            throw conflict(
                    "Single elimination knockout is required.");
        }

        if (schedule.getStatus() == null
                || schedule.getStatus()
                        == MatchScheduleStatus.CANCELLED
                || schedule.getStatus()
                        == MatchScheduleStatus.COMPLETED) {

            throw conflict(
                    "Schedule is closed or invalid.");
        }

        if (config.getMatchSchedule() == null
                || !Objects.equals(
                        config.getMatchSchedule().getId(),
                        schedule.getId())) {

            throw conflict(
                    "Knockout configuration schedule mismatch.");
        }

        if (config.getMappingTiming()
                != KnockoutMappingTiming.AFTER_LEAGUE) {

            throw conflict(
                    "Deferred fixture update requires "
                            + "AFTER_LEAGUE mapping.");
        }

        // The caller locks the mapping after
        // the fixture update succeeds.

        if (config.getMappingStatus()
                != KnockoutMappingStatus.DRAFT) {

            throw conflict(
                    "Draft knockout mapping is required.");
        }

        if (config.getMappingMethod()
                != mapping.mappingMethod()
                || !Objects.equals(
                        config.getRandomSeed(),
                        mapping.randomSeed())) {

            throw conflict(
                    "Knockout mapping method or seed mismatch.");
        }

        var request = mapping.request();

        if (schedule.getTournament() == null
                || !Objects.equals(
                        schedule.getTournament().getId(),
                        request.tournamentId())) {

            throw conflict(
                    "Knockout mapping tournament mismatch.");
        }

        var groupConfiguration =
                schedule.getGroupConfiguration();

        if (groupConfiguration == null
                || !Objects.equals(
                        groupConfiguration.getId(),
                        request.groupConfigurationId())) {

            throw conflict(
                    "Knockout group configuration mismatch.");
        }

        if (!Objects.equals(
                groupConfiguration.getVersion(),
                request.groupConfigurationVersion())
                || !Objects.equals(
                        schedule.getGroupConfigurationVersion(),
                        request.groupConfigurationVersion())) {

            throw conflict(
                    "Knockout group configuration version mismatch.");
        }

        if (!Objects.equals(
                schedule.getQualifiersPerGroup(),
                request.qualifiersPerGroup())
                || !Objects.equals(
                        schedule.getQualifyingTeamCount(),
                        request.totalQualifiers())) {

            throw conflict(
                    "Knockout qualification count mismatch.");
        }

        if (!Objects.equals(
                config.getAvoidSameGroupInFirstRound(),
                request.avoidSameGroupInFirstRound())) {

            throw conflict(
                    "Knockout pairing configuration mismatch.");
        }
    }

    // ==========================================
    // 6. LOAD GROUP REFERENCES
    // ==========================================

    private Map<UUID, TournamentGroup> loadGroupReferences(
            MatchSchedule schedule,
            KnockoutMappingResult mapping) {

        var snapshot =
                groupSupport.loadSnapshot(
                        schedule.getGroupConfiguration());

        Map<UUID, TournamentGroup> groupsById =
                new HashMap<>();

        Map<UUID, Integer> teamCounts =
                new HashMap<>();

        for (TournamentGroup group :
                snapshot.groups()) {

            if (group.getId() == null
                    || groupsById.putIfAbsent(
                            group.getId(),
                            group) != null) {

                throw conflict(
                        "Invalid or duplicate tournament group.");
            }

            teamCounts.put(group.getId(), 0);
        }

        for (var allocation : snapshot.allocations()) {

            if (allocation.getGroup() == null
                    || !groupsById.containsKey(
                            allocation.getGroup().getId())) {

                throw conflict(
                        "Invalid group allocation.");
            }

            teamCounts.merge(
                    allocation.getGroup().getId(),
                    1,
                    Integer::sum);
        }

        if (groupsById.size()
                != mapping.request().groups().size()) {

            throw conflict(
                    "Knockout mapping group count mismatch.");
        }

        for (var input : mapping.request().groups()) {

            TournamentGroup group =
                    groupsById.get(input.groupId());

            if (group == null
                    || !Objects.equals(
                            group.getName(),
                            input.groupName())
                    || !Objects.equals(
                            group.getDisplayOrder(),
                            input.displayOrder())
                    || !Objects.equals(
                            teamCounts.get(input.groupId()),
                            input.totalTeams())) {

                throw conflict(
                        "Knockout mapping group snapshot mismatch.");
            }
        }

        return groupsById;
    }

    // ==========================================
    // 7. INDEX EXISTING KNOCKOUT FIXTURES
    // ==========================================

    private Map<Integer, MatchScheduleFixture> indexFixtures(
            MatchSchedule schedule,
            List<MatchScheduleFixture> fixtures,
            int leagueMatchCount,
            int expectedKnockoutMatches) {

        if (fixtures == null
                || fixtures.size()
                        != expectedKnockoutMatches) {

            throw conflict(
                    "Existing knockout fixture count mismatch.");
        }

        Map<Integer, MatchScheduleFixture> indexed =
                new HashMap<>();

        for (MatchScheduleFixture fixture : fixtures) {

            if (fixture == null
                    || fixture.getId() == null
                    || fixture.getMatchNumber() == null
                    || !entityManager.contains(fixture)) {

                throw conflict(
                        "Invalid knockout fixture.");
            }

            if (fixture.getMatchSchedule() == null
                    || !Objects.equals(
                            fixture.getMatchSchedule().getId(),
                            schedule.getId())) {

                throw conflict(
                        "Knockout fixture schedule mismatch.");
            }

            int bracketNumber =
                    fixture.getMatchNumber()
                            - leagueMatchCount;

            if (bracketNumber < 1
                    || bracketNumber > expectedKnockoutMatches
                    || indexed.putIfAbsent(
                            bracketNumber,
                            fixture) != null) {

                throw conflict(
                        "Invalid or duplicate knockout match number.");
            }
        }

        return indexed;
    }

    // ==========================================
    // 8. VALIDATE EXISTING KNOCKOUT FIXTURE
    // ==========================================

    private void validateExistingFixture(
            DynamicKnockoutMatch expected,
            Map<Integer, MatchScheduleFixture> fixturesByNumber) {

        MatchScheduleFixture fixture =
                fixturesByNumber.get(
                        expected.bracketMatchNumber());

        if (fixture == null) {

            throw conflict(
                    "Expected knockout fixture is missing.");
        }

        if (!Objects.equals(
                fixture.getRoundNumber(),
                expected.roundNumber())
                || !expected.matchStage().name().equals(
                        fixture.getMatchStage())) {

            throw conflict(
                    "Knockout fixture stage or round mismatch.");
        }

        if (fixture.getStatus()
                != MatchFixtureStatus.SCHEDULED) {

            throw conflict(
                    "Only scheduled knockout fixtures "
                            + "can be updated.");
        }

        if (fixture.getTournamentGroup() != null
                || fixture.getHomeTournamentTeam() != null
                || fixture.getAwayTournamentTeam() != null) {

            throw conflict(
                    "Knockout fixture already contains "
                            + "resolved participants or a league group.");
        }

        validateExistingSource(
                fixture,
                expected.homeSource(),
                true,
                fixturesByNumber);

        validateExistingSource(
                fixture,
                expected.awaySource(),
                false,
                fixturesByNumber);
    }

    // ==========================================
    // 9. VALIDATE EXISTING PARTICIPANT SOURCE
    // ==========================================

    private void validateExistingSource(
            MatchScheduleFixture fixture,
            KnockoutParticipantSource expected,
            boolean home,
            Map<Integer, MatchScheduleFixture> fixturesByNumber) {

        ParticipantSourceType sourceType =
                home
                        ? fixture.getHomeSourceType()
                        : fixture.getAwaySourceType();

        TournamentGroup sourceGroup =
                home
                        ? fixture.getHomeSourceGroup()
                        : fixture.getAwaySourceGroup();

        Integer sourceRank =
                home
                        ? fixture.getHomeSourceRank()
                        : fixture.getAwaySourceRank();

        MatchScheduleFixture sourceMatch =
                home
                        ? fixture.getHomeSourceMatch()
                        : fixture.getAwaySourceMatch();

        String displaySource =
                home
                        ? fixture.getHomeTeamSource()
                        : fixture.getAwayTeamSource();

        // First-round deferred placeholder.

        if (expected == null) {

            if (sourceType != null
                    || sourceGroup != null
                    || sourceRank != null
                    || sourceMatch != null
                    || !"TBD".equals(displaySource)) {

                throw conflict(
                        "Invalid deferred participant placeholder "
                                + "for match "
                                + fixture.getMatchNumber());
            }

            return;
        }

        // Subsequent-round match dependency.

        if (expected.sourceType()
                != ParticipantSourceType.MATCH_WINNER) {

            throw conflict(
                    "Unexpected deferred bracket source type.");
        }

        MatchScheduleFixture expectedSourceMatch =
                fixturesByNumber.get(
                        expected.sourceMatchNumber());

        if (expectedSourceMatch == null
                || sourceMatch == null
                || sourceType
                        != ParticipantSourceType.MATCH_WINNER
                || sourceGroup != null
                || sourceRank != null
                || !Objects.equals(
                        expectedSourceMatch.getId(),
                        sourceMatch.getId())
                || expectedSourceMatch.getMatchNumber()
                        >= fixture.getMatchNumber()
                || !Objects.equals(
                        "WINNER_MATCH_"
                                + expectedSourceMatch.getMatchNumber(),
                        displaySource)) {

            throw conflict(
                    "Invalid knockout participant dependency "
                            + "for match "
                            + fixture.getMatchNumber());
        }
    }

    // ==========================================
    // 10. VALIDATE NEW QUALIFICATION SOURCE
    // ==========================================

    private void validateQualificationSource(
            KnockoutParticipantSource source,
            Map<UUID, TournamentGroup> groupsById) {

        if (source == null
                || source.sourceType()
                        != ParticipantSourceType.GROUP_RANK
                || source.qualificationSlot() == null
                || source.sourceMatchNumber() != null) {

            throw conflict(
                    "Group qualification source is required.");
        }

        QualificationSlot qualification =
                source.qualificationSlot();

        TournamentGroup group =
                groupsById.get(
                        qualification.groupId());

        if (group == null
                || qualification.qualificationRank() < 1) {

            throw conflict(
                    "Invalid knockout qualification slot.");
        }

        buildDisplaySource(
                group,
                qualification.qualificationRank());
    }

    // ==========================================
    // 11. APPLY GROUP QUALIFICATION SOURCE
    // ==========================================

    private void applyQualificationSource(
            MatchScheduleFixture fixture,
            KnockoutParticipantSource source,
            boolean home,
            Map<UUID, TournamentGroup> groupsById) {

        QualificationSlot qualification =
                source.qualificationSlot();

        TournamentGroup group =
                groupsById.get(
                        qualification.groupId());

        int rank =
                qualification.qualificationRank();

        String displaySource =
                buildDisplaySource(group, rank);

        if (home) {

            fixture.setHomeSourceType(
                    ParticipantSourceType.GROUP_RANK);

            fixture.setHomeSourceGroup(group);

            fixture.setHomeSourceRank(rank);

            fixture.setHomeSourceMatch(null);

            fixture.setHomeTeamSource(displaySource);

        } else {

            fixture.setAwaySourceType(
                    ParticipantSourceType.GROUP_RANK);

            fixture.setAwaySourceGroup(group);

            fixture.setAwaySourceRank(rank);

            fixture.setAwaySourceMatch(null);

            fixture.setAwayTeamSource(displaySource);
        }
    }

    // ==========================================
    // 12. BUILD PARTICIPANT DISPLAY SOURCE
    // ==========================================

    private String buildDisplaySource(
            TournamentGroup group,
            int rank) {

        String displaySource =
                "GROUP_"
                        + group.getName()
                        + "_RANK_"
                        + rank;

        if (displaySource.length() > 100) {

            throw conflict(
                    "Participant display source exceeds "
                            + "the database column length.");
        }

        return displaySource;
    }

    // ==========================================
    // 13. IMMUTABLE UPDATE RESULT
    // ==========================================

    public record DeferredKnockoutUpdateResult(

            UUID scheduleId,

            int totalLeagueMatches,

            int totalKnockoutMatches,

            int updatedKnockoutFixtures,

            int updatedParticipantSources) {

        public DeferredKnockoutUpdateResult {

            if (scheduleId == null
                    || totalLeagueMatches < 1
                    || totalKnockoutMatches < 1
                    || updatedKnockoutFixtures < 1
                    || updatedKnockoutFixtures
                            > totalKnockoutMatches
                    || updatedParticipantSources
                            != Math.multiplyExact(
                                    updatedKnockoutFixtures,
                                    2)) {

                throw new IllegalArgumentException(
                        "Invalid deferred knockout update result.");
            }
        }

        public int unchangedKnockoutFixtures() {

            return totalKnockoutMatches
                    - updatedKnockoutFixtures;
        }
    }

    // ==========================================
    // 14. EXCEPTION HANDLING
    // ==========================================

    private ResponseStatusException conflict(
            String message) {

        return new ResponseStatusException(
                HttpStatus.CONFLICT,
                message);
    }
}