package com.auction.matchschedule.engine.group;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

import org.springframework.stereotype.Component;

import com.auction.matchschedule.engine.CalendarFixtureAllocator;
import com.auction.matchschedule.engine.CalendarFixtureAllocator.AllocatedFixture;
import com.auction.matchschedule.engine.MatchTimeSlotGenerator.MatchTimeSlot;
import com.auction.matchschedule.engine.RoundRobinGenerator.RoundRobinMatch;
import com.auction.matchschedule.engine.SchedulingCalendarConfig;
import com.auction.matchschedule.engine.group.model.AllocatedGroupFixture;
import com.auction.matchschedule.engine.group.model.GroupLeaguePairing;

/**
 * Allocates ordered group league pairings into available
 * calendar slots while preserving group identity.
 *
 * All groups share the same calendar allocation process.
 * Existing calendar fairness and rest constraints are reused.
 */
@Component
public class GroupLeagueFixtureAllocator {

    // ==========================================
    // 1. DEPENDENCIES
    // ==========================================

    private final CalendarFixtureAllocator calendarFixtureAllocator;

    private final GroupLeaguePairingValidator groupLeaguePairingValidator;

    // ==========================================
    // 2. CONSTRUCTOR
    // ==========================================

    public GroupLeagueFixtureAllocator(
            CalendarFixtureAllocator calendarFixtureAllocator,
            GroupLeaguePairingValidator groupLeaguePairingValidator) {

        this.calendarFixtureAllocator =
                Objects.requireNonNull(calendarFixtureAllocator);

        this.groupLeaguePairingValidator =
                Objects.requireNonNull(groupLeaguePairingValidator);
    }

    // ==========================================
    // 3. ALLOCATE GROUP LEAGUE FIXTURES
    // ==========================================

    public List<AllocatedGroupFixture> allocate(
            GroupLeaguePairingResult pairingResult,
            List<GroupLeaguePairing> orderedPairings,
            List<MatchTimeSlot> availableSlots,
            SchedulingCalendarConfig config) {

        validateInputs(
                pairingResult,
                orderedPairings,
                availableSlots,
                config
        );

        // Validate that the ordered collection contains
        // exactly the original group league pairings.
        validateOrderedPairings(
                pairingResult,
                orderedPairings
        );

        // Convert group-aware pairings into the existing
        // calendar allocator's input model.
        List<RoundRobinMatch> orderedMatches =
                extractRoundRobinMatches(orderedPairings);

        // Allocate all group matches together using
        // the shared calendar and fairness constraints.
        List<AllocatedFixture> allocatedFixtures =
                calendarFixtureAllocator.allocate(
                        orderedMatches,
                        availableSlots,
                        config
                );

        // Restore group identity after calendar allocation.
        List<AllocatedGroupFixture> groupFixtures =
                restoreGroupIdentity(
                        orderedPairings,
                        allocatedFixtures
                );

        // Validate final allocation integrity.
        validateAllocatedFixtures(
                groupFixtures,
                availableSlots,
                pairingResult.totalLeagueMatches()
        );

        return List.copyOf(groupFixtures);
    }

    // ==========================================
    // 4. VALIDATE ALLOCATION INPUTS
    // ==========================================

    private void validateInputs(
            GroupLeaguePairingResult pairingResult,
            List<GroupLeaguePairing> orderedPairings,
            List<MatchTimeSlot> availableSlots,
            SchedulingCalendarConfig config) {

        if (pairingResult == null) {

            throw new IllegalArgumentException(
                    "Group league pairing result is required."
            );
        }

        if (orderedPairings == null
                || orderedPairings.isEmpty()) {

            throw new IllegalArgumentException(
                    "Ordered group league pairings are required."
            );
        }

        if (orderedPairings.stream()
                .anyMatch(Objects::isNull)) {

            throw new IllegalArgumentException(
                    "Ordered pairings cannot contain null values."
            );
        }

        if (availableSlots == null
                || availableSlots.isEmpty()) {

            throw new IllegalArgumentException(
                    "Available calendar slots are required."
            );
        }

        if (config == null) {

            throw new IllegalArgumentException(
                    "Scheduling calendar configuration is required."
            );
        }

        if (orderedPairings.size()
                != pairingResult.totalLeagueMatches()) {

            throw new IllegalArgumentException(
                    "Ordered pairing count differs from "
                    + "the generated league pairing count."
            );
        }

        if (orderedPairings.size() > availableSlots.size()) {

            throw new IllegalStateException(
                    "Insufficient calendar capacity. Required league "
                    + "matches: " + orderedPairings.size()
                    + ", available slots: " + availableSlots.size()
            );
        }

        validateCalendarSlots(availableSlots);
    }

