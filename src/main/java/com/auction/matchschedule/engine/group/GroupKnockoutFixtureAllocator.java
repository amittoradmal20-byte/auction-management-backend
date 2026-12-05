package com.auction.matchschedule.engine.group;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import org.springframework.stereotype.Component;

import com.auction.matchschedule.engine.MatchTimeSlotGenerator.MatchTimeSlot;
import com.auction.matchschedule.engine.SchedulingCalendarConfig;
import com.auction.matchschedule.engine.group.model.AllocatedGroupFixture;
import com.auction.matchschedule.engine.group.model.GroupScheduleSimulationRequest;
import com.auction.matchschedule.engine.knockout.DynamicKnockoutBracketValidator;
import com.auction.matchschedule.engine.knockout.model.DynamicKnockoutBracketResult;
import com.auction.matchschedule.engine.knockout.model.DynamicKnockoutMatch;
import com.auction.matchschedule.engine.knockout.model.KnockoutParticipantSource;
import com.auction.matchschedule.enums.MatchStage;

/**
 * Allocates dynamic group knockout matches into available
 * calendar slots after completion of the league stage.
 *
 * Supports confirmed and deferred knockout mappings.
 *
 * Uses bracket dependencies instead of generating every
 * possible knockout outcome.
 */
@Component
public class GroupKnockoutFixtureAllocator {

    // ==========================================
    // 1. DEPENDENCIES
    // ==========================================

    private final DynamicKnockoutBracketValidator bracketValidator;

    // ==========================================
    // 2. CONSTRUCTOR
    // ==========================================

    public GroupKnockoutFixtureAllocator(
            DynamicKnockoutBracketValidator bracketValidator) {

        this.bracketValidator =
                Objects.requireNonNull(bracketValidator);
    }

    // ==========================================
    // 3. ALLOCATE GROUP KNOCKOUT FIXTURES
    // ==========================================

    public Map<Integer, MatchTimeSlot> allocate(
            GroupScheduleSimulationRequest request,
            DynamicKnockoutBracketResult bracketResult,
            List<AllocatedGroupFixture> leagueFixtures,
            List<MatchTimeSlot> availableSlots) {

        validateRequest(request, bracketResult);

        // League-only scheduling does not require
        // knockout fixture allocation.

        if (request.bracketRequest() == null) {

            return Map.of();
        }

        validateInputs(
                request,
                leagueFixtures,
                availableSlots
        );

        bracketValidator.validate(bracketResult);

        SchedulingCalendarConfig config =
                request.calendarConfig();

        // Find the actual completion time of all
        // allocated group league matches.

        LocalDateTime leagueCompletionTime =
                findLeagueCompletionTime(leagueFixtures);

        // Sort and validate all available calendar slots.

        List<MatchTimeSlot> orderedSlots =
                prepareCalendarSlots(availableSlots);

        // Identify slots already occupied by league matches.

        Set<MatchTimeSlot> occupiedSlots =
                collectLeagueOccupiedSlots(
                        leagueFixtures,
                        orderedSlots
                );

        // Process knockout matches in bracket order.

        List<DynamicKnockoutMatch> orderedMatches =
                bracketResult.matches().stream()
                        .sorted(
                                Comparator.comparingInt(
                                        DynamicKnockoutMatch
                                                ::bracketMatchNumber
                                )
                        )
                        .toList();

        Map<Integer, MatchTimeSlot> allocatedSlots =
                new LinkedHashMap<>();

        int nextSlotIndex = 0;

        // ==========================================
        // ALLOCATE EACH KNOCKOUT MATCH
        // ==========================================

        for (DynamicKnockoutMatch match : orderedMatches) {

            LocalDateTime earliestStart =
                    resolveEarliestStart(
                            request,
                            config,
                            match,
                            leagueCompletionTime,
                            allocatedSlots
                    );

            MatchTimeSlot selectedSlot = null;

            int selectedIndex = -1;

            for (int i = nextSlotIndex;
                    i < orderedSlots.size();
                    i++) {

                MatchTimeSlot candidate =
                        orderedSlots.get(i);

                // Do not reuse occupied calendar slots.

                if (occupiedSlots.contains(candidate)) {

                    continue;
                }

                // Respect league completion, participant
                // dependencies and configured rest periods.

                if (candidate.startDateTime()
                        .isBefore(earliestStart)) {

                    continue;
                }

                selectedSlot = candidate;

                selectedIndex = i;

                break;
            }

            // No valid slot found for this knockout match.

            if (selectedSlot == null) {

                throw new IllegalStateException(
                        "Unable to allocate knockout match "
                        + match.bracketMatchNumber()
                        + " (" + match.matchStage().name() + "). "
                        + "Earliest permitted start: "
                        + earliestStart
                        + ". Insufficient valid calendar slots "
                        + "for knockout dependencies or rest rules."
                );
            }

            allocatedSlots.put(
                    match.bracketMatchNumber(),
                    selectedSlot
            );

            occupiedSlots.add(selectedSlot);

            nextSlotIndex = selectedIndex + 1;
        }

        // Validate allocation completeness.

        validateAllocation(
                bracketResult,
                allocatedSlots
        );

        return Map.copyOf(allocatedSlots);
    }

