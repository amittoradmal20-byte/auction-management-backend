package com.auction.matchschedule.engine;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import org.springframework.stereotype.Component;

import com.auction.matchschedule.dto.response.preview.ScheduleAnalysisResponse;
import com.auction.matchschedule.dto.response.preview.ScheduleCapacityResponse;
import com.auction.matchschedule.dto.response.preview.ScheduleDayAnalysisResponse;
import com.auction.matchschedule.dto.response.preview.ScheduleTeamAnalysisResponse;
import com.auction.matchschedule.engine.CalendarFixtureAllocator.AllocatedFixture;
import com.auction.matchschedule.engine.MatchTimeSlotGenerator.MatchTimeSlot;
import com.auction.matchschedule.engine.PlayoffFixtureAllocator.AllocatedPlayoffFixture;
import com.auction.team.entity.Team;
import com.auction.tournamentteam.entity.TournamentTeam;

@Component
public class ScheduleAnalysisEngine {

    // ==========================================
    // 1. ANALYZE GENERATED MATCH SCHEDULE
    // ==========================================

    public ScheduleAnalysisResponse analyze(
            ScheduleSimulationResult simulationResult,
            SchedulingCalendarConfig calendarConfig,
            ScheduleCapacityResponse capacity) {

        // STEP 1: VALIDATE ANALYSIS INPUTS
        validateInputs(simulationResult, calendarConfig, capacity);

        // STEP 2: INITIALIZE ANALYSIS RESPONSE
        ScheduleAnalysisResponse analysis = new ScheduleAnalysisResponse();

        // STEP 3: PREPARE CAPACITY ANALYSIS
        analysis.setCapacity(capacity);

        // STEP 4: PREPARE FIXTURE ALLOCATION SUMMARY
        populateAllocationSummary(analysis, simulationResult, capacity);

        // STEP 5: PREPARE DAY-WISE ANALYSIS
        populateDayAnalysis(analysis, simulationResult, calendarConfig);

        // STEP 6: PREPARE TEAM-WISE ANALYSIS
        populateTeamAnalysis(analysis, simulationResult, calendarConfig, capacity);

        // STEP 7: PREPARE REST AND APPEARANCE ANALYSIS
        populateRestAndAppearanceAnalysis(analysis, simulationResult, calendarConfig);

        // STEP 8: PREPARE FAIRNESS VALIDATION
        populateFairnessValidation(analysis, simulationResult);

        // STEP 9: PREPARE PLAYOFF ANALYSIS
        populatePlayoffAnalysis(analysis, simulationResult, calendarConfig, capacity);
        consolidateMandatoryValidation(analysis);

        // STEP 10: CALCULATE BALANCE SCORES
        populateBalanceScores(analysis);

        // STEP 11: PREPARE ANALYSIS MESSAGES
        populateAnalysisMessages(analysis);

        // STEP 12: RETURN ANALYSIS RESPONSE
        return analysis;
    }

    // ==========================================
    // 2. VALIDATE ANALYSIS INPUTS
    // ==========================================

    private void validateInputs(
            ScheduleSimulationResult simulationResult,
            SchedulingCalendarConfig calendarConfig,
            ScheduleCapacityResponse capacity) {

        if (simulationResult == null) {
            throw new IllegalArgumentException("Schedule simulation result is required.");
        }
        if (calendarConfig == null) {
            throw new IllegalArgumentException("Scheduling calendar configuration is required.");
        }
        if (capacity == null) {
            throw new IllegalArgumentException("Schedule capacity response is required.");
        }
        if (simulationResult.getTournamentId() == null) {
            throw new IllegalArgumentException("Simulation tournament ID is required.");
        }
        if (simulationResult.getTotalTeams() < 2) {
            throw new IllegalArgumentException("At least two tournament teams are required for schedule analysis.");
        }
        if (simulationResult.getTotalTeams() != capacity.getTotalTeams()) {
            throw new IllegalStateException("Simulation team count does not match the calculated schedule capacity.");
        }
        if (simulationResult.getTotalPlayingDays() <= 0) {
            throw new IllegalStateException("Simulation must contain at least one available playing day.");
        }
        if (simulationResult.getTotalPlayingDays() != capacity.getAvailablePlayingDays()) {
            throw new IllegalStateException("Simulation playing day count does not match the calculated schedule capacity.");
        }
        if (simulationResult.getTotalAvailableSlots() <= 0) {
            throw new IllegalStateException("Simulation must contain at least one available match slot.");
        }
        if (simulationResult.getTotalAvailableSlots() != capacity.getTotalAvailableSlots()) {
            throw new IllegalStateException("Simulation available slot count does not match the calculated schedule capacity.");
        }
        if (capacity.getTotalLeagueMatches() <= 0 || capacity.getTotalPlayoffMatches() < 0) {
            throw new IllegalStateException("Invalid required match counts in schedule capacity.");
        }
        long expectedTotalMatches = (long) capacity.getTotalLeagueMatches() + capacity.getTotalPlayoffMatches();
        if (expectedTotalMatches != capacity.getTotalRequiredMatches()) {
            throw new IllegalStateException("Required league and playoff match counts do not match the total required matches.");
        }
        if (simulationResult.getTotalLeagueMatches() > capacity.getTotalLeagueMatches()) {
            throw new IllegalStateException("Allocated league matches exceed the required league matches.");
        }
        if (simulationResult.getTotalPlayoffMatches() > capacity.getTotalPlayoffMatches()) {
            throw new IllegalStateException("Allocated playoff matches exceed the required playoff matches.");
        }
        if (simulationResult.getTotalMatches() > simulationResult.getTotalAvailableSlots()) {
            throw new IllegalStateException("Allocated matches exceed the available match slots.");
        }
    }