    // ==========================================
    // 5. VALIDATE ORDERED GROUP PAIRINGS
    // ==========================================

    private void validateOrderedPairings(
            GroupLeaguePairingResult pairingResult,
            List<GroupLeaguePairing> orderedPairings) {

        GroupLeaguePairingRequest originalRequest =
                new GroupLeaguePairingRequest(
                        pairingResult.tournamentId(),
                        pairingResult.groupConfigurationId(),
                        pairingResult.groupConfigurationVersion(),
                        pairingResult.randomSeed(),
                        pairingResult.randomizedGroups()
                );

        // Reuse existing group membership, round,
        // duplicate pairing and completeness validation.
        groupLeaguePairingValidator.validate(
                originalRequest,
                pairingResult
        );

        Set<PairingIdentity> expectedPairings =
                new HashSet<>();

        for (GroupLeaguePairing pairing
                : pairingResult.pairings()) {

            if (!expectedPairings.add(
                    createPairingIdentity(pairing))) {

                throw new IllegalStateException(
                        "Duplicate generated group league pairing."
                );
            }
        }

        // Every ordered pairing must correspond to exactly
        // one original pairing, including home/away and round.
        for (GroupLeaguePairing pairing : orderedPairings) {

            PairingIdentity identity =
                    createPairingIdentity(pairing);

            if (!expectedPairings.remove(identity)) {

                throw new IllegalArgumentException(
                        "Unexpected or duplicate ordered pairing "
                        + "for group: " + pairing.groupId()
                );
            }
        }

        if (!expectedPairings.isEmpty()) {

            throw new IllegalArgumentException(
                    "One or more generated group pairings "
                    + "are missing from the ordered collection."
            );
        }
    }

    // ==========================================
    // 6. EXTRACT ROUND ROBIN MATCHES
    // ==========================================

    private List<RoundRobinMatch> extractRoundRobinMatches(
            List<GroupLeaguePairing> orderedPairings) {

        return orderedPairings.stream()
                .map(GroupLeaguePairing::roundRobinMatch)
                .toList();
    }

    // ==========================================
    // 7. RESTORE GROUP IDENTITY
    // ==========================================

    private List<AllocatedGroupFixture> restoreGroupIdentity(
            List<GroupLeaguePairing> orderedPairings,
            List<AllocatedFixture> allocatedFixtures) {

        if (allocatedFixtures == null
                || allocatedFixtures.size()
                        != orderedPairings.size()) {

            throw new IllegalStateException(
                    "Calendar allocation returned an "
                    + "unexpected fixture count."
            );
        }

        List<AllocatedGroupFixture> groupFixtures =
                new ArrayList<>(allocatedFixtures.size());

        for (int i = 0; i < allocatedFixtures.size(); i++) {

            GroupLeaguePairing pairing =
                    orderedPairings.get(i);

            AllocatedFixture fixture =
                    allocatedFixtures.get(i);

            validateFixtureIdentity(
                    pairing,
                    fixture,
                    i + 1
            );

            groupFixtures.add(
                    new AllocatedGroupFixture(
                            pairing.groupId(),
                            fixture
                    )
            );
        }

        return groupFixtures;
    }

    // ==========================================
    // 8. VALIDATE FIXTURE IDENTITY
    // ==========================================

    private void validateFixtureIdentity(
            GroupLeaguePairing pairing,
            AllocatedFixture fixture,
            int expectedMatchNumber) {

        if (fixture == null) {

            throw new IllegalStateException(
                    "Calendar allocator returned a null fixture."
            );
        }

        if (fixture.matchNumber() != expectedMatchNumber) {

            throw new IllegalStateException(
                    "Unexpected allocated match number. Expected: "
                    + expectedMatchNumber
                    + ", actual: " + fixture.matchNumber()
            );
        }

        if (fixture.roundNumber() != pairing.roundNumber()
                || !pairing.homeTeamId().equals(
                        fixture.homeTournamentTeamId())
                || !pairing.awayTeamId().equals(
                        fixture.awayTournamentTeamId())) {

            throw new IllegalStateException(
                    "Allocated fixture does not match "
                    + "the original group pairing at match "
                    + expectedMatchNumber
            );
        }
    }