    // ==========================================
    // 4. VALIDATE SIMULATION REQUEST
    // ==========================================

    private void validateRequest(
            GroupScheduleSimulationRequest request,
            DynamicKnockoutBracketResult bracketResult) {

        if (request == null) {

            throw new IllegalArgumentException(
                    "Group schedule simulation request is required."
            );
        }

        if (request.bracketRequest() == null) {

            if (bracketResult != null) {

                throw new IllegalArgumentException(
                        "Knockout bracket is not permitted "
                        + "for league-only scheduling."
                );
            }

            return;
        }

        if (bracketResult == null) {

            throw new IllegalArgumentException(
                    "Dynamic knockout bracket result is required."
            );
        }

        if (!request.bracketRequest()
                .equals(bracketResult.request())) {

            throw new IllegalArgumentException(
                    "Knockout bracket does not match "
                    + "the simulation request."
            );
        }
    }

    // ==========================================
    // 5. VALIDATE ALLOCATION INPUTS
    // ==========================================

    private void validateInputs(
            GroupScheduleSimulationRequest request,
            List<AllocatedGroupFixture> leagueFixtures,
            List<MatchTimeSlot> availableSlots) {

        if (leagueFixtures == null
                || leagueFixtures.isEmpty()) {

            throw new IllegalArgumentException(
                    "Allocated league fixtures are required "
                    + "before knockout allocation."
            );
        }

        if (leagueFixtures.stream()
                .anyMatch(Objects::isNull)) {

            throw new IllegalArgumentException(
                    "League fixtures cannot contain null values."
            );
        }

        if (leagueFixtures.size()
                != request.totalLeagueMatches()) {

            throw new IllegalArgumentException(
                    "Allocated league fixture count does not "
                    + "match the simulation request."
            );
        }

        if (availableSlots == null
                || availableSlots.isEmpty()) {

            throw new IllegalArgumentException(
                    "Available calendar slots are required."
            );
        }

        if (availableSlots.size() < request.totalMatches()) {

            throw new IllegalStateException(
                    "Insufficient calendar capacity. "
                    + "Required matches: "
                    + request.totalMatches()
                    + ", available slots: "
                    + availableSlots.size()
            );
        }

        SchedulingCalendarConfig config =
                request.calendarConfig();

        if (config.getMinimumRestMinutes() == null
                || config.getMinimumRestMinutes() < 0) {

            throw new IllegalArgumentException(
                    "Minimum rest minutes must be non-negative."
            );
        }
    }

    // ==========================================
    // 6. FIND LEAGUE COMPLETION TIME
    // ==========================================

