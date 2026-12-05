package com.auction.matchschedule.validator;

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

import com.auction.matchschedule.entity.MatchSchedule;
import com.auction.matchschedule.entity.MatchScheduleFixture;
import com.auction.matchschedule.enums.CompetitionFormat;
import com.auction.matchschedule.enums.MatchFixtureStatus;
import com.auction.matchschedule.enums.MatchScheduleStatus;
import com.auction.matchschedule.enums.MatchStage;
import com.auction.matchschedule.repository.MatchScheduleFixtureRepository;
import com.auction.matchschedule.repository.MatchScheduleRepository;
import com.auction.tournamentgroup.enums.TournamentGroupConfigurationStatus;
import com.auction.tournamentgroup.service.support.TournamentGroupServiceSupport;

/**
 * Validates structural completeness and fixture status
 * completion for a group-based league schedule.
 *
 * Actual match-result verification must be performed
 * separately before qualification or knockout confirmation.
 */
@Component
@Transactional(
        propagation = Propagation.MANDATORY,
        readOnly = true
)
public class LeagueCompletionValidator {

    // ==========================================
    // 1. DEPENDENCIES
    // ==========================================

    private final MatchScheduleRepository scheduleRepository;

    private final MatchScheduleFixtureRepository fixtureRepository;

    private final TournamentGroupServiceSupport groupSupport;

    // ==========================================
    // 2. CONSTRUCTOR
    // ==========================================

    public LeagueCompletionValidator(
            MatchScheduleRepository scheduleRepository,
            MatchScheduleFixtureRepository fixtureRepository,
            TournamentGroupServiceSupport groupSupport) {

        this.scheduleRepository =
                Objects.requireNonNull(scheduleRepository);

        this.fixtureRepository =
                Objects.requireNonNull(fixtureRepository);

        this.groupSupport =
                Objects.requireNonNull(groupSupport);
    }

    // ==========================================
    // 3. VALIDATE LEAGUE COMPLETION BY SCHEDULE ID
    // ==========================================

    public LeagueCompletionResult validate(UUID scheduleId) {

        if (scheduleId == null) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Match schedule ID is required.");
        }

        MatchSchedule schedule =
                scheduleRepository.findById(scheduleId)
                        .orElseThrow(() ->
                                new ResponseStatusException(
                                        HttpStatus.NOT_FOUND,
                                        "Match schedule not found: "
                                                + scheduleId));