    // ==========================================
    // 9. VALIDATE AVAILABLE CALENDAR SLOTS
    // ==========================================

    private void validateCalendarSlots(
            List<MatchTimeSlot> availableSlots) {

        Set<MatchTimeSlot> uniqueSlots =
                new HashSet<>();

        Comparator<MatchTimeSlot> slotComparator =
                Comparator.comparing(MatchTimeSlot::matchDate)
                        .thenComparing(MatchTimeSlot::startTime)
                        .thenComparingInt(
                                MatchTimeSlot::groundNumber);

        MatchTimeSlot previousSlot = null;

        java.util.Map<Integer, java.time.LocalDateTime>
                lastGroundEndTimes = new java.util.HashMap<>();

        for (MatchTimeSlot slot : availableSlots) {

            if (slot == null
                    || slot.matchDate() == null
                    || slot.startTime() == null
                    || slot.endTime() == null
                    || slot.groundNumber() < 1
                    || !slot.endTime().isAfter(slot.startTime())) {

                throw new IllegalArgumentException(
                        "Invalid available calendar slot."
                );
            }

            if (!uniqueSlots.add(slot)) {

                throw new IllegalArgumentException(
                        "Duplicate available calendar slot."
                );
            }

            if (previousSlot != null
                    && slotComparator.compare(
                            previousSlot, slot) > 0) {

                throw new IllegalArgumentException(
                        "Calendar slots must be in chronological "
                        + "date, time and ground order."
                );
            }

            java.time.LocalDateTime previousGroundEnd =
                    lastGroundEndTimes.get(slot.groundNumber());

            if (previousGroundEnd != null
                    && slot.startDateTime()
                            .isBefore(previousGroundEnd)) {

                throw new IllegalArgumentException(
                        "Overlapping calendar slots for ground "
                        + slot.groundNumber()
                );
            }

            lastGroundEndTimes.put(
                    slot.groundNumber(),
                    slot.endDateTime()
            );

            previousSlot = slot;
        }
    }

    // ==========================================
    // 10. VALIDATE FINAL ALLOCATION
    // ==========================================

    private void validateAllocatedFixtures(
            List<AllocatedGroupFixture> groupFixtures,
            List<MatchTimeSlot> availableSlots,
            int expectedMatchCount) {

        if (groupFixtures.size() != expectedMatchCount) {

            throw new IllegalStateException(
                    "Allocated group fixture count is inconsistent."
            );
        }

        Set<MatchTimeSlot> validSlots =
                new HashSet<>(availableSlots);

        Set<MatchTimeSlot> occupiedSlots =
                new HashSet<>();

        Set<Integer> matchNumbers =
                new HashSet<>();

        for (AllocatedGroupFixture groupFixture
                : groupFixtures) {

            AllocatedFixture fixture =
                    groupFixture.fixture();

            if (!matchNumbers.add(fixture.matchNumber())) {

                throw new IllegalStateException(
                        "Duplicate allocated match number: "
                        + fixture.matchNumber()
                );
            }

            MatchTimeSlot allocatedSlot =
                    new MatchTimeSlot(
                            fixture.matchDate(),
                            fixture.startTime(),
                            fixture.endTime(),
                            fixture.groundNumber()
                    );

            if (!validSlots.contains(allocatedSlot)) {

                throw new IllegalStateException(
                        "Fixture allocated outside the "
                        + "available calendar slots."
                );
            }

            if (!occupiedSlots.add(allocatedSlot)) {

                throw new IllegalStateException(
                        "Multiple fixtures allocated to "
                        + "the same calendar slot."
                );
            }
        }
    }

    // ==========================================
    // 11. CREATE PAIRING IDENTITY
    // ==========================================

    private PairingIdentity createPairingIdentity(
            GroupLeaguePairing pairing) {

        return new PairingIdentity(
                pairing.groupId(),
                pairing.roundNumber(),
                pairing.homeTeamId(),
                pairing.awayTeamId()
        );
    }

    // ==========================================
    // 12. INTERNAL PAIRING IDENTITY MODEL
    // ==========================================

    private record PairingIdentity(
            UUID groupId,
            int roundNumber,
            UUID homeTeamId,
            UUID awayTeamId) {
    }
}