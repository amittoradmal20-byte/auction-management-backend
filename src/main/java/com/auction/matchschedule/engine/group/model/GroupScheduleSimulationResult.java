package com.auction.matchschedule.engine.group.model;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import com.auction.matchschedule.engine.MatchTimeSlotGenerator.MatchTimeSlot;
import com.auction.matchschedule.engine.group.GroupLeaguePairingResult;
import com.auction.matchschedule.engine.knockout.model.DynamicKnockoutBracketResult;

/** Complete simulation output. Calendar feasibility is checked by engine validators. */
public record GroupScheduleSimulationResult(GroupScheduleSimulationRequest request,
        GroupLeaguePairingResult pairingResult, List<LocalDate> playingDates,
        List<MatchTimeSlot> availableSlots, List<AllocatedGroupFixture> leagueFixtures,
        DynamicKnockoutBracketResult bracketResult, Map<Integer, MatchTimeSlot> knockoutSlots) {
    // ==========================================
    // 1. VALIDATE RESULT AND COPY COLLECTIONS
    // ==========================================
    public GroupScheduleSimulationResult {
        if (request == null || pairingResult == null || playingDates == null || availableSlots == null
                || leagueFixtures == null || knockoutSlots == null) {
            throw new IllegalArgumentException("Simulation result fields are required.");
        }
        var input = request.pairingRequest();
        if (!input.tournamentId().equals(pairingResult.tournamentId())
                || !input.groupConfigurationId().equals(pairingResult.groupConfigurationId())
                || input.groupConfigurationVersion() != pairingResult.groupConfigurationVersion()
                || input.randomSeed() != pairingResult.randomSeed()
                || leagueFixtures.size() != request.totalLeagueMatches()
                || pairingResult.pairings().size() != leagueFixtures.size()) {
            throw new IllegalArgumentException("League result does not match simulation request.");
        }
        if ((request.bracketRequest() == null) != (bracketResult == null)
                || (bracketResult != null && !request.bracketRequest().equals(bracketResult.request()))
                || knockoutSlots.size() != request.totalKnockoutMatches()) {
            throw new IllegalArgumentException("Knockout result does not match simulation request.");
        }
        var numbers = new HashSet<Integer>();
        var slots = new HashSet<>(availableSlots);
        var occupied = new HashSet<MatchTimeSlot>();
        var dates = new HashSet<>(playingDates);
        for (var groupFixture : leagueFixtures) {
            var fixture = groupFixture.fixture();
            var slot = new MatchTimeSlot(fixture.matchDate(), fixture.startTime(), fixture.endTime(), fixture.groundNumber());
            if (!numbers.add(fixture.matchNumber()) || fixture.matchNumber() > leagueFixtures.size()
                    || !slots.contains(slot) || !dates.contains(slot.matchDate()) || !occupied.add(slot)) {
                throw new IllegalArgumentException("Invalid league match number or calendar slot.");
            }
        }
        for (var entry : knockoutSlots.entrySet()) {
            if (entry.getKey() == null || entry.getKey() < 1 || entry.getKey() > request.totalKnockoutMatches()
                    || entry.getValue() == null || !slots.contains(entry.getValue())
                    || !dates.contains(entry.getValue().matchDate()) || !occupied.add(entry.getValue())) {
                throw new IllegalArgumentException("Invalid knockout bracket number or calendar slot.");
            }
        }
        playingDates = List.copyOf(playingDates);
        availableSlots = List.copyOf(availableSlots);
        leagueFixtures = List.copyOf(leagueFixtures);
        knockoutSlots = Map.copyOf(knockoutSlots);
    }
    // ==========================================
    // 2. DERIVED COUNTS AND GLOBAL MATCH NUMBER
    // ==========================================
    public int totalLeagueMatches() { return leagueFixtures.size(); }
    public int totalKnockoutMatches() { return knockoutSlots.size(); }
    public int totalMatches() { return Math.addExact(totalLeagueMatches(), totalKnockoutMatches()); }
    public int globalKnockoutMatchNumber(int bracketMatchNumber) {
        if (!knockoutSlots.containsKey(bracketMatchNumber)) {
            throw new IllegalArgumentException("Unknown bracket match number.");
        }
        return Math.addExact(totalLeagueMatches(), bracketMatchNumber);
    }
}
