package com.auction.matchschedule.engine.group;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

import org.springframework.stereotype.Component;

import com.auction.matchschedule.engine.MatchTimeSlotGenerator.MatchTimeSlot;
import com.auction.matchschedule.engine.SchedulingCalendarConfig;
import com.auction.matchschedule.engine.group.model.AllocatedGroupFixture;
import com.auction.matchschedule.engine.group.model.GroupScheduleSimulationRequest;
import com.auction.matchschedule.engine.group.model.GroupScheduleSimulationResult;
import com.auction.matchschedule.engine.knockout.DynamicKnockoutBracketValidator;
import com.auction.matchschedule.engine.knockout.model.DynamicKnockoutMatch;
import com.auction.matchschedule.engine.knockout.model.KnockoutParticipantSource;
import com.auction.matchschedule.enums.MatchStage;

/**
 * Independently validates the complete group-based
 * match schedule simulation result.
 *
 * Validates:
 *
 * 1. Schedule completeness.
 * 2. Group membership and league pairings.
 * 3. Calendar dates and available slots.
 * 4. Ground availability.
 * 5. League team availability.
 * 6. League fairness constraints.
 * 7. Dynamic knockout bracket dependencies.
 * 8. League-to-knockout transition.
 * 9. Stage-specific knockout rest periods.
 * 10. Global fixture numbering.
 */
@Component
public class GroupScheduleSimulationValidator {

    // ==========================================
    // 1. DEPENDENCIES
    // ==========================================

    private final GroupLeaguePairingValidator pairingValidator;

    private final DynamicKnockoutBracketValidator bracketValidator;

    private final GroupScheduleCapacityCalculator capacityCalculator;

    // ==========================================
    // 2. CONSTRUCTOR
    // ==========================================

    public GroupScheduleSimulationValidator(
            GroupLeaguePairingValidator pairingValidator,
            DynamicKnockoutBracketValidator bracketValidator,
            GroupScheduleCapacityCalculator capacityCalculator) {

        this.pairingValidator =
                Objects.requireNonNull(pairingValidator);

        this.bracketValidator =
                Objects.requireNonNull(bracketValidator);

        this.capacityCalculator =
                Objects.requireNonNull(capacityCalculator);
    }

    // ==========================================
    // 3. VALIDATE COMPLETE SIMULATION
    // ==========================================

    public void validate(
            GroupScheduleSimulationResult result) {

        if (result == null) {

            throw new IllegalArgumentException(
                    "Group schedule simulation result is required."
            );
        }

        GroupScheduleSimulationRequest request =
                result.request();

        SchedulingCalendarConfig config =
                request.calendarConfig();

        // STEP 1: Validate expected fixture counts.

        validateMatchCounts(result);

        // STEP 2: Validate original group pairings.

        pairingValidator.validate(
                request.pairingRequest(),
                result.pairingResult()
        );

        // STEP 3: Validate calendar configuration
        // and generated calendar slots.

        validateCalendar(result);

        // STEP 4: Validate allocated league pairings.

        validateLeaguePairings(result);

        // STEP 5: Validate occupied slots and grounds.

        validateGroundAvailability(result);

        // STEP 6: Validate league fairness constraints.

        validateLeagueFairness(
                result,
                config
        );

        // STEP 7: Validate optional knockout allocation.

        validateKnockoutFixtures(
                result,
                config
        );

        // STEP 8: Validate global fixture numbering.

        validateGlobalMatchNumbers(result);
    }

    // ==========================================
    // 4. VALIDATE EXPECTED MATCH COUNTS
    // ==========================================

    private void validateMatchCounts(
            GroupScheduleSimulationResult result) {

        GroupScheduleSimulationRequest request =
                result.request();

        require(
                result.totalLeagueMatches()
                        == request.totalLeagueMatches(),
                "Allocated league match count is incorrect."
        );

        require(
                result.totalKnockoutMatches()
                        == request.totalKnockoutMatches(),
                "Allocated knockout match count is incorrect."
        );

        require(
                result.totalMatches()
                        == request.totalMatches(),
                "Total allocated match count is incorrect."
        );

        require(
                result.totalLeagueMatches() > 0,
                "At least one league fixture is required."
        );
    }

    // ==========================================
    // 5. VALIDATE CALENDAR CONFIGURATION
    // ==========================================