        return validate(schedule);
    }

    // ==========================================
    // 4. VALIDATE LEAGUE COMPLETION
    // ==========================================

    public LeagueCompletionResult validate(
            MatchSchedule schedule) {

        validateSchedule(schedule);

        Map<UUID, Set<UUID>> groupTeams =
                loadGroupTeams(schedule);

        long expectedMatches =
                calculateExpectedMatches(groupTeams);

        List<MatchScheduleFixture> leagueFixtures =
                fixtureRepository
                        .findByMatchSchedule_IdAndMatchStageOrderByMatchNumberAsc(
                                schedule.getId(),
                                MatchStage.LEAGUE.name());

        validateFixtureCount(
                expectedMatches,
                leagueFixtures);

        validateFixturePairings(
                groupTeams,
                leagueFixtures);

        return buildCompletionResult(
                schedule.getId(),
                expectedMatches,
                leagueFixtures);
    }

    // ==========================================
    // 5. REQUIRE ALL LEAGUE FIXTURES COMPLETED
    // ==========================================

    public LeagueCompletionResult requireCompleted(
            MatchSchedule schedule) {

        LeagueCompletionResult result =
                validate(schedule);

        if (!result.leagueCompleted()) {

            throw conflict(
                    "League fixtures are not completed. "
                    + "Completed: "
                    + result.completedMatches()
                    + "/"
                    + result.expectedLeagueMatches()
                    + ". Pending: "
                    + result.pendingMatches()
                    + ".");
        }

        return result;
    }

    // ==========================================
    // 6. VALIDATE MATCH SCHEDULE
    // ==========================================

    private void validateSchedule(
            MatchSchedule schedule) {

        if (schedule == null
                || schedule.getId() == null) {

            throw conflict(
                    "A persisted match schedule is required.");
        }

        if (schedule.getCompetitionFormat()
                != CompetitionFormat.GROUP_BASED_LEAGUE) {

            throw conflict(
                    "Group-based league schedule is required.");
        }

        if (!"SINGLE_ROUND_ROBIN".equals(
                schedule.getLeagueFormat())) {

            throw conflict(
                    "Unsupported group league format.");
        }

        if (schedule.getStatus() == null) {

            throw conflict(
                    "Match schedule status is required.");
        }

        if (schedule.getStatus()
                == MatchScheduleStatus.CANCELLED) {

            throw conflict(
                    "Cancelled schedule cannot be validated "
                    + "for league completion.");
        }

        if (schedule.getTournament() == null
                || schedule.getTournament().getId() == null) {

            throw conflict(
                    "Schedule tournament is required.");
        }
    }

    // ==========================================
    // 7. LOAD LOCKED GROUP CONFIGURATION
    // ==========================================

    private Map<UUID, Set<UUID>> loadGroupTeams(
            MatchSchedule schedule) {

        var configuration =
                schedule.getGroupConfiguration();

        if (configuration == null
                || configuration.getId() == null) {

            throw conflict(
                    "Group configuration is required.");
        }

        if (configuration.getTournament() == null
                || !Objects.equals(
                        schedule.getTournament().getId(),
                        configuration.getTournament().getId())) {

            throw conflict(
                    "Group configuration belongs to "
                    + "a different tournament.");
        }

        if (configuration.getStatus()
                != TournamentGroupConfigurationStatus.LOCKED) {

            throw conflict(
                    "Group configuration must be locked.");
        }

        if (configuration.getVersion() == null
                || !Objects.equals(
                        configuration.getVersion(),
                        schedule.getGroupConfigurationVersion())) {

            throw conflict(
                    "Group configuration version has changed.");
        }

        var snapshot =
                groupSupport.loadSnapshot(configuration);

        Map<UUID, Set<UUID>> groupTeams =
                new HashMap<>();

        for (var group : snapshot.groups()) {

            if (group.getId() == null
                    || groupTeams.putIfAbsent(
                            group.getId(),
                            new HashSet<>()) != null) {

                throw conflict(
                        "Invalid or duplicate tournament group.");
            }
        }

        if (groupTeams.size() < 2) {

            throw conflict(
                    "At least two tournament groups are required.");
        }

        Set<UUID> eligibleTeams =
                new HashSet<>();

        for (var team : snapshot.eligibleTeams()) {

            if (team.getId() == null
                    || !eligibleTeams.add(team.getId())) {

                throw conflict(
                        "Invalid or duplicate eligible team.");
            }
        }

        Set<UUID> allocatedTeams =
                new HashSet<>();

        for (var allocation : snapshot.allocations()) {

            if (allocation.getGroup() == null
                    || allocation.getTournamentTeam() == null) {

                throw conflict(
                        "Incomplete group team allocation.");
            }

            UUID groupId =
                    allocation.getGroup().getId();

            UUID teamId =
                    allocation.getTournamentTeam().getId();

            Set<UUID> teams =
                    groupTeams.get(groupId);

            if (teams == null) {

                throw conflict(
                        "Unknown group in team allocation.");
            }

            if (!eligibleTeams.contains(teamId)) {

                throw conflict(
                        "Ineligible team in group allocation.");
            }

            if (!allocatedTeams.add(teamId)) {

                throw conflict(
                        "Duplicate tournament team allocation.");
            }

            teams.add(teamId);
        }

        if (!allocatedTeams.equals(eligibleTeams)) {

            throw conflict(
                    "Tournament team allocation is incomplete.");
        }

        for (Set<UUID> teams : groupTeams.values()) {

            if (teams.size() < 2) {

                throw conflict(
                        "Each group must contain "
                        + "at least two teams.");
            }
        }

        return groupTeams;
    }

    // ==========================================
    // 8. CALCULATE EXPECTED LEAGUE MATCHES
    // ==========================================

    private long calculateExpectedMatches(
            Map<UUID, Set<UUID>> groupTeams) {

        long expectedMatches = 0;

        for (Set<UUID> teams : groupTeams.values()) {

            long teamCount = teams.size();

            long groupMatches =
                    teamCount * (teamCount - 1) / 2;

            expectedMatches =
                    Math.addExact(
                            expectedMatches,
                            groupMatches);
        }

        if (expectedMatches <= 0) {

            throw conflict(
                    "No league matches are expected.");
        }

        return expectedMatches;
    }

    // ==========================================
    // 9. VALIDATE LEAGUE FIXTURE COUNT
    // ==========================================

    private void validateFixtureCount(
            long expectedMatches,
            List<MatchScheduleFixture> fixtures) {

        if (fixtures == null || fixtures.isEmpty()) {

            throw conflict(
                    "League fixtures have not been generated.");
        }

        if (fixtures.size() != expectedMatches) {

            throw conflict(
                    "League fixture count mismatch. "
                    + "Expected: "
                    + expectedMatches
                    + ", actual: "
                    + fixtures.size()
                    + ".");
        }
    }

    // ==========================================
    // 10. VALIDATE LEAGUE FIXTURE PAIRINGS
    // ==========================================

    private void validateFixturePairings(
            Map<UUID, Set<UUID>> groupTeams,
            List<MatchScheduleFixture> fixtures) {

        Set<FixturePair> uniquePairs =
                new HashSet<>();

        Set<Integer> matchNumbers =
                new HashSet<>();

        for (MatchScheduleFixture fixture : fixtures) {

            if (fixture == null
                    || fixture.getId() == null) {

                throw conflict(
                        "Invalid league fixture.");
            }

            if (!MatchStage.LEAGUE.name().equals(
                    fixture.getMatchStage())) {

                throw conflict(
                        "Non-league fixture found "
                        + "during league validation.");
            }

            if (fixture.getMatchNumber() == null
                    || fixture.getMatchNumber() <= 0
                    || !matchNumbers.add(
                            fixture.getMatchNumber())) {

                throw conflict(
                        "Invalid or duplicate match number.");
            }

            if (fixture.getTournamentGroup() == null
                    || fixture.getHomeTournamentTeam() == null
                    || fixture.getAwayTournamentTeam() == null) {

                throw conflict(
                        "League fixture contains "
                        + "incomplete participant information.");
            }

            UUID groupId =
                    fixture.getTournamentGroup().getId();

            UUID homeTeamId =
                    fixture.getHomeTournamentTeam().getId();

            UUID awayTeamId =
                    fixture.getAwayTournamentTeam().getId();

            Set<UUID> teams =
                    groupTeams.get(groupId);

            if (teams == null
                    || homeTeamId == null
                    || awayTeamId == null
                    || homeTeamId.equals(awayTeamId)
                    || !teams.contains(homeTeamId)
                    || !teams.contains(awayTeamId)) {

                throw conflict(
                        "Invalid group league pairing "
                        + "for match number "
                        + fixture.getMatchNumber()
                        + ".");
            }

            FixturePair pair =
                    FixturePair.of(
                            groupId,
                            homeTeamId,
                            awayTeamId);

            if (!uniquePairs.add(pair)) {

                throw conflict(
                        "Duplicate league team pairing "
                        + "for match number "
                        + fixture.getMatchNumber()
                        + ".");
            }
        }
    }

    // ==========================================
    // 11. BUILD LEAGUE COMPLETION RESULT
    // ==========================================

    private LeagueCompletionResult buildCompletionResult(
            UUID scheduleId,
            long expectedMatches,
            List<MatchScheduleFixture> fixtures) {

        long scheduled = 0;
        long inProgress = 0;
        long completed = 0;
        long postponed = 0;
        long cancelled = 0;
        long abandoned = 0;

        for (MatchScheduleFixture fixture : fixtures) {

            MatchFixtureStatus status =
                    fixture.getStatus();

            if (status == null) {

                throw conflict(
                        "Fixture status is missing for match "
                        + fixture.getMatchNumber()
                        + ".");
            }

            switch (status) {

                case SCHEDULED -> scheduled++;

                case IN_PROGRESS -> inProgress++;

                case COMPLETED -> completed++;

                case POSTPONED -> postponed++;

                case CANCELLED -> cancelled++;

                case ABANDONED -> abandoned++;
            }
        }

        return new LeagueCompletionResult(
                scheduleId,
                expectedMatches,
                fixtures.size(),
                scheduled,
                inProgress,
                completed,
                postponed,
                cancelled,
                abandoned);
    }

    // ==========================================
    // 12. NORMALIZED FIXTURE PAIR
    // ==========================================

    private record FixturePair(
            UUID groupId,
            UUID firstTeamId,
            UUID secondTeamId) {

        private static FixturePair of(
                UUID groupId,
                UUID homeTeamId,
                UUID awayTeamId) {

            if (homeTeamId.compareTo(awayTeamId) < 0) {

                return new FixturePair(
                        groupId,
                        homeTeamId,
                        awayTeamId);
            }

            return new FixturePair(
                    groupId,
                    awayTeamId,
                    homeTeamId);
        }
    }

    // ==========================================
    // 13. IMMUTABLE LEAGUE COMPLETION RESULT
    // ==========================================

    public record LeagueCompletionResult(

            UUID scheduleId,

            long expectedLeagueMatches,

            long generatedLeagueMatches,

            long scheduledMatches,

            long inProgressMatches,

            long completedMatches,

            long postponedMatches,

            long cancelledMatches,

            long abandonedMatches) {

        public long pendingMatches() {

            return generatedLeagueMatches
                    - completedMatches;
        }

        public boolean leagueCompleted() {

            return expectedLeagueMatches > 0
                    && generatedLeagueMatches
                            == expectedLeagueMatches
                    && completedMatches
                            == expectedLeagueMatches
                    && pendingMatches() == 0;
        }

        public double completionPercentage() {

            if (expectedLeagueMatches <= 0) {

                return 0.0;
            }

            return Math.round(
                    completedMatches
                    * 10000.0
                    / expectedLeagueMatches)
                    / 100.0;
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