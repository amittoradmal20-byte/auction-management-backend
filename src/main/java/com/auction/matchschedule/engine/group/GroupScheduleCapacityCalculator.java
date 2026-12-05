package com.auction.matchschedule.engine.group;

import java.time.Duration;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Component;

import com.auction.matchschedule.engine.AllowedPlayingDateGenerator;
import com.auction.matchschedule.engine.LeagueMatchCountCalculator;
import com.auction.matchschedule.engine.MatchTimeSlotGenerator;
import com.auction.matchschedule.engine.MatchTimeSlotGenerator.MatchTimeSlot;
import com.auction.matchschedule.engine.PlayoffMatchCountCalculator;
import com.auction.matchschedule.engine.SchedulingCalendarConfig;
import com.auction.matchschedule.engine.group.model.GroupScheduleSimulationRequest;

/** Raw calendar capacity, not a guarantee of feasible fixture allocation. */
@Component
public class GroupScheduleCapacityCalculator {

    // ==========================================
    // 1. RESOURCE LIMITS AND DEPENDENCIES
    // ==========================================
    private static final int MAX_CALENDAR_DAYS = 366;
    private static final long MAX_AVAILABLE_SLOTS = 100_000L;
    private static final int MAX_GROUNDS = 20;

    private final LeagueMatchCountCalculator leagueCalculator;
    private final PlayoffMatchCountCalculator playoffCalculator;
    private final AllowedPlayingDateGenerator dateGenerator;
    private final MatchTimeSlotGenerator slotGenerator;

    // ==========================================
    // 2. CONSTRUCTOR
    // ==========================================
    public GroupScheduleCapacityCalculator(LeagueMatchCountCalculator leagueCalculator,
            PlayoffMatchCountCalculator playoffCalculator,
            AllowedPlayingDateGenerator dateGenerator, MatchTimeSlotGenerator slotGenerator) {
        this.leagueCalculator = leagueCalculator;
        this.playoffCalculator = playoffCalculator;
        this.dateGenerator = dateGenerator;
        this.slotGenerator = slotGenerator;
    }

    // ==========================================
    // 3. CALCULATE GROUP AND CALENDAR CAPACITY
    // ==========================================
    public GroupCapacityResult calculate(GroupScheduleSimulationRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("Group simulation request is required.");
        }
        var config = request.calendarConfig();
        validateCalendarConfiguration(config);
        int calendarDays = calculateTotalCalendarDays(config);
        List<GroupCapacity> groups = new ArrayList<>();
        int leagueMatches = 0;
        for (var group : request.pairingRequest().groups()) {
            var count = leagueCalculator.calculate(group.totalTeams(), "SINGLE_ROUND_ROBIN", 0);
            groups.add(new GroupCapacity(group.groupId(), group.groupName(), group.totalTeams(),
                    count.leagueMatchesPerTeam(), count.totalLeagueMatches()));
            leagueMatches = Math.addExact(leagueMatches, count.totalLeagueMatches());
        }
        int teams = request.pairingRequest().totalTeams();
        int qualifiers = request.bracketRequest() == null ? 0 : request.bracketRequest().totalQualifiers();
        var playoff = playoffCalculator.calculate(teams,
                request.bracketRequest() == null ? "NONE" : "SINGLE_ELIMINATION", qualifiers);
        int required = Math.addExact(leagueMatches, playoff.totalPlayoffMatches());
        List<LocalDate> dates = dateGenerator.generate(config);
        long dailyMinutes = Duration.between(config.getDailyStartTime(), config.getDailyEndTime()).toMinutes();
        validateEstimatedSlotCount(config, dates.size(), dailyMinutes);
        List<MatchTimeSlot> slots = slotGenerator.generate(dates, config);
        if (slots.isEmpty() || slots.size() > MAX_AVAILABLE_SLOTS) {
            throw new IllegalStateException("Available match slot count is outside supported limits.");
        }
        return new GroupCapacityResult(groups, teams, qualifiers, leagueMatches,
                playoff.totalPlayoffMatches(), required, calendarDays, dates, slots);
    }

    // ==========================================
    // 4. CALCULATE TOTAL CALENDAR DAYS
    // ==========================================

    private int calculateTotalCalendarDays(
            SchedulingCalendarConfig config) {

        long totalCalendarDays =
                ChronoUnit.DAYS.between(
                        config.getStartDate(),
                        config.getEndDate()) + 1;

        if (totalCalendarDays > MAX_CALENDAR_DAYS) {

            throw new IllegalArgumentException(
                    "Schedule preview supports a maximum of "
                    + MAX_CALENDAR_DAYS
                    + " calendar days.");
        }

        return Math.toIntExact(totalCalendarDays);
    }

    // ==========================================
    // 5. VALIDATE CALENDAR CONFIGURATION
    // ==========================================

    private void validateCalendarConfiguration(
            SchedulingCalendarConfig config) {

        if (config.getSchedulingType() == null) {

            throw new IllegalArgumentException(
                    "Scheduling type is required.");
        }

        if (config.getStartDate() == null
                || config.getEndDate() == null) {

            throw new IllegalArgumentException(
                    "Start date and end date are required.");
        }

        if (config.getEndDate()
                .isBefore(config.getStartDate())) {

            throw new IllegalArgumentException(
                    "End date cannot be before start date.");
        }

        if (LocalDate.MAX.equals(config.getEndDate())) {

            throw new IllegalArgumentException(
                    "End date exceeds the supported calendar range.");
        }

        if (config.getDailyStartTime() == null
                || config.getDailyEndTime() == null) {

            throw new IllegalArgumentException(
                    "Daily start and end times are required.");
        }

        if (!config.getDailyEndTime()
                .isAfter(config.getDailyStartTime())) {

            throw new IllegalArgumentException(
                    "Daily end time must be after start time.");
        }

        if (config.getMatchDurationMinutes() == null
                || config.getMatchDurationMinutes() <= 0) {

            throw new IllegalArgumentException(
                    "Match duration must be greater than zero.");
        }

        if (config.getBreakBetweenMatchesMinutes() == null
                || config.getBreakBetweenMatchesMinutes() < 0) {

            throw new IllegalArgumentException(
                    "Break between matches must be zero or greater.");
        }

        if (config.getMinimumRestMinutes() == null
                || config.getMinimumRestMinutes() < 0) {

            throw new IllegalArgumentException(
                    "Minimum rest must be zero or greater.");
        }

        if (config.getMinimumMatchesBetweenAppearances() == null
                || config.getMinimumMatchesBetweenAppearances() < 1) {

            throw new IllegalArgumentException(
                    "Minimum matches between appearances "
                    + "must be at least one.");
        }

        if (config.getMaxMatchesPerTeamPerDay() == null
                || config.getMaxMatchesPerTeamPerDay() < 1) {

            throw new IllegalArgumentException(
                    "Maximum matches per team per day "
                    + "must be at least one.");
        }

        if (config.getNumberOfGrounds() == null
                || config.getNumberOfGrounds() < 1
                || config.getNumberOfGrounds() > MAX_GROUNDS) {

            throw new IllegalArgumentException(
                    "Number of grounds must be between 1 and "
                    + MAX_GROUNDS + ".");
        }

        long dailyPlayingMinutes =
                Duration.between(
                        config.getDailyStartTime(),
                        config.getDailyEndTime())
                .toMinutes();

        if (config.getMatchDurationMinutes()
                > dailyPlayingMinutes) {

            throw new IllegalArgumentException(
                    "Match duration exceeds available "
                    + "daily playing hours.");
        }
    }

    // ==========================================
    // 6. VALIDATE ESTIMATED SLOT COUNT
    // ==========================================

    private void validateEstimatedSlotCount(
            SchedulingCalendarConfig config,
            int availablePlayingDays,
            long dailyPlayingMinutes) {

        long matchDuration =
                config.getMatchDurationMinutes();

        long breakDuration =
                config.getBreakBetweenMatchesMinutes();

        long estimatedSlotsPerGroundPerDay =
                (dailyPlayingMinutes + breakDuration)
                        / (matchDuration + breakDuration);

        long estimatedTotalSlots =
                estimatedSlotsPerGroundPerDay
                        * config.getNumberOfGrounds()
                        * availablePlayingDays;

        if (estimatedTotalSlots > MAX_AVAILABLE_SLOTS) {

            throw new IllegalArgumentException(
                    "Schedule preview exceeds the supported limit of "
                    + MAX_AVAILABLE_SLOTS
                    + " available match slots.");
        }
    }

    // ==========================================
    // 7. IMMUTABLE CAPACITY RESULTS
    // ==========================================
    public record GroupCapacity(UUID groupId, String groupName, int totalTeams,
            int leagueMatchesPerTeam, int totalLeagueMatches) { }

    public record GroupCapacityResult(List<GroupCapacity> groups, int totalTeams,
            int qualifyingTeamCount, int totalLeagueMatches, int totalPlayoffMatches,
            int totalRequiredMatches, int totalCalendarDays,
            List<LocalDate> playingDates, List<MatchTimeSlot> availableSlots) {
        public GroupCapacityResult {
            groups = List.copyOf(groups);
            playingDates = List.copyOf(playingDates);
            availableSlots = List.copyOf(availableSlots);
        }
        public int totalGroups() { return groups.size(); }
        public int availablePlayingDays() { return playingDates.size(); }
        public int totalAvailableSlots() { return availableSlots.size(); }
        public boolean sufficientCapacity() { return totalAvailableSlots() >= totalRequiredMatches; }
        public long spareSlots() { return Math.max(0L, (long) totalAvailableSlots() - totalRequiredMatches); }
        public long additionalSlotsRequired() { return Math.max(0L, (long) totalRequiredMatches - totalAvailableSlots()); }
        public double requiredCapacityUtilizationPercentage() {
            return Math.round(totalRequiredMatches * 10000.0 / totalAvailableSlots()) / 100.0;
        }
    }
}