    private void validateCalendar(
            GroupScheduleSimulationResult result) {

        // Regenerate the expected calendar independently
        // using the original simulation configuration.

        var expectedCapacity =
                capacityCalculator.calculate(
                        result.request()
                );

        require(
                expectedCapacity.sufficientCapacity(),
                "Insufficient calendar capacity."
        );

        require(
                expectedCapacity.playingDates()
                        .equals(result.playingDates()),
                "Playing dates do not match "
                        + "the calendar configuration."
        );

        require(
                expectedCapacity.availableSlots()
                        .equals(result.availableSlots()),
                "Available slots do not match "
                        + "the calendar configuration."
        );

        Set<LocalDate> uniqueDates =
                new HashSet<>(result.playingDates());

        require(
                uniqueDates.size()
                        == result.playingDates().size(),
                "Duplicate playing dates detected."
        );

        Set<MatchTimeSlot> uniqueSlots =
                new HashSet<>(result.availableSlots());

        require(
                uniqueSlots.size()
                        == result.availableSlots().size(),
                "Duplicate calendar slots detected."
        );
    }

    // ==========================================
    // 6. VALIDATE ALLOCATED LEAGUE PAIRINGS
    // ==========================================

    private void validateLeaguePairings(
            GroupScheduleSimulationResult result) {

        Set<PairingIdentity> expectedPairings =
                new HashSet<>();

        // Build the expected pairing identities.

        for (var pairing
                : result.pairingResult().pairings()) {

            PairingIdentity identity =
                    new PairingIdentity(
                            pairing.groupId(),
                            pairing.roundNumber(),
                            pairing.homeTeamId(),
                            pairing.awayTeamId()
                    );

            require(
                    expectedPairings.add(identity),
                    "Duplicate generated league pairing."
            );
        }

        // Match every allocated fixture against
        // its original generated pairing.

        for (AllocatedGroupFixture groupFixture
                : result.leagueFixtures()) {

            var fixture = groupFixture.fixture();

            PairingIdentity identity =
                    new PairingIdentity(
                            groupFixture.groupId(),
                            fixture.roundNumber(),
                            fixture.homeTournamentTeamId(),
                            fixture.awayTournamentTeamId()
                    );

            require(
                    expectedPairings.remove(identity),
                    "Unexpected or duplicate league fixture "
                            + fixture.matchNumber()
            );
        }

        require(
                expectedPairings.isEmpty(),
                "One or more generated league pairings "
                        + "were not allocated."
        );
    }

    // ==========================================
    // 7. VALIDATE GROUND AVAILABILITY
    // ==========================================

    private void validateGroundAvailability(
            GroupScheduleSimulationResult result) {

        Set<MatchTimeSlot> availableSlots =
                new HashSet<>(result.availableSlots());

        Set<MatchTimeSlot> occupiedSlots =
                new HashSet<>();

        // Collect occupied league slots.

        for (AllocatedGroupFixture groupFixture
                : result.leagueFixtures()) {

            MatchTimeSlot slot =
                    toCalendarSlot(groupFixture);

            validateOccupiedSlot(
                    slot,
                    availableSlots,
                    occupiedSlots
            );
        }

        // Collect occupied knockout slots.

        for (MatchTimeSlot slot
                : result.knockoutSlots().values()) {

            validateOccupiedSlot(
                    slot,
                    availableSlots,
                    occupiedSlots
            );
        }

        // Sort all occupied slots chronologically.

        List<MatchTimeSlot> orderedSlots =
                occupiedSlots.stream()
                        .sorted(
                                Comparator.comparing(
                                        MatchTimeSlot::startDateTime
                                )
                                .thenComparingInt(
                                        MatchTimeSlot::groundNumber
                                )
                        )
                        .toList();

        Map<Integer, LocalDateTime> lastGroundEndTimes =
                new HashMap<>();

        // Validate ground availability across
        // both league and knockout stages.

        for (MatchTimeSlot slot : orderedSlots) {

            LocalDateTime previousEnd =
                    lastGroundEndTimes.get(
                            slot.groundNumber()
                    );

            require(
                    previousEnd == null
                            || !slot.startDateTime()
                                    .isBefore(previousEnd),
                    "Overlapping fixtures detected on ground "
                            + slot.groundNumber()
                            + " at "
                            + slot.startDateTime()
            );

            lastGroundEndTimes.put(
                    slot.groundNumber(),
                    slot.endDateTime()
            );
        }
    }

    // ==========================================
    // 8. VALIDATE OCCUPIED CALENDAR SLOT
    // ==========================================

    private void validateOccupiedSlot(
            MatchTimeSlot slot,
            Set<MatchTimeSlot> availableSlots,
            Set<MatchTimeSlot> occupiedSlots) {

        require(
                slot != null,
                "Allocated calendar slot is required."
        );

        require(
                availableSlots.contains(slot),
                "Allocated fixture is outside "
                        + "the permitted calendar."
        );

        require(
                occupiedSlots.add(slot),
                "Multiple fixtures occupy "
                        + "the same calendar slot."
        );
    }

    // ==========================================
    // 9. VALIDATE LEAGUE FAIRNESS
    // ==========================================

    private void validateLeagueFairness(
            GroupScheduleSimulationResult result,
            SchedulingCalendarConfig config) {

        List<AllocatedGroupFixture> orderedFixtures =
                result.leagueFixtures().stream()
                        .sorted(
                                Comparator.comparingInt(
                                        AllocatedGroupFixture::matchNumber
                                )
                        )
                        .toList();

        Map<UUID, LocalDateTime> lastTeamEndTimes =
                new HashMap<>();

        Map<UUID, Integer> lastTeamMatchNumbers =
                new HashMap<>();

        Map<UUID, Map<LocalDate, Integer>> dailyTeamMatches =
                new HashMap<>();

        LocalDateTime previousMatchStart = null;

        for (AllocatedGroupFixture groupFixture
                : orderedFixtures) {

            var fixture = groupFixture.fixture();

            MatchTimeSlot slot =
                    toCalendarSlot(groupFixture);

            // Match numbering must follow
            // chronological allocation order.

            require(
                    previousMatchStart == null
                            || !slot.startDateTime()
                                    .isBefore(previousMatchStart),
                    "League fixture numbering is not chronological."
            );

            previousMatchStart =
                    slot.startDateTime();

            // Validate home team availability.

            validateTeamAppearance(
                    fixture.homeTournamentTeamId(),
                    fixture.matchNumber(),
                    slot,
                    config,
                    lastTeamEndTimes,
                    lastTeamMatchNumbers,
                    dailyTeamMatches
            );

            // Validate away team availability.

            validateTeamAppearance(
                    fixture.awayTournamentTeamId(),
                    fixture.matchNumber(),
                    slot,
                    config,
                    lastTeamEndTimes,
                    lastTeamMatchNumbers,
                    dailyTeamMatches
            );
        }
    }

    // ==========================================
    // 10. VALIDATE INDIVIDUAL TEAM APPEARANCE
    // ==========================================

    private void validateTeamAppearance(
            UUID teamId,
            int matchNumber,
            MatchTimeSlot slot,
            SchedulingCalendarConfig config,
            Map<UUID, LocalDateTime> lastTeamEndTimes,
            Map<UUID, Integer> lastTeamMatchNumbers,
            Map<UUID, Map<LocalDate, Integer>> dailyTeamMatches) {

        LocalDateTime previousEnd =
                lastTeamEndTimes.get(teamId);

        // Validate match overlap and minimum rest.

        if (previousEnd != null) {

            LocalDateTime earliestNextStart =
                    previousEnd.plusMinutes(
                            config.getMinimumRestMinutes()
                    );

            require(
                    !slot.startDateTime()
                            .isBefore(earliestNextStart),
                    "Minimum rest violation for team "
                            + teamId
                            + " at match "
                            + matchNumber
            );
        }

        // Validate minimum intervening matches.

        Integer previousMatchNumber =
                lastTeamMatchNumbers.get(teamId);

        if (previousMatchNumber != null) {

            int interveningMatches =
                    matchNumber - previousMatchNumber - 1;

            require(
                    interveningMatches
                            >= config
                                    .getMinimumMatchesBetweenAppearances(),
                    "Minimum matches-between-appearances "
                            + "violation for team "
                            + teamId
                            + " at match "
                            + matchNumber
            );
        }

        // Validate maximum matches per team per day.

        int matchesToday =
                dailyTeamMatches
                        .computeIfAbsent(
                                teamId,
                                key -> new HashMap<>()
                        )
                        .merge(
                                slot.matchDate(),
                                1,
                                Integer::sum
                        );

        require(
                matchesToday
                        <= config.getMaxMatchesPerTeamPerDay(),
                "Maximum daily match limit exceeded "
                        + "for team "
                        + teamId
                        + " on "
                        + slot.matchDate()
        );

        // Update team appearance history.

        lastTeamEndTimes.put(
                teamId,
                slot.endDateTime()
        );

        lastTeamMatchNumbers.put(
                teamId,
                matchNumber
        );
    }

    // ==========================================
    // 11. VALIDATE KNOCKOUT FIXTURES
    // ==========================================

    private void validateKnockoutFixtures(
            GroupScheduleSimulationResult result,
            SchedulingCalendarConfig config) {

        GroupScheduleSimulationRequest request =
                result.request();

        // League-only simulation.

        if (request.bracketRequest() == null) {

            require(
                    result.bracketResult() == null,
                    "League-only schedule contains "
                            + "a knockout bracket."
            );

            require(
                    result.knockoutSlots().isEmpty(),
                    "League-only schedule contains "
                            + "knockout fixtures."
            );

            return;
        }

        require(
                result.bracketResult() != null,
                "Knockout bracket is missing."
        );

        require(
                request.bracketRequest()
                        .equals(result.bracketResult().request()),
                "Knockout bracket configuration mismatch."
        );

        // Validate the complete bracket topology.

        bracketValidator.validate(
                result.bracketResult()
        );

        LocalDateTime leagueCompletionTime =
                findLeagueCompletionTime(result);

        List<DynamicKnockoutMatch> orderedMatches =
                result.bracketResult().matches().stream()
                        .sorted(
                                Comparator.comparingInt(
                                        DynamicKnockoutMatch
                                                ::bracketMatchNumber
                                )
                        )
                        .toList();

        LocalDateTime previousMatchStart = null;

        for (DynamicKnockoutMatch match
                : orderedMatches) {

            MatchTimeSlot slot =
                    result.knockoutSlots().get(
                            match.bracketMatchNumber()
                    );

            require(
                    slot != null,
                    "Missing knockout calendar allocation "
                            + "for bracket match "
                            + match.bracketMatchNumber()
            );

            require(
                    previousMatchStart == null
                            || !slot.startDateTime()
                                    .isBefore(previousMatchStart),
                    "Knockout fixture numbering "
                            + "is not chronological."
            );

            previousMatchStart =
                    slot.startDateTime();

            int stageRestMinutes =
                    resolveStageRestMinutes(
                            request,
                            config,
                            match.matchStage()
                    );

            // First-round knockout matches must
            // respect league completion and rest.

            if (match.roundNumber() == 1) {

                validateLeagueToKnockoutTransition(
                        request,
                        config,
                        match,
                        slot,
                        leagueCompletionTime,
                        stageRestMinutes
                );

                continue;
            }

            // Later knockout matches must respect
            // both predecessor match dependencies.

            validateKnockoutDependency(
                    match,
                    match.homeSource(),
                    slot,
                    result.knockoutSlots(),
                    stageRestMinutes
            );

            validateKnockoutDependency(
                    match,
                    match.awaySource(),
                    slot,
                    result.knockoutSlots(),
                    stageRestMinutes
            );
        }
    }

    // ==========================================
    // 12. FIND LEAGUE COMPLETION TIME
    // ==========================================

    private LocalDateTime findLeagueCompletionTime(
            GroupScheduleSimulationResult result) {

        return result.leagueFixtures().stream()
                .map(this::toCalendarSlot)
                .map(MatchTimeSlot::endDateTime)
                .max(Comparator.naturalOrder())
                .orElseThrow(() ->
                        new IllegalStateException(
                                "Unable to determine "
                                        + "league completion time."
                        )
                );
    }

    // ==========================================
    // 13. VALIDATE LEAGUE-TO-KNOCKOUT TRANSITION
    // ==========================================

    private void validateLeagueToKnockoutTransition(
            GroupScheduleSimulationRequest request,
            SchedulingCalendarConfig config,
            DynamicKnockoutMatch match,
            MatchTimeSlot slot,
            LocalDateTime leagueCompletionTime,
            int stageRestMinutes) {

        int transitionGap =
                resolveLeagueToKnockoutGap(
                        request,
                        config
                );

        int requiredGap =
                Math.max(
                        transitionGap,
                        stageRestMinutes
                );

        LocalDateTime earliestStart =
                leagueCompletionTime.plusMinutes(
                        requiredGap
                );

        require(
                !slot.startDateTime()
                        .isBefore(earliestStart),
                "League-to-knockout rest violation "
                        + "at bracket match "
                        + match.bracketMatchNumber()
                        + ". Earliest permitted start: "
                        + earliestStart
        );
    }

    // ==========================================
    // 14. VALIDATE KNOCKOUT DEPENDENCY
    // ==========================================

