package com.auction.matchschedule.engine.group;

import java.util.List;
import com.auction.matchschedule.dto.request.FixturePreferenceRequest;
import com.auction.matchschedule.engine.group.model.FixturePositionPreference;
import java.util.Map;
import java.util.Objects;

import org.springframework.stereotype.Component;

import com.auction.matchschedule.engine.MatchTimeSlotGenerator.MatchTimeSlot;
import com.auction.matchschedule.engine.SchedulingCalendarConfig;
import com.auction.matchschedule.engine.group.GroupScheduleCapacityCalculator.GroupCapacityResult;
import com.auction.matchschedule.engine.group.model.AllocatedGroupFixture;
import com.auction.matchschedule.engine.group.model.GroupLeaguePairing;
import com.auction.matchschedule.engine.group.model.GroupScheduleSimulationRequest;
import com.auction.matchschedule.engine.group.model.GroupScheduleSimulationResult;
import com.auction.matchschedule.engine.knockout.DynamicKnockoutBracketGenerator;
import com.auction.matchschedule.engine.knockout.model.DynamicKnockoutBracketResult;

/**
 * Orchestrates the complete group-based match schedule
 * simulation process.
 *
 * Supports:
 *
 * 1. Group league-only scheduling.
 * 2. Group league and knockout scheduling.
 * 3. Confirmed or deferred knockout mapping.
 * 4. Dynamic stage-specific rest configuration.
 * 5. Independent final schedule validation.
 *
 * This engine does not perform database persistence.
 */
@Component
public class GroupScheduleSimulationEngine {

    // ==========================================
    // 1. DEPENDENCIES
    // ==========================================

    private final GroupScheduleCapacityCalculator capacityCalculator;

    private final GroupLeaguePairingEngine pairingEngine;

    private final GroupLeaguePairingValidator pairingValidator;

    private final GroupFairMatchOrderingEngine orderingEngine;

    private final FixturePreferenceValidator fixturePreferenceValidator;

    private final PreferredFixtureOrderingEngine preferredFixtureOrderingEngine;

    private final GroupLeagueFixtureAllocator leagueFixtureAllocator;

    private final DynamicKnockoutBracketGenerator knockoutBracketGenerator;

    private final GroupKnockoutFixtureAllocator knockoutFixtureAllocator;

    private final GroupScheduleSimulationValidator simulationValidator;

    // ==========================================
    // 2. CONSTRUCTOR
    // ==========================================

    public GroupScheduleSimulationEngine(
            GroupScheduleCapacityCalculator capacityCalculator,
            GroupLeaguePairingEngine pairingEngine,
            GroupLeaguePairingValidator pairingValidator,
            GroupFairMatchOrderingEngine orderingEngine,
            GroupLeagueFixtureAllocator leagueFixtureAllocator,
            DynamicKnockoutBracketGenerator knockoutBracketGenerator,
            GroupKnockoutFixtureAllocator knockoutFixtureAllocator,
            GroupScheduleSimulationValidator simulationValidator,
            FixturePreferenceValidator fixturePreferenceValidator,
            PreferredFixtureOrderingEngine preferredFixtureOrderingEngine) {

        this.capacityCalculator =
                Objects.requireNonNull(capacityCalculator);

        this.pairingEngine =
                Objects.requireNonNull(pairingEngine);

        this.pairingValidator =
                Objects.requireNonNull(pairingValidator);

        this.orderingEngine =
                Objects.requireNonNull(orderingEngine);

        this.leagueFixtureAllocator =
                Objects.requireNonNull(leagueFixtureAllocator);

        this.knockoutBracketGenerator =
                Objects.requireNonNull(knockoutBracketGenerator);

        this.knockoutFixtureAllocator =
                Objects.requireNonNull(knockoutFixtureAllocator);

        this.simulationValidator =
                Objects.requireNonNull(simulationValidator);
        this.fixturePreferenceValidator = Objects.requireNonNull(fixturePreferenceValidator);
        this.preferredFixtureOrderingEngine = Objects.requireNonNull(preferredFixtureOrderingEngine);
    }

    // ==========================================
    // 3. SIMULATE COMPLETE GROUP SCHEDULE
    // ==========================================

    public GroupScheduleSimulationResult simulate(
            GroupScheduleSimulationRequest request) {
        return simulate(request, List.of());
    }

    public GroupScheduleSimulationResult simulate(
            GroupScheduleSimulationRequest request,
            List<FixturePreferenceRequest> fixturePreferences) {

        validateRequest(request);

        SchedulingCalendarConfig config =
                request.calendarConfig();

        // ==========================================
        // STEP 1: CALCULATE CALENDAR CAPACITY
        // ==========================================

        GroupCapacityResult capacity =
                capacityCalculator.calculate(request);

        validateCapacity(
                request,
                capacity
        );

        // ==========================================
        // STEP 2: GENERATE GROUP LEAGUE PAIRINGS
        // ==========================================

        GroupLeaguePairingResult pairingResult =
                pairingEngine.generate(
                        request.pairingRequest()
                );

        // ==========================================
        // STEP 3: VALIDATE GENERATED PAIRINGS
        // ==========================================

        pairingValidator.validate(
                request.pairingRequest(),
                pairingResult
        );

        validatePairingCount(
                request,
                pairingResult
        );

        // ==========================================
        // STEP 4: APPLY FAIR MATCH ORDERING
        // ==========================================

        List<FixturePositionPreference> preferences = fixturePreferenceValidator.validate(
                fixturePreferences, pairingResult.pairings());

        List<GroupLeaguePairing> orderedPairings = preferences.isEmpty()
                ? orderingEngine.arrange(pairingResult, config.getMinimumMatchesBetweenAppearances())
                : preferredFixtureOrderingEngine.arrange(pairingResult.pairings(), preferences,
                        pairingResult.randomSeed(), config.getMinimumMatchesBetweenAppearances());

        // ==========================================
        // STEP 5: ALLOCATE GROUP LEAGUE FIXTURES
        // ==========================================

        List<AllocatedGroupFixture> leagueFixtures =
                leagueFixtureAllocator.allocate(
                        pairingResult,
                        orderedPairings,
                        capacity.availableSlots(),
                        config
                );

        // ==========================================
        // STEP 6: GENERATE OPTIONAL KNOCKOUT BRACKET
        // ==========================================

        DynamicKnockoutBracketResult bracketResult =
                generateKnockoutBracket(request);

        // ==========================================
        // STEP 7: ALLOCATE OPTIONAL KNOCKOUT FIXTURES
        // ==========================================

        Map<Integer, MatchTimeSlot> knockoutSlots =
                knockoutFixtureAllocator.allocate(
                        request,
                        bracketResult,
                        leagueFixtures,
                        capacity.availableSlots()
                );

        // ==========================================
        // STEP 8: VALIDATE SIMULATION COUNTS
        // ==========================================

        validateSimulationCounts(
                request,
                leagueFixtures,
                bracketResult,
                knockoutSlots
        );

        // ==========================================
        // STEP 9: BUILD COMPLETE SIMULATION RESULT
        // ==========================================

        GroupScheduleSimulationResult result =
                new GroupScheduleSimulationResult(
                        request,
                        pairingResult,
                        capacity.playingDates(),
                        capacity.availableSlots(),
                        leagueFixtures,
                        bracketResult,
                        knockoutSlots
                );

        // ==========================================
        // STEP 10: INDEPENDENT SCHEDULE VALIDATION
        // ==========================================

        simulationValidator.validate(result);
        validateMandatoryFixturePositions(preferences, leagueFixtures);

        // ==========================================
        // STEP 11: RETURN VALIDATED SIMULATION RESULT
        // ==========================================

        return result;
    }

    // ==========================================
    // 3A. VALIDATE FINAL MANDATORY FIXTURE POSITIONS
    // ==========================================

    private void validateMandatoryFixturePositions(
            List<FixturePositionPreference> preferences,
            List<AllocatedGroupFixture> fixtures) {
        for (FixturePositionPreference preference : preferences) {
            if (!preference.mandatory()) {
                continue;
            }
            var matching = fixtures.stream().filter(allocated -> preference.matches(
                    allocated.fixture().homeTournamentTeamId(),
                    allocated.fixture().awayTournamentTeamId())).toList();
            if (matching.size() != 1 || !preference.allowsPosition(matching.getFirst().matchNumber())) {
                throw new IllegalStateException("Mandatory fixture position not satisfied for teams "
                        + preference.team1Id() + " and " + preference.team2Id()
                        + ". Required range: " + preference.minimumPosition() + "–" + preference.maximumPosition());
            }
        }
    }

    // ==========================================
    // 4. VALIDATE SIMULATION REQUEST
    // ==========================================

    private void validateRequest(
            GroupScheduleSimulationRequest request) {

        if (request == null) {

            throw new IllegalArgumentException(
                    "Group schedule simulation request is required."
            );
        }

        SchedulingCalendarConfig config =
                request.calendarConfig();

        if (config.getMinimumMatchesBetweenAppearances() == null
                || config.getMinimumMatchesBetweenAppearances() < 0) {

            throw new IllegalArgumentException(
                    "Minimum matches between appearances "
                    + "must be non-negative."
            );
        }

        if (config.getMinimumRestMinutes() == null
                || config.getMinimumRestMinutes() < 0) {

            throw new IllegalArgumentException(
                    "Minimum rest minutes must be non-negative."
            );
        }

        if (request.totalLeagueMatches() < 1) {

            throw new IllegalArgumentException(
                    "At least one group league match is required."
            );
        }
    }

    // ==========================================
    // 5. VALIDATE CALENDAR CAPACITY
    // ==========================================

    private void validateCapacity(
            GroupScheduleSimulationRequest request,
            GroupCapacityResult capacity) {

        if (capacity == null) {

            throw new IllegalStateException(
                    "Group schedule capacity calculation failed."
            );
        }

        if (capacity.totalLeagueMatches()
                != request.totalLeagueMatches()) {

            throw new IllegalStateException(
                    "Calculated league match count does not "
                    + "match the simulation request."
            );
        }

        if (capacity.totalPlayoffMatches()
                != request.totalKnockoutMatches()) {

            throw new IllegalStateException(
                    "Calculated knockout match count does not "
                    + "match the simulation request."
            );
        }

        if (capacity.totalRequiredMatches()
                != request.totalMatches()) {

            throw new IllegalStateException(
                    "Calculated total match count does not "
                    + "match the simulation request."
            );
        }

        if (capacity.playingDates().isEmpty()) {

            throw new IllegalStateException(
                    "No permitted playing dates are available."
            );
        }

        if (!capacity.sufficientCapacity()) {

            throw new IllegalStateException(
                    "Insufficient group schedule capacity. "
                    + "Required league matches: "
                    + capacity.totalLeagueMatches()
                    + ", required knockout matches: "
                    + capacity.totalPlayoffMatches()
                    + ", total required matches: "
                    + capacity.totalRequiredMatches()
                    + ", available calendar slots: "
                    + capacity.totalAvailableSlots()
                    + ", additional slots required: "
                    + capacity.additionalSlotsRequired()
            );
        }
    }

    // ==========================================
    // 6. VALIDATE GENERATED PAIRING COUNT
    // ==========================================

    private void validatePairingCount(
            GroupScheduleSimulationRequest request,
            GroupLeaguePairingResult pairingResult) {

        if (pairingResult.totalLeagueMatches()
                != request.totalLeagueMatches()) {

            throw new IllegalStateException(
                    "Generated group league pairing count "
                    + "does not match the expected match count."
            );
        }

        if (pairingResult.totalGroups()
                != request.pairingRequest().totalGroups()) {

            throw new IllegalStateException(
                    "Generated group count does not "
                    + "match the simulation request."
            );
        }

        if (pairingResult.totalTeams()
                != request.pairingRequest().totalTeams()) {

            throw new IllegalStateException(
                    "Generated team count does not "
                    + "match the simulation request."
            );
        }
    }

    // ==========================================
    // 7. GENERATE OPTIONAL KNOCKOUT BRACKET
    // ==========================================

    private DynamicKnockoutBracketResult generateKnockoutBracket(
            GroupScheduleSimulationRequest request) {

        // League-only scheduling.

        if (request.bracketRequest() == null) {

            return null;
        }

        // Supports both confirmed and deferred mapping.

        DynamicKnockoutBracketResult bracketResult =
                knockoutBracketGenerator.generate(
                        request.bracketRequest()
                );

        if (bracketResult.totalMatches()
                != request.totalKnockoutMatches()) {

            throw new IllegalStateException(
                    "Generated knockout bracket match count "
                    + "does not match the simulation request."
            );
        }

        return bracketResult;
    }

    // ==========================================
    // 8. VALIDATE FINAL SIMULATION COUNTS
    // ==========================================

    private void validateSimulationCounts(
            GroupScheduleSimulationRequest request,
            List<AllocatedGroupFixture> leagueFixtures,
            DynamicKnockoutBracketResult bracketResult,
            Map<Integer, MatchTimeSlot> knockoutSlots) {

        if (leagueFixtures == null
                || knockoutSlots == null) {

            throw new IllegalStateException(
                    "Simulation returned invalid fixture collections."
            );
        }

        if (leagueFixtures.size()
                != request.totalLeagueMatches()) {

            throw new IllegalStateException(
                    "Allocated league fixture count "
                    + "does not match the expected count."
            );
        }

        if (knockoutSlots.size()
                != request.totalKnockoutMatches()) {

            throw new IllegalStateException(
                    "Allocated knockout fixture count "
                    + "does not match the expected count."
            );
        }

        if (request.bracketRequest() == null
                && (bracketResult != null
                        || !knockoutSlots.isEmpty())) {

            throw new IllegalStateException(
                    "League-only simulation cannot "
                    + "contain knockout fixtures."
            );
        }

        if (request.bracketRequest() != null
                && bracketResult == null) {

            throw new IllegalStateException(
                    "Knockout bracket is missing "
                    + "from the simulation result."
            );
        }

        int totalAllocatedMatches =
                Math.addExact(
                        leagueFixtures.size(),
                        knockoutSlots.size()
                );

        if (totalAllocatedMatches
                != request.totalMatches()) {

            throw new IllegalStateException(
                    "Total allocated match count "
                    + "does not match the simulation request."
            );
        }
    }
}