    private LocalDateTime findLeagueCompletionTime(
            List<AllocatedGroupFixture> leagueFixtures) {

        return leagueFixtures.stream()
                .map(groupFixture ->
                        LocalDateTime.of(
                                groupFixture.fixture().matchDate(),
                                groupFixture.fixture().endTime()
                        )
                )
                .max(Comparator.naturalOrder())
                .orElseThrow(() ->
                        new IllegalStateException(
                                "Unable to determine "
                                + "league completion time."
                        )
                );
    }

    // ==========================================
    // 7. PREPARE AND VALIDATE CALENDAR SLOTS
    // ==========================================

    private List<MatchTimeSlot> prepareCalendarSlots(
            List<MatchTimeSlot> availableSlots) {

        Set<MatchTimeSlot> uniqueSlots =
                new HashSet<>();

        for (MatchTimeSlot slot : availableSlots) {

            if (slot == null
                    || slot.matchDate() == null
                    || slot.startTime() == null
                    || slot.endTime() == null
                    || slot.groundNumber() < 1
                    || !slot.endTime()
                            .isAfter(slot.startTime())) {

                throw new IllegalArgumentException(
                        "Invalid available calendar slot."
                );
            }

            if (!uniqueSlots.add(slot)) {

                throw new IllegalArgumentException(
                        "Duplicate available calendar slot."
                );
            }
        }

        List<MatchTimeSlot> orderedSlots =
                new ArrayList<>(availableSlots);

        orderedSlots.sort(
                Comparator.comparing(
                        MatchTimeSlot::matchDate
                )
                .thenComparing(
                        MatchTimeSlot::startTime
                )
                .thenComparingInt(
                        MatchTimeSlot::groundNumber
                )
        );

        // Validate that slots on the same ground
        // never overlap.

        Map<Integer, LocalDateTime> lastGroundEndTimes =
                new HashMap<>();

        for (MatchTimeSlot slot : orderedSlots) {

            LocalDateTime previousEnd =
                    lastGroundEndTimes.get(
                            slot.groundNumber()
                    );

            if (previousEnd != null
                    && slot.startDateTime()
                            .isBefore(previousEnd)) {

                throw new IllegalArgumentException(
                        "Overlapping calendar slots for ground "
                        + slot.groundNumber()
                );
            }

            lastGroundEndTimes.put(
                    slot.groundNumber(),
                    slot.endDateTime()
            );
        }

        return orderedSlots;
    }

    // ==========================================
    // 8. COLLECT LEAGUE OCCUPIED SLOTS
    // ==========================================

    private Set<MatchTimeSlot> collectLeagueOccupiedSlots(
            List<AllocatedGroupFixture> leagueFixtures,
            List<MatchTimeSlot> availableSlots) {

        Set<MatchTimeSlot> validSlots =
                new HashSet<>(availableSlots);

        Set<MatchTimeSlot> occupiedSlots =
                new HashSet<>();

        Set<Integer> matchNumbers =
                new HashSet<>();

        for (AllocatedGroupFixture groupFixture
                : leagueFixtures) {

            var fixture = groupFixture.fixture();

            if (fixture.matchNumber() < 1
                    || fixture.matchNumber()
                            > leagueFixtures.size()
                    || !matchNumbers.add(
                            fixture.matchNumber())) {

                throw new IllegalStateException(
                        "Invalid or duplicate league match number: "
                        + fixture.matchNumber()
                );
            }

            MatchTimeSlot occupiedSlot =
                    new MatchTimeSlot(
                            fixture.matchDate(),
                            fixture.startTime(),
                            fixture.endTime(),
                            fixture.groundNumber()
                    );

            if (!validSlots.contains(occupiedSlot)) {

                throw new IllegalStateException(
                        "League fixture is outside "
                        + "the available calendar."
                );
            }

            if (!occupiedSlots.add(occupiedSlot)) {

                throw new IllegalStateException(
                        "Multiple league fixtures occupy "
                        + "the same calendar slot."
                );
            }
        }

        return occupiedSlots;
    }

    // ==========================================
    // 9. RESOLVE EARLIEST MATCH START
    // ==========================================