    private void validateKnockoutDependency(
            DynamicKnockoutMatch match,
            KnockoutParticipantSource source,
            MatchTimeSlot currentSlot,
            Map<Integer, MatchTimeSlot> knockoutSlots,
            int restMinutes) {

        require(
                source != null
                        && source.sourceMatchNumber() != null,
                "Missing knockout participant dependency "
                        + "at bracket match "
                        + match.bracketMatchNumber()
        );

        int predecessorMatchNumber =
                source.sourceMatchNumber();

        require(
                predecessorMatchNumber
                        < match.bracketMatchNumber(),
                "Invalid knockout predecessor match number."
        );

        MatchTimeSlot predecessorSlot =
                knockoutSlots.get(
                        predecessorMatchNumber
                );

        require(
                predecessorSlot != null,
                "Missing predecessor calendar allocation "
                        + "for bracket match "
                        + predecessorMatchNumber
        );

        LocalDateTime earliestStart =
                predecessorSlot.endDateTime()
                        .plusMinutes(restMinutes);

        require(
                !currentSlot.startDateTime()
                        .isBefore(earliestStart),
                "Knockout dependency or stage rest violation "
                        + "at bracket match "
                        + match.bracketMatchNumber()
                        + ". Predecessor match: "
                        + predecessorMatchNumber
                        + ". Earliest permitted start: "
                        + earliestStart
        );
    }

    // ==========================================
    // 15. RESOLVE STAGE-SPECIFIC REST
    // ==========================================

    private int resolveStageRestMinutes(
            GroupScheduleSimulationRequest request,
            SchedulingCalendarConfig config,
            MatchStage stage) {

        int defaultRest =
                config.getMinimumRestMinutes();

        if (!request.stageSpecificRestEnabled()) {

            return defaultRest;
        }

        return request.stageRestMinutes()
                .getOrDefault(
                        stage,
                        defaultRest
                );
    }

    // ==========================================
    // 16. RESOLVE LEAGUE-TO-KNOCKOUT GAP
    // ==========================================

    private int resolveLeagueToKnockoutGap(
            GroupScheduleSimulationRequest request,
            SchedulingCalendarConfig config) {

        if (request.stageSpecificRestEnabled()
                && request.leagueToKnockoutGapMinutes()
                        != null) {

            return request.leagueToKnockoutGapMinutes();
        }

        return config.getMinimumRestMinutes();
    }

    // ==========================================
    // 17. VALIDATE GLOBAL MATCH NUMBERING
    // ==========================================

    private void validateGlobalMatchNumbers(
            GroupScheduleSimulationResult result) {

        Set<Integer> globalMatchNumbers =
                new HashSet<>();

        int totalLeagueMatches =
                result.totalLeagueMatches();

        int totalMatches =
                result.totalMatches();

        // Validate league match numbers.

        for (AllocatedGroupFixture groupFixture
                : result.leagueFixtures()) {

            int matchNumber =
                    groupFixture.matchNumber();

            require(
                    matchNumber >= 1
                            && matchNumber <= totalLeagueMatches,
                    "Invalid league match number: "
                            + matchNumber
            );

            require(
                    globalMatchNumbers.add(matchNumber),
                    "Duplicate global match number: "
                            + matchNumber
            );
        }

        // Validate knockout global match numbers.

        for (Integer bracketMatchNumber
                : result.knockoutSlots().keySet()) {

            int globalMatchNumber =
                    result.globalKnockoutMatchNumber(
                            bracketMatchNumber
                    );

            require(
                    globalMatchNumber > totalLeagueMatches
                            && globalMatchNumber <= totalMatches,
                    "Invalid global knockout match number: "
                            + globalMatchNumber
            );

            require(
                    globalMatchNumbers.add(globalMatchNumber),
                    "Duplicate global match number: "
                            + globalMatchNumber
            );
        }

        // Validate completeness.

        require(
                globalMatchNumbers.size() == totalMatches,
                "Global match numbering is incomplete."
        );

        for (int matchNumber = 1;
                matchNumber <= totalMatches;
                matchNumber++) {

            require(
                    globalMatchNumbers.contains(matchNumber),
                    "Missing global match number: "
                            + matchNumber
            );
        }
    }

    // ==========================================
    // 18. CONVERT LEAGUE FIXTURE TO CALENDAR SLOT
    // ==========================================

    private MatchTimeSlot toCalendarSlot(
            AllocatedGroupFixture groupFixture) {

        var fixture = groupFixture.fixture();

        return new MatchTimeSlot(
                fixture.matchDate(),
                fixture.startTime(),
                fixture.endTime(),
                fixture.groundNumber()
        );
    }

    // ==========================================
    // 19. COMMON VALIDATION HELPER
    // ==========================================

    private void require(
            boolean condition,
            String message) {

        if (!condition) {

            throw new IllegalStateException(message);
        }
    }

    // ==========================================
    // 20. LEAGUE PAIRING IDENTITY
    // ==========================================

    private record PairingIdentity(

            UUID groupId,

            int roundNumber,

            UUID homeTeamId,

            UUID awayTeamId

    ) {
    }
}