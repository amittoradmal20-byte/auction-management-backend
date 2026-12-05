package com.auction.matchschedule.engine.group.model;

import java.util.Map;
import java.util.Set;
import com.auction.matchschedule.engine.SchedulingCalendarConfig;
import com.auction.matchschedule.engine.group.GroupLeaguePairingRequest;
import com.auction.matchschedule.engine.knockout.model.DynamicKnockoutBracketRequest;
import com.auction.matchschedule.engine.knockout.model.KnockoutGroupInput;
import com.auction.matchschedule.enums.MatchStage;

/** Group simulation input; null bracket means league only. */
public record GroupScheduleSimulationRequest(GroupLeaguePairingRequest pairingRequest,
        SchedulingCalendarConfig calendarConfig, DynamicKnockoutBracketRequest bracketRequest,
        boolean stageSpecificRestEnabled, Integer leagueToKnockoutGapMinutes,
        Map<MatchStage, Integer> stageRestMinutes) {
    // ==========================================
    // 1. VALIDATE CONFIGURATION
    // ==========================================
    public GroupScheduleSimulationRequest {
        if (pairingRequest == null || calendarConfig == null || stageRestMinutes == null) {
            throw new IllegalArgumentException("Pairing, calendar and rest configuration are required.");
        }
        if ((!stageSpecificRestEnabled || bracketRequest == null)
                && (leagueToKnockoutGapMinutes != null || !stageRestMinutes.isEmpty())) {
            throw new IllegalArgumentException("Rest rules require enabled knockout configuration.");
        }
        if (stageSpecificRestEnabled && bracketRequest == null) {
            throw new IllegalArgumentException("Stage rest requires knockout matches.");
        }
        if (leagueToKnockoutGapMinutes != null && leagueToKnockoutGapMinutes < 0) {
            throw new IllegalArgumentException("Transition gap cannot be negative.");
        }
        if (bracketRequest != null) {
            var mapping = bracketRequest.mappingRequest();
            if (!pairingRequest.tournamentId().equals(mapping.tournamentId())
                    || !pairingRequest.groupConfigurationId().equals(mapping.groupConfigurationId())
                    || pairingRequest.groupConfigurationVersion() != mapping.groupConfigurationVersion()
                    || mapping.groups().size() != pairingRequest.groups().size()) {
                throw new IllegalArgumentException("Knockout configuration does not match league groups.");
            }
            for (var group : pairingRequest.groups()) {
                var expected = new KnockoutGroupInput(group.groupId(), group.groupName(),
                        group.displayOrder(), group.totalTeams());
                if (!mapping.groups().contains(expected)) {
                    throw new IllegalArgumentException("Knockout group snapshot mismatch.");
                }
            }
        }
        for (var entry : stageRestMinutes.entrySet()) {
            if (entry.getKey() == null || entry.getValue() == null || entry.getValue() < 0
                    || !applicableStage(entry.getKey(), bracketRequest.totalQualifiers())) {
                throw new IllegalArgumentException("Invalid knockout stage rest rule.");
            }
        }
        stageRestMinutes = Map.copyOf(stageRestMinutes);
        calendarConfig = copyCalendar(calendarConfig);
    }
    // ==========================================
    // 2. DERIVED MATCH COUNTS
    // ==========================================
    public int totalLeagueMatches() {
        int total = 0;
        for (var group : pairingRequest.groups()) {
            long n = group.totalTeams();
            total = Math.addExact(total, Math.toIntExact(n * (n - 1) / 2));
        }
        return total;
    }
    public int totalKnockoutMatches() { return bracketRequest == null ? 0 : bracketRequest.totalMatches(); }
    public int totalMatches() { return Math.addExact(totalLeagueMatches(), totalKnockoutMatches()); }
    private static boolean applicableStage(MatchStage stage, int qualifiers) {
        return switch (stage) {
            case FINAL -> true;
            case SEMIFINAL -> qualifiers >= 4;
            case QUARTERFINAL -> qualifiers >= 8;
            case ROUND_OF_16 -> qualifiers >= 16;
            case ROUND_OF_32 -> qualifiers >= 32;
            default -> false;
        };
    }
    // ==========================================
    // 3. DEFENSIVE CALENDAR SNAPSHOT
    // ==========================================
    @Override
    public SchedulingCalendarConfig calendarConfig() { return copyCalendar(calendarConfig); }
    private static SchedulingCalendarConfig copyCalendar(SchedulingCalendarConfig source) {
        var copy = new SchedulingCalendarConfig();
        copy.setSchedulingType(source.getSchedulingType());
        copy.setStartDate(source.getStartDate());
        copy.setEndDate(source.getEndDate());
        copy.setAllowedDaysOfWeek(source.getAllowedDaysOfWeek() == null ? null : Set.copyOf(source.getAllowedDaysOfWeek()));
        copy.setSelectedDates(source.getSelectedDates() == null ? null : Set.copyOf(source.getSelectedDates()));
        copy.setExcludedDates(source.getExcludedDates() == null ? null : Set.copyOf(source.getExcludedDates()));
        copy.setDailyStartTime(source.getDailyStartTime());
        copy.setDailyEndTime(source.getDailyEndTime());
        copy.setMatchDurationMinutes(source.getMatchDurationMinutes());
        copy.setBreakBetweenMatchesMinutes(source.getBreakBetweenMatchesMinutes());
        copy.setMinimumRestMinutes(source.getMinimumRestMinutes());
        copy.setMinimumMatchesBetweenAppearances(source.getMinimumMatchesBetweenAppearances());
        copy.setMaxMatchesPerTeamPerDay(source.getMaxMatchesPerTeamPerDay());
        copy.setNumberOfGrounds(source.getNumberOfGrounds());
        return copy;
    }
}