    // ==========================================
    // 3. POPULATE FIXTURE ALLOCATION SUMMARY
    // ==========================================

    private void populateAllocationSummary(
            ScheduleAnalysisResponse analysis,
            ScheduleSimulationResult simulationResult,
            ScheduleCapacityResponse capacity) {

        int requiredLeagueMatches = capacity.getTotalLeagueMatches();
        int requiredPlayoffMatches = capacity.getTotalPlayoffMatches();
        int totalRequiredMatches = capacity.getTotalRequiredMatches();
        int allocatedLeagueMatches = simulationResult.getTotalLeagueMatches();
        int allocatedPlayoffMatches = simulationResult.getTotalPlayoffMatches();
        int totalAllocatedMatches = simulationResult.getTotalMatches();
        int unallocatedMatches = totalRequiredMatches - totalAllocatedMatches;
        boolean leagueAllocationSuccessful = allocatedLeagueMatches == requiredLeagueMatches;
        boolean playoffAllocationSuccessful = allocatedPlayoffMatches == requiredPlayoffMatches;
        boolean allocationSuccessful = leagueAllocationSuccessful && playoffAllocationSuccessful && unallocatedMatches == 0;

        analysis.setAllocatedLeagueMatches(allocatedLeagueMatches);
        analysis.setAllocatedPlayoffMatches(allocatedPlayoffMatches);
        analysis.setTotalAllocatedMatches(totalAllocatedMatches);
        analysis.setUnallocatedMatches(unallocatedMatches);
        analysis.setAllocationSuccessful(allocationSuccessful);
    }

    // ==========================================
    // 4. POPULATE DAY-WISE SCHEDULE ANALYSIS
    // ==========================================

    private void populateDayAnalysis(
            ScheduleAnalysisResponse analysis,
            ScheduleSimulationResult simulationResult,
            SchedulingCalendarConfig calendarConfig) {

        List<ScheduleDayAnalysisResponse> dayAnalysis = new ArrayList<>();
        List<LocalDate> playingDates = simulationResult.getPlayingDates().stream().sorted().toList();
        int dayNumber = 1;
        for (LocalDate playingDate : playingDates) {
            dayAnalysis.add(buildDayAnalysis(dayNumber, playingDate, simulationResult, calendarConfig));
            dayNumber++;
        }
        analysis.setDayAnalysis(dayAnalysis);
        populateDaySummary(analysis, dayAnalysis);
    }

    // ==========================================
    // 5. BUILD INDIVIDUAL PLAYING DAY ANALYSIS
    // ==========================================

    private ScheduleDayAnalysisResponse buildDayAnalysis(
            int dayNumber,
            LocalDate playingDate,
            ScheduleSimulationResult simulationResult,
            SchedulingCalendarConfig calendarConfig) {

        ScheduleDayAnalysisResponse day = new ScheduleDayAnalysisResponse();
        day.setDayNumber(dayNumber);
        day.setMatchDate(playingDate);
        day.setDayOfWeek(playingDate.getDayOfWeek());

        List<MatchTimeSlot> availableSlots = simulationResult.getAvailableSlots().stream()
                .filter(slot -> playingDate.equals(slot.matchDate())).toList();
        List<AllocatedFixture> leagueFixtures = simulationResult.getAllocatedFixtures().stream()
                .filter(fixture -> playingDate.equals(fixture.matchDate())).toList();
        List<AllocatedPlayoffFixture> playoffFixtures = simulationResult.getAllocatedPlayoffFixtures().stream()
                .filter(fixture -> playingDate.equals(fixture.matchDate())).toList();

        int leagueMatches = leagueFixtures.size();
        int playoffMatches = playoffFixtures.size();
        int totalMatches = leagueMatches + playoffMatches;
        day.setLeagueMatches(leagueMatches);
        day.setPlayoffMatches(playoffMatches);
        day.setTotalMatches(totalMatches);

        int totalAvailableSlots = availableSlots.size();
        if (totalMatches > totalAvailableSlots) {
            throw new IllegalStateException("Allocated matches exceed available slots for playing date: " + playingDate);
        }
        int unusedSlots = totalAvailableSlots - totalMatches;
        double utilizationPercentage = totalAvailableSlots == 0 ? 0.0 : totalMatches * 100.0 / totalAvailableSlots;
        day.setAvailableSlots(totalAvailableSlots);
        day.setAllocatedSlots(totalMatches);
        day.setUnusedSlots(unusedSlots);
        day.setCapacityUtilizationPercentage(roundToTwoDecimals(utilizationPercentage));

        Set<UUID> participatingLeagueTeams = new HashSet<>();
        int availableGrounds = calendarConfig.getNumberOfGrounds();
        Map<Integer, Integer> groundWiseMatchCount = new LinkedHashMap<>();
        for (int groundNumber = 1; groundNumber <= availableGrounds; groundNumber++) {
            groundWiseMatchCount.put(groundNumber, 0);
        }
        LocalTime firstMatchStartTime = null;
        LocalTime lastMatchEndTime = null;

        for (AllocatedFixture fixture : leagueFixtures) {
            participatingLeagueTeams.add(fixture.homeTournamentTeamId());
            participatingLeagueTeams.add(fixture.awayTournamentTeamId());
            groundWiseMatchCount.merge(fixture.groundNumber(), 1, Integer::sum);
            if (firstMatchStartTime == null || fixture.startTime().isBefore(firstMatchStartTime)) {
                firstMatchStartTime = fixture.startTime();
            }
            if (lastMatchEndTime == null || fixture.endTime().isAfter(lastMatchEndTime)) {
                lastMatchEndTime = fixture.endTime();
            }
        }
        for (AllocatedPlayoffFixture fixture : playoffFixtures) {
            groundWiseMatchCount.merge(fixture.groundNumber(), 1, Integer::sum);
            if (firstMatchStartTime == null || fixture.startTime().isBefore(firstMatchStartTime)) {
                firstMatchStartTime = fixture.startTime();
            }
            if (lastMatchEndTime == null || fixture.endTime().isAfter(lastMatchEndTime)) {
                lastMatchEndTime = fixture.endTime();
            }
        }
        int participatingTeams = participatingLeagueTeams.size();
        day.setParticipatingLeagueTeams(participatingTeams);
        day.setNonParticipatingLeagueTeams(simulationResult.getTotalTeams() - participatingTeams);
        day.setFirstMatchStartTime(firstMatchStartTime);
        day.setLastMatchEndTime(lastMatchEndTime);
        int utilizedGrounds = (int) groundWiseMatchCount.values().stream().filter(count -> count > 0).count();
        day.setAvailableGrounds(availableGrounds);
        day.setUtilizedGrounds(utilizedGrounds);
        day.setGroundWiseMatchCount(groundWiseMatchCount);
        day.setHasScheduledMatches(totalMatches > 0);
        day.setFullyUtilized(totalAvailableSlots > 0 && unusedSlots == 0);
        return day;
    }

    // ==========================================
    // 6. POPULATE CONSOLIDATED DAY SUMMARY
    // ==========================================

    private void populateDaySummary(
            ScheduleAnalysisResponse analysis,
            List<ScheduleDayAnalysisResponse> dayAnalysis) {

        if (dayAnalysis.isEmpty()) {
            throw new IllegalStateException("Day analysis cannot be empty.");
        }
        int utilizedPlayingDays = 0;
        int totalMatches = 0;
        int minimumMatchesPerDay = Integer.MAX_VALUE;
        int maximumMatchesPerDay = Integer.MIN_VALUE;
        Integer busiestDayNumber = null;
        Integer leastBusyDayNumber = null;
        for (ScheduleDayAnalysisResponse day : dayAnalysis) {
            int dailyMatches = day.getTotalMatches();
            totalMatches += dailyMatches;
            if (dailyMatches > 0) {
                utilizedPlayingDays++;
            }
            if (dailyMatches > maximumMatchesPerDay) {
                maximumMatchesPerDay = dailyMatches;
                busiestDayNumber = day.getDayNumber();
            }
            if (dailyMatches < minimumMatchesPerDay) {
                minimumMatchesPerDay = dailyMatches;
                leastBusyDayNumber = day.getDayNumber();
            }
        }
        int totalPlayingDays = dayAnalysis.size();
        int unusedPlayingDays = totalPlayingDays - utilizedPlayingDays;
        double averageMatchesPerDay = (double) totalMatches / totalPlayingDays;
        int dailyMatchDifference = maximumMatchesPerDay - minimumMatchesPerDay;
        analysis.setTotalUtilizedPlayingDays(utilizedPlayingDays);
        analysis.setUnusedPlayingDays(unusedPlayingDays);
        analysis.setMinimumMatchesPerDay(minimumMatchesPerDay);
        analysis.setMaximumMatchesPerDay(maximumMatchesPerDay);
        analysis.setAverageMatchesPerDay(roundToTwoDecimals(averageMatchesPerDay));
        analysis.setDailyMatchDifference(dailyMatchDifference);
        analysis.setBusiestDayNumber(busiestDayNumber);
        analysis.setLeastBusyDayNumber(leastBusyDayNumber);
    }

    // ==========================================
    // 7. ROUND DECIMAL VALUES
    // ==========================================

    private double roundToTwoDecimals(double value) {
        return Math.round(value * 100.0) / 100.0;
    }

    // ==========================================
    // 8. POPULATE TEAM-WISE SCHEDULE ANALYSIS
    // ==========================================

    private void populateTeamAnalysis(
            ScheduleAnalysisResponse analysis,
            ScheduleSimulationResult simulationResult,
            SchedulingCalendarConfig calendarConfig,
            ScheduleCapacityResponse capacity) {

        List<ScheduleTeamAnalysisResponse> teamAnalysis = new ArrayList<>();
        List<TournamentTeam> randomizedTeams = simulationResult.getRandomizedTeams();
        List<LocalDate> playingDates = simulationResult.getPlayingDates().stream().sorted().toList();
        int requiredLeagueMatches = capacity.getLeagueMatchesPerTeam();

        for (int i = 0; i < randomizedTeams.size(); i++) {
            TournamentTeam tournamentTeam = randomizedTeams.get(i);
            ScheduleTeamAnalysisResponse team = buildTeamAnalysis(
                    tournamentTeam, i + 1, playingDates,
                    simulationResult.getAllocatedFixtures(), calendarConfig, requiredLeagueMatches);
            teamAnalysis.add(team);
        }
        analysis.setTeamAnalysis(teamAnalysis);
        populateTeamSummary(analysis, teamAnalysis);
    }

    // ==========================================
    // 9. BUILD INDIVIDUAL TEAM ANALYSIS
    // ==========================================

    private ScheduleTeamAnalysisResponse buildTeamAnalysis(
            TournamentTeam tournamentTeam,
            int randomNumber,
            List<LocalDate> playingDates,
            List<AllocatedFixture> allocatedFixtures,
            SchedulingCalendarConfig calendarConfig,
            int requiredLeagueMatches) {

        ScheduleTeamAnalysisResponse response = new ScheduleTeamAnalysisResponse();
        Team team = tournamentTeam.getTeam();
        UUID tournamentTeamId = tournamentTeam.getId();

        // 1. POPULATE TEAM INFORMATION
        response.setTournamentTeamId(tournamentTeamId);
        response.setTeamId(team.getId());
        response.setTeamName(team.getName());
        response.setTeamShortName(team.getShortName());
        response.setRandomNumber(randomNumber);

        // 2. FILTER TEAM LEAGUE FIXTURES
        List<AllocatedFixture> teamFixtures = allocatedFixtures.stream()
                .filter(fixture -> tournamentTeamId.equals(fixture.homeTournamentTeamId())
                        || tournamentTeamId.equals(fixture.awayTournamentTeamId())).toList();

        // 3. CALCULATE LEAGUE MATCH COUNTS
        int allocatedLeagueMatches = teamFixtures.size();
        if (allocatedLeagueMatches > requiredLeagueMatches) {
            throw new IllegalStateException("Allocated league matches exceed required league matches for team: " + team.getName());
        }
        int remainingLeagueMatches = requiredLeagueMatches - allocatedLeagueMatches;
        response.setRequiredLeagueMatches(requiredLeagueMatches);
        response.setAllocatedLeagueMatches(allocatedLeagueMatches);
        response.setRemainingLeagueMatches(remainingLeagueMatches);
        response.setAllLeagueMatchesAllocated(remainingLeagueMatches == 0);

        // 4. INITIALIZE DAILY MATCH COUNTS
        Map<LocalDate, Integer> dailyMatchCount = new LinkedHashMap<>();
        for (LocalDate playingDate : playingDates) {
            dailyMatchCount.put(playingDate, 0);
        }

        // 5. INITIALIZE MATCH TIMINGS
        LocalDateTime firstMatchStartTime = null;
        LocalDateTime lastMatchEndTime = null;

        // 6. ANALYZE TEAM FIXTURES
        for (AllocatedFixture fixture : teamFixtures) {
            LocalDate matchDate = fixture.matchDate();
            if (!dailyMatchCount.containsKey(matchDate)) {
                throw new IllegalStateException("Team fixture references an invalid playing date: " + matchDate);
            }
            dailyMatchCount.merge(matchDate, 1, Integer::sum);
            LocalDateTime matchStart = LocalDateTime.of(matchDate, fixture.startTime());
            LocalDateTime matchEnd = LocalDateTime.of(matchDate, fixture.endTime());
            if (firstMatchStartTime == null || matchStart.isBefore(firstMatchStartTime)) {
                firstMatchStartTime = matchStart;
            }
            if (lastMatchEndTime == null || matchEnd.isAfter(lastMatchEndTime)) {
                lastMatchEndTime = matchEnd;
            }
        }

        // 7. CALCULATE PLAYING DAY STATISTICS
        int availablePlayingDays = playingDates.size();
        int actualPlayingDays = (int) dailyMatchCount.values().stream().filter(count -> count > 0).count();
        int daysWithoutMatches = availablePlayingDays - actualPlayingDays;
        response.setAvailablePlayingDays(availablePlayingDays);
        response.setActualPlayingDays(actualPlayingDays);
        response.setDaysWithoutMatches(daysWithoutMatches);
        response.setDailyMatchCount(dailyMatchCount);

        // 8. CALCULATE DAILY MATCH DISTRIBUTION
        int minimumMatchesPerDay = Collections.min(dailyMatchCount.values());
        int maximumMatchesPerDay = Collections.max(dailyMatchCount.values());
        double averageMatchesPerDay = (double) allocatedLeagueMatches / availablePlayingDays;
        int dailyMatchDifference = maximumMatchesPerDay - minimumMatchesPerDay;
        response.setMinimumMatchesPerDay(minimumMatchesPerDay);
        response.setMaximumMatchesPerDay(maximumMatchesPerDay);
        response.setAverageMatchesPerDay(roundToTwoDecimals(averageMatchesPerDay));
        response.setDailyMatchDifference(dailyMatchDifference);

        // 9. POPULATE MATCH TIMINGS
        response.setFirstMatchStartTime(firstMatchStartTime);
        response.setLastMatchEndTime(lastMatchEndTime);

        // 10. POPULATE DAILY MATCH LIMIT
        int configuredMaxMatchesPerTeamPerDay = calendarConfig.getMaxMatchesPerTeamPerDay();
        response.setConfiguredMaxMatchesPerTeamPerDay(configuredMaxMatchesPerTeamPerDay);
        response.setDailyMatchLimitSatisfied(maximumMatchesPerDay <= configuredMaxMatchesPerTeamPerDay);

        return response;
    }

    // ==========================================
    // 10. POPULATE CONSOLIDATED TEAM SUMMARY
    // ==========================================

    private void populateTeamSummary(
            ScheduleAnalysisResponse analysis,
            List<ScheduleTeamAnalysisResponse> teamAnalysis) {

        if (teamAnalysis.isEmpty()) {
            throw new IllegalStateException("Team analysis cannot be empty.");
        }
        int teamsPlayingOnAllAvailableDays = 0;
        int teamsWithDaysWithoutMatches = 0;
        int maximumTeamDailyMatchDifference = 0;
        long totalTeamDailyMatchDifference = 0;

        for (ScheduleTeamAnalysisResponse team : teamAnalysis) {
            if (team.getDaysWithoutMatches() == 0) {
                teamsPlayingOnAllAvailableDays++;
            } else {
                teamsWithDaysWithoutMatches++;
            }
            int dailyMatchDifference = team.getDailyMatchDifference();
            maximumTeamDailyMatchDifference = Math.max(maximumTeamDailyMatchDifference, dailyMatchDifference);
            totalTeamDailyMatchDifference += dailyMatchDifference;
        }
        double averageTeamDailyMatchDifference = (double) totalTeamDailyMatchDifference / teamAnalysis.size();
        analysis.setTeamsPlayingOnAllAvailableDays(teamsPlayingOnAllAvailableDays);
        analysis.setTeamsWithDaysWithoutMatches(teamsWithDaysWithoutMatches);
        analysis.setMaximumTeamDailyMatchDifference(maximumTeamDailyMatchDifference);
        analysis.setAverageTeamDailyMatchDifference(roundToTwoDecimals(averageTeamDailyMatchDifference));
    }
    // ==========================================
    // 11. POPULATE REST AND APPEARANCE ANALYSIS
    // ==========================================

    private void populateRestAndAppearanceAnalysis(
            ScheduleAnalysisResponse analysis,
            ScheduleSimulationResult simulationResult,
            SchedulingCalendarConfig calendarConfig) {

        int requiredRest = calendarConfig.getMinimumRestMinutes();
        int requiredGap = calendarConfig.getMinimumMatchesBetweenAppearances();

        // Match the ordering used by AllocatedFixtureValidator.
        List<AllocatedFixture> chronological = new ArrayList<>(
                simulationResult.getAllocatedFixtures());
        chronological.sort(Comparator.comparing(
                (AllocatedFixture f) -> LocalDateTime.of(f.matchDate(), f.startTime()))
                .thenComparingInt(AllocatedFixture::groundNumber)
                .thenComparingInt(AllocatedFixture::matchNumber));

        Map<UUID, List<Integer>> appearanceIndexes = new HashMap<>();
        for (int i = 0; i < chronological.size(); i++) {
            AllocatedFixture fixture = chronological.get(i);
            appearanceIndexes.computeIfAbsent(fixture.homeTournamentTeamId(),
                    key -> new ArrayList<>()).add(i);
            appearanceIndexes.computeIfAbsent(fixture.awayTournamentTeamId(),
                    key -> new ArrayList<>()).add(i);
        }

        for (ScheduleTeamAnalysisResponse team : analysis.getTeamAnalysis()) {
            populateTeamRestAndAppearance(
                    team, chronological,
                    appearanceIndexes.getOrDefault(team.getTournamentTeamId(), List.of()),
                    requiredRest, requiredGap);
        }
    }

    // ==========================================
    // 12. CALCULATE INDIVIDUAL TEAM REST AND GAP
    // ==========================================

    private void populateTeamRestAndAppearance(
            ScheduleTeamAnalysisResponse team,
            List<AllocatedFixture> chronological,
            List<Integer> indexes,
            int requiredRest,
            int requiredGap) {

        team.setRequiredMinimumRestMinutes(requiredRest);
        team.setRequiredMinimumMatchesBetweenAppearances(requiredGap);

        // No consecutive appearances: no applicable interval.
        if (indexes.size() < 2) {
            team.setActualMinimumRestMinutes(null);
            team.setActualMaximumRestMinutes(null);
            team.setAverageRestMinutes(null);
            team.setActualMinimumMatchesBetweenAppearances(null);
            team.setMinimumRestSatisfied(true);
            team.setAppearanceGapSatisfied(true);
            return;
        }

        long minimumRest = Long.MAX_VALUE;
        long maximumRest = Long.MIN_VALUE;
        double totalRest = 0.0;
        int minimumGap = Integer.MAX_VALUE;
        boolean restSatisfied = true;

        for (int i = 1; i < indexes.size(); i++) {
            int previousIndex = indexes.get(i - 1);
            int currentIndex = indexes.get(i);
            AllocatedFixture previous = chronological.get(previousIndex);
            AllocatedFixture current = chronological.get(currentIndex);

            LocalDateTime previousEnd = LocalDateTime.of(
                    previous.matchDate(), previous.endTime());
            LocalDateTime currentStart = LocalDateTime.of(
                    current.matchDate(), current.startTime());

            long restMinutes = Duration.between(previousEnd, currentStart).toMinutes();
            int matchesBetween = currentIndex - previousIndex - 1;

            minimumRest = Math.min(minimumRest, restMinutes);
            maximumRest = Math.max(maximumRest, restMinutes);
            totalRest += restMinutes;
            minimumGap = Math.min(minimumGap, matchesBetween);

            // Compare exact timestamps, as the existing validator does.
            if (currentStart.isBefore(previousEnd.plusMinutes(requiredRest))) {
                restSatisfied = false;
            }
        }

        team.setActualMinimumRestMinutes(minimumRest);
        team.setActualMaximumRestMinutes(maximumRest);
        team.setAverageRestMinutes(roundToTwoDecimals(totalRest / (indexes.size() - 1)));
        team.setActualMinimumMatchesBetweenAppearances(minimumGap);
        team.setMinimumRestSatisfied(restSatisfied);
        team.setAppearanceGapSatisfied(minimumGap >= requiredGap);
    }

    // ==========================================
    // 13. POPULATE FAIRNESS VALIDATION
    // ==========================================

    private void populateFairnessValidation(
            ScheduleAnalysisResponse analysis,
            ScheduleSimulationResult simulationResult) {

        List<ScheduleTeamAnalysisResponse> teams = analysis.getTeamAnalysis();
        boolean equalDistribution = teams.stream()
                .allMatch(ScheduleTeamAnalysisResponse::isAllLeagueMatchesAllocated);
        boolean dailyLimitSatisfied = teams.stream()
                .allMatch(ScheduleTeamAnalysisResponse::isDailyMatchLimitSatisfied);
        boolean minimumRestSatisfied = teams.stream()
                .allMatch(ScheduleTeamAnalysisResponse::isMinimumRestSatisfied);
        boolean appearanceGapSatisfied = teams.stream()
                .allMatch(ScheduleTeamAnalysisResponse::isAppearanceGapSatisfied);

        boolean noTeamOverlaps = validateLeagueTeamOverlaps(simulationResult);
        boolean noGroundOverlaps = validateGroundOverlaps(simulationResult);

        analysis.setEqualLeagueMatchDistribution(equalDistribution);
        analysis.setDailyMatchLimitSatisfied(dailyLimitSatisfied);
        analysis.setMinimumRestSatisfied(minimumRestSatisfied);
        analysis.setAppearanceGapSatisfied(appearanceGapSatisfied);
        analysis.setNoTeamOverlaps(noTeamOverlaps);
        analysis.setNoGroundOverlaps(noGroundOverlaps);

        // Final mandatory status will be consolidated after playoff analysis.
        // Until then, do not advertise complete validation.
        analysis.setValidationPerformed(false);
        analysis.setAllMandatoryConstraintsSatisfied(false);
    }

    // ==========================================
    // 14. VALIDATE LEAGUE TEAM OVERLAPS
    // ==========================================

    private boolean validateLeagueTeamOverlaps(
            ScheduleSimulationResult simulationResult) {

        Map<UUID, List<MatchInterval>> bookings = new HashMap<>();

        for (AllocatedFixture fixture : simulationResult.getAllocatedFixtures()) {
            MatchInterval interval = new MatchInterval(
                    LocalDateTime.of(fixture.matchDate(), fixture.startTime()),
                    LocalDateTime.of(fixture.matchDate(), fixture.endTime()));

            bookings.computeIfAbsent(fixture.homeTournamentTeamId(),
                    key -> new ArrayList<>()).add(interval);
            bookings.computeIfAbsent(fixture.awayTournamentTeamId(),
                    key -> new ArrayList<>()).add(interval);
        }

        return bookings.values().stream().allMatch(this::hasNoOverlaps);
    }

    // ==========================================
    // 15. VALIDATE GROUND OVERLAPS
    // ==========================================

    private boolean validateGroundOverlaps(
            ScheduleSimulationResult simulationResult) {

        Map<Integer, List<MatchInterval>> bookings = new HashMap<>();

        for (AllocatedFixture fixture : simulationResult.getAllocatedFixtures()) {
            bookings.computeIfAbsent(fixture.groundNumber(),
                    key -> new ArrayList<>()).add(new MatchInterval(
                            LocalDateTime.of(fixture.matchDate(), fixture.startTime()),
                            LocalDateTime.of(fixture.matchDate(), fixture.endTime())));
        }

        for (AllocatedPlayoffFixture fixture : simulationResult.getAllocatedPlayoffFixtures()) {
            bookings.computeIfAbsent(fixture.groundNumber(),
                    key -> new ArrayList<>()).add(new MatchInterval(
                            LocalDateTime.of(fixture.matchDate(), fixture.startTime()),
                            LocalDateTime.of(fixture.matchDate(), fixture.endTime())));
        }

        return bookings.values().stream().allMatch(this::hasNoOverlaps);
    }

    // ==========================================
    // 16. CHECK CHRONOLOGICAL MATCH INTERVALS
    // ==========================================

    private boolean hasNoOverlaps(List<MatchInterval> intervals) {
        intervals.sort(Comparator.comparing(MatchInterval::start)
                .thenComparing(MatchInterval::end));

        LocalDateTime previousEnd = null;
        for (MatchInterval interval : intervals) {
            if (!interval.end().isAfter(interval.start())
                    || (previousEnd != null && interval.start().isBefore(previousEnd))) {
                return false;
            }
            previousEnd = interval.end();
        }
        return true;
    }

    // ==========================================
    // 17. POPULATE PLAYOFF SCHEDULE ANALYSIS
    // ==========================================

    private void populatePlayoffAnalysis(
            ScheduleAnalysisResponse analysis,
            ScheduleSimulationResult simulationResult,
            SchedulingCalendarConfig calendarConfig,
            ScheduleCapacityResponse capacity) {

        List<AllocatedPlayoffFixture> playoffFixtures =
                simulationResult.getAllocatedPlayoffFixtures();

        boolean playoffsEnabled = capacity.getTotalPlayoffMatches() > 0;
        boolean playoffAllocationSuccessful =
                playoffFixtures.size() == capacity.getTotalPlayoffMatches();

        LocalDateTime leagueCompletionTime = simulationResult.getAllocatedFixtures()
                .stream()
                .map(fixture -> LocalDateTime.of(fixture.matchDate(), fixture.endTime()))
                .max(Comparator.naturalOrder())
                .orElse(null);

        LocalDateTime firstPlayoffStartTime = playoffFixtures.stream()
                .map(AllocatedPlayoffFixture::startDateTime)
                .min(Comparator.naturalOrder())
                .orElse(null);

        LocalDateTime finalMatchCompletionTime = leagueCompletionTime;
        for (AllocatedPlayoffFixture fixture : playoffFixtures) {
            LocalDateTime end = fixture.endDateTime();
            if (finalMatchCompletionTime == null || end.isAfter(finalMatchCompletionTime)) {
                finalMatchCompletionTime = end;
            }
        }

        analysis.setPlayoffsEnabled(playoffsEnabled);
        analysis.setPlayoffAllocationSuccessful(playoffAllocationSuccessful);
        analysis.setLeagueCompletionTime(leagueCompletionTime);
        analysis.setFirstPlayoffStartTime(firstPlayoffStartTime);
        analysis.setFinalMatchCompletionTime(finalMatchCompletionTime);
        analysis.setLeagueToPlayoffRestMinutes(null);
        analysis.setLeagueToPlayoffRestSatisfied(null);

        if (!playoffsEnabled) {
            // No playoff dependencies or transition rest requirements apply.
            analysis.setPlayoffDependenciesSatisfied(playoffAllocationSuccessful);
            return;
        }

        boolean transitionRestSatisfied = false;
        if (leagueCompletionTime != null && firstPlayoffStartTime != null) {
            long restMinutes = Duration.between(
                    leagueCompletionTime, firstPlayoffStartTime).toMinutes();
            transitionRestSatisfied = !firstPlayoffStartTime.isBefore(
                    leagueCompletionTime.plusMinutes(calendarConfig.getMinimumRestMinutes()));
            analysis.setLeagueToPlayoffRestMinutes(restMinutes);
        }
        analysis.setLeagueToPlayoffRestSatisfied(transitionRestSatisfied);

        // Contract: analysis consumes only results returned by ScheduleSimulationEngine.
        // That engine runs PlayoffFixtureValidator before returning, checking the
        // configured structure, dependencies and all possible team outcome scenarios.
        // The result does not carry the playoff format or individual validation flags.
        // Do not infer dependency success from match counts for arbitrary raw fixtures.
        boolean validatedPlayoffResult = playoffAllocationSuccessful
                && analysis.isAllocationSuccessful()
                && transitionRestSatisfied;

        analysis.setPlayoffDependenciesSatisfied(validatedPlayoffResult);
        analysis.setNoTeamOverlaps(analysis.isNoTeamOverlaps() && validatedPlayoffResult);
    }

    // ==========================================
    // 18. CONSOLIDATE MANDATORY VALIDATION
    // ==========================================

    private void consolidateMandatoryValidation(ScheduleAnalysisResponse analysis) {
        boolean playoffConstraintsSatisfied = analysis.isPlayoffAllocationSuccessful()
                && analysis.isPlayoffDependenciesSatisfied()
                && (!analysis.isPlayoffsEnabled()
                        || Boolean.TRUE.equals(analysis.getLeagueToPlayoffRestSatisfied()));

        boolean allMandatoryConstraintsSatisfied = analysis.isAllocationSuccessful()
                && analysis.isEqualLeagueMatchDistribution()
                && analysis.isDailyMatchLimitSatisfied()
                && analysis.isMinimumRestSatisfied()
                && analysis.isAppearanceGapSatisfied()
                && analysis.isNoTeamOverlaps()
                && analysis.isNoGroundOverlaps()
                && playoffConstraintsSatisfied;

        analysis.setValidationPerformed(true);
        analysis.setAllMandatoryConstraintsSatisfied(allMandatoryConstraintsSatisfied);
    }

    // ==========================================
    // 19. POPULATE SCHEDULE BALANCE SCORES
    // ==========================================

    private void populateBalanceScores(ScheduleAnalysisResponse analysis) {
        List<Integer> dailyCounts = analysis.getDayAnalysis().stream()
                .map(ScheduleDayAnalysisResponse::getTotalMatches)
                .toList();

        double dayScore = calculateDistributionScore(dailyCounts);

        // Exclude playoff-only dates from league team workload scoring.
        // Keep completely unused dates to reflect unused playing opportunities.
        List<LocalDate> leagueScoringDates = analysis.getDayAnalysis().stream()
                .filter(day -> day.getLeagueMatches() > 0 || day.getPlayoffMatches() == 0)
                .map(ScheduleDayAnalysisResponse::getMatchDate)
                .toList();

        double teamScore = analysis.getTeamAnalysis().stream()
                .mapToDouble(team -> calculateDistributionScore(
                        leagueScoringDates.stream()
                                .map(date -> team.getDailyMatchCount().getOrDefault(date, 0))
                                .toList()))
                .average()
                .orElse(0.0);

        // Equal weighting: daily tournament workload and individual team workload.
        double overallScore = (dayScore + teamScore) / 2.0;
        double roundedOverallScore = roundToTwoDecimals(overallScore);

        analysis.setDayBalanceScore(roundToTwoDecimals(dayScore));
        analysis.setTeamBalanceScore(roundToTwoDecimals(teamScore));
        analysis.setOverallBalanceScore(roundedOverallScore);
        analysis.setBalanceRating(resolveBalanceRating(roundedOverallScore));
    }

    // ==========================================
    // 20. CALCULATE INTEGER DISTRIBUTION SCORE
    // ==========================================

    private double calculateDistributionScore(List<Integer> counts) {
        if (counts.isEmpty()) {
            return 0.0;
        }

        long total = 0;
        double actualSquares = 0.0;
        for (int count : counts) {
            if (count < 0) {
                throw new IllegalStateException("Match distribution cannot contain negative counts.");
            }
            total += count;
            actualSquares += (double) count * count;
        }

        if (total == 0) {
            return 0.0;
        }

        int days = counts.size();
        long base = total / days;
        long remainder = total % days;

        // Best integer distribution: counts differ by at most one match.
        double idealSquares = (days - remainder) * (double) base * base
                + remainder * (double) (base + 1) * (base + 1);

        // Worst theoretical distribution: all matches occur on one day.
        double worstSquares = (double) total * total;
        double range = worstSquares - idealSquares;
        if (range <= 0.0) {
            return 100.0;
        }

        double score = 100.0 * (worstSquares - actualSquares) / range;
        return Math.max(0.0, Math.min(100.0, score));
    }

    // ==========================================
    // 21. RESOLVE SCHEDULE BALANCE RATING
    // ==========================================

    private String resolveBalanceRating(double score) {
        if (score >= 90.0) return "EXCELLENT";
        if (score >= 80.0) return "VERY_GOOD";
        if (score >= 70.0) return "GOOD";
        if (score >= 50.0) return "FAIR";
        return "POOR";
    }

    // ==========================================
    // 22. POPULATE ANALYSIS MESSAGES
    // ==========================================

    private void populateAnalysisMessages(ScheduleAnalysisResponse analysis) {
        List<String> strengths = new ArrayList<>();
        List<String> observations = new ArrayList<>();
        List<String> warnings = new ArrayList<>();
        List<String> errors = new ArrayList<>();

        ScheduleCapacityResponse capacity = analysis.getCapacity();

        // Capacity and allocation
        if (capacity.isSufficientCapacity()) {
            strengths.add("Available match slots meet the required match count.");
            observations.add("Spare match slots: " + capacity.getSpareSlots());
            if (capacity.getSpareSlots() == 0) {
                warnings.add("No spare match slots are available for unexpected delays.");
            }
        } else {
            errors.add("Insufficient schedule capacity.");
        }

        if (analysis.isAllocationSuccessful()) {
            strengths.add("All required league and playoff matches are allocated.");
        } else {
            errors.add("Match allocation is incomplete. Unallocated matches: "
                    + analysis.getUnallocatedMatches());
        }

        // Mandatory fairness constraints
        if (analysis.isValidationPerformed()) {
            if (!analysis.isEqualLeagueMatchDistribution()) {
                errors.add("Required league match distribution is not satisfied.");
            }
            if (!analysis.isDailyMatchLimitSatisfied()) {
                errors.add("A team exceeds the configured daily league match limit.");
            }
            if (!analysis.isMinimumRestSatisfied()) {
                errors.add("Minimum league rest requirements are not satisfied.");
            }
            if (!analysis.isAppearanceGapSatisfied()) {
                errors.add("Minimum league appearance gap requirements are not satisfied.");
            }
            if (!analysis.isNoTeamOverlaps()) {
                errors.add("Overlapping team appearances detected.");
            }
            if (!analysis.isNoGroundOverlaps()) {
                errors.add("Overlapping ground bookings detected.");
            }
            if (analysis.isPlayoffsEnabled()) {
                if (!analysis.isPlayoffAllocationSuccessful()) {
                    errors.add("Playoff allocation is incomplete.");
                }
                if (!analysis.isPlayoffDependenciesSatisfied()) {
                    errors.add("Playoff dependencies are not satisfied.");
                }
                if (!Boolean.TRUE.equals(analysis.getLeagueToPlayoffRestSatisfied())) {
                    errors.add("League-to-playoff rest requirement is not satisfied.");
                }
            }
            if (analysis.isAllMandatoryConstraintsSatisfied()) {
                strengths.add("All mandatory scheduling constraints are satisfied.");
            } else if (errors.isEmpty()) {
                errors.add("Mandatory schedule validation failed.");
            }
        } else {
            errors.add("Mandatory schedule validation has not been completed.");
        }

        // Day and team workload observations
        observations.add("Daily match count ranges from "
                + analysis.getMinimumMatchesPerDay() + " to "
                + analysis.getMaximumMatchesPerDay() + ".");
        if (analysis.getUnusedPlayingDays() > 0) {
            observations.add("Unused available playing days: "
                    + analysis.getUnusedPlayingDays());
        }
        observations.add("Teams with at least one available day without league matches: "
                + analysis.getTeamsWithDaysWithoutMatches());

        // Quality scores are advisory, not mandatory constraints.
        observations.add("Overall balance score: " + analysis.getOverallBalanceScore()
                + "/100 (" + analysis.getBalanceRating() + ").");
        if (analysis.getOverallBalanceScore() >= 90.0) {
            strengths.add("Excellent match distribution balance.");
        } else if (analysis.getOverallBalanceScore() < 70.0) {
            warnings.add("Schedule distribution could be improved. Review daily and team workloads.");
        }

        analysis.setStrengths(strengths);
        analysis.setObservations(observations);
        analysis.setWarnings(warnings);
        analysis.setErrors(errors);
    }

    private record MatchInterval(LocalDateTime start, LocalDateTime end) {
    }
}