    private LocalDateTime resolveEarliestStart(
            GroupScheduleSimulationRequest request,
            SchedulingCalendarConfig config,
            DynamicKnockoutMatch match,
            LocalDateTime leagueCompletionTime,
            Map<Integer, MatchTimeSlot> allocatedSlots) {

        int stageRestMinutes =
                resolveStageRestMinutes(
                        request,
                        config,
                        match.matchStage()
                );

        // First-round participants may be unresolved
        // when knockout mapping is deferred.

        if (match.roundNumber() == 1) {

            int transitionGapMinutes =
                    resolveLeagueToKnockoutGap(
                            request,
                            config
                    );

            int requiredGap =
                    Math.max(
                            transitionGapMinutes,
                            stageRestMinutes
                    );

            return leagueCompletionTime.plusMinutes(
                    requiredGap
            );
        }

        // Later knockout rounds depend on the
        // completion of their predecessor matches.

        LocalDateTime homeAvailableTime =
                resolveParticipantAvailableTime(
                        match.homeSource(),
                        allocatedSlots,
                        stageRestMinutes
                );

        LocalDateTime awayAvailableTime =
                resolveParticipantAvailableTime(
                        match.awaySource(),
                        allocatedSlots,
                        stageRestMinutes
                );

        return homeAvailableTime.isAfter(awayAvailableTime)
                ? homeAvailableTime
                : awayAvailableTime;
    }

    // ==========================================
    // 10. RESOLVE PARTICIPANT AVAILABILITY
    // ==========================================

    private LocalDateTime resolveParticipantAvailableTime(
            KnockoutParticipantSource source,
            Map<Integer, MatchTimeSlot> allocatedSlots,
            int restMinutes) {

        if (source == null
                || source.sourceMatchNumber() == null) {

            throw new IllegalStateException(
                    "Dependent knockout match requires "
                    + "a valid predecessor match."
            );
        }

        Integer sourceMatchNumber =
                source.sourceMatchNumber();

        MatchTimeSlot predecessorSlot =
                allocatedSlots.get(sourceMatchNumber);

        if (predecessorSlot == null) {

            throw new IllegalStateException(
                    "Knockout predecessor match "
                    + sourceMatchNumber
                    + " has not been allocated."
            );
        }

        return predecessorSlot.endDateTime()
                .plusMinutes(restMinutes);
    }

    // ==========================================
    // 11. RESOLVE STAGE-SPECIFIC REST
    // ==========================================

    private int resolveStageRestMinutes(
            GroupScheduleSimulationRequest request,
            SchedulingCalendarConfig config,
            MatchStage stage) {

        int defaultRestMinutes =
                config.getMinimumRestMinutes();

        if (!request.stageSpecificRestEnabled()) {

            return defaultRestMinutes;
        }

        return request.stageRestMinutes()
                .getOrDefault(
                        stage,
                        defaultRestMinutes
                );
    }

    // ==========================================
    // 12. RESOLVE LEAGUE-TO-KNOCKOUT GAP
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
    // 13. VALIDATE FINAL KNOCKOUT ALLOCATION
    // ==========================================

    private void validateAllocation(
            DynamicKnockoutBracketResult bracketResult,
            Map<Integer, MatchTimeSlot> allocatedSlots) {

        if (allocatedSlots.size()
                != bracketResult.totalMatches()) {

            throw new IllegalStateException(
                    "Allocated knockout match count "
                    + "does not match the bracket."
            );
        }

        Set<MatchTimeSlot> uniqueSlots =
                new HashSet<>();

        for (DynamicKnockoutMatch match
                : bracketResult.matches()) {

            MatchTimeSlot slot =
                    allocatedSlots.get(
                            match.bracketMatchNumber()
                    );

            if (slot == null) {

                throw new IllegalStateException(
                        "Missing calendar allocation for "
                        + "knockout match "
                        + match.bracketMatchNumber()
                );
            }

            if (!uniqueSlots.add(slot)) {

                throw new IllegalStateException(
                        "Multiple knockout matches occupy "
                        + "the same calendar slot."
                );
            }
        }
    }
}