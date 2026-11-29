package com.auction.matchschedule.engine;

import java.time.Duration;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

import org.springframework.stereotype.Component;

import com.auction.matchschedule.dto.request.MatchScheduleCreateRequest;
import com.auction.matchschedule.dto.response.preview.ScheduleCapacityResponse;
import com.auction.matchschedule.engine.LeagueMatchCountCalculator.LeagueMatchCountResult;
import com.auction.matchschedule.engine.PlayoffMatchCountCalculator.PlayoffMatchCountResult;
import com.auction.matchschedule.engine.MatchTimeSlotGenerator.MatchTimeSlot;

@Component
public class ScheduleCapacityCalculator {

    // ==========================================
    // PREVIEW RESOURCE LIMITS
    // ==========================================

    private static final int MAX_CALENDAR_DAYS = 366;

    private static final long MAX_AVAILABLE_SLOTS = 100_000L;

    private static final int MAX_GROUNDS = 20;

    // ==========================================
    // DEPENDENCIES
    // ==========================================

    private final SchedulingCalendarConfigFactory
            schedulingCalendarConfigFactory;

    private final LeagueMatchCountCalculator
            leagueMatchCountCalculator;

    private final PlayoffMatchCountCalculator
            playoffMatchCountCalculator;

    private final AllowedPlayingDateGenerator
            allowedPlayingDateGenerator;

    private final MatchTimeSlotGenerator
            matchTimeSlotGenerator;

    // ==========================================
    // CONSTRUCTOR
    // ==========================================

    public ScheduleCapacityCalculator(
            SchedulingCalendarConfigFactory
                    schedulingCalendarConfigFactory,
            LeagueMatchCountCalculator
                    leagueMatchCountCalculator,
            PlayoffMatchCountCalculator
                    playoffMatchCountCalculator,
            AllowedPlayingDateGenerator
                    allowedPlayingDateGenerator,
            MatchTimeSlotGenerator
                    matchTimeSlotGenerator) {

        this.schedulingCalendarConfigFactory =
                schedulingCalendarConfigFactory;

        this.leagueMatchCountCalculator =
                leagueMatchCountCalculator;

        this.playoffMatchCountCalculator =
                playoffMatchCountCalculator;

        this.allowedPlayingDateGenerator =
                allowedPlayingDateGenerator;

        this.matchTimeSlotGenerator =
                matchTimeSlotGenerator;
    }

    // ==========================================
    // CALCULATE SCHEDULE CAPACITY
    // ==========================================

    public ScheduleCapacityResponse calculate(
            MatchScheduleCreateRequest request,
            int totalTeams) {

        if (request == null) {

            throw new IllegalArgumentException(
                    "Match schedule create request is required.");
        }

        // ==========================================
        // 1. BUILD CALENDAR CONFIGURATION
        // ==========================================

        SchedulingCalendarConfig config =
                schedulingCalendarConfigFactory
                        .fromRequest(request);

        validateCalendarConfiguration(config);

        // ==========================================
        // 2. CALCULATE REQUIRED LEAGUE MATCHES
        // ==========================================

        LeagueMatchCountResult leagueResult =
                leagueMatchCountCalculator.calculate(
                        totalTeams,
                        request.getLeagueFormat(),
                        request.getOpponentsToSkip());

        // ==========================================
        // 3. CALCULATE REQUIRED PLAYOFF MATCHES
        // ==========================================

        PlayoffMatchCountResult playoffResult =
                playoffMatchCountCalculator.calculate(
                        totalTeams,
                        request.getPlayoffFormat());

        // ==========================================
        // 4. CALCULATE TOTAL REQUIRED MATCHES
        // ==========================================

        int totalRequiredMatches = Math.addExact(
                leagueResult.totalLeagueMatches(),
                playoffResult.totalPlayoffMatches());

        // ==========================================
        // 5. CALCULATE TOTAL CALENDAR DAYS
        // ==========================================

        int totalCalendarDays =
                calculateTotalCalendarDays(config);

        // ==========================================
        // 6. GENERATE AVAILABLE PLAYING DATES
        // ==========================================

        List<LocalDate> availablePlayingDates =
                allowedPlayingDateGenerator.generate(config);

        int availablePlayingDays =
                availablePlayingDates.size();

        // ==========================================
        // 7. CALCULATE DAILY PLAYING MINUTES
        // ==========================================

        long dailyPlayingMinutes =
                Duration.between(
                        config.getDailyStartTime(),
                        config.getDailyEndTime())
                .toMinutes();

        // ==========================================
        // 8. VALIDATE ESTIMATED SLOT COUNT
        // ==========================================

        validateEstimatedSlotCount(
                config,
                availablePlayingDays,
                dailyPlayingMinutes);

        // ==========================================
        // 9. GENERATE AVAILABLE MATCH SLOTS
        // ==========================================

        List<MatchTimeSlot> availableSlots =
                matchTimeSlotGenerator.generate(
                        availablePlayingDates,
                        config);

        long totalAvailableSlots =
                availableSlots.size();

        int slotsPerDay =
                availableSlots.size()
                        / availablePlayingDays;

        int slotsPerGroundPerDay =
                slotsPerDay
                        / config.getNumberOfGrounds();

        // ==========================================
        // 10. BUILD CAPACITY RESPONSE
        // ==========================================

        ScheduleCapacityResponse capacity =
                new ScheduleCapacityResponse();

        // Tournament configuration

        capacity.setTotalTeams(
                leagueResult.totalTeams());

        capacity.setQualifyingTeamCount(
                playoffResult.qualifyingTeamCount());

        // Required matches

        capacity.setTotalLeagueMatches(
                leagueResult.totalLeagueMatches());

        capacity.setTotalPlayoffMatches(
                playoffResult.totalPlayoffMatches());

        capacity.setTotalRequiredMatches(
                totalRequiredMatches);

        capacity.setLeagueMatchesPerTeam(
                leagueResult.leagueMatchesPerTeam());

        // Playing day configuration

        capacity.setTotalCalendarDays(
                totalCalendarDays);

        capacity.setAvailablePlayingDays(
                availablePlayingDays);

        capacity.setNumberOfGrounds(
                config.getNumberOfGrounds());

        // Daily playing capacity

        capacity.setDailyPlayingMinutes(
                dailyPlayingMinutes);

        capacity.setMatchDurationMinutes(
                config.getMatchDurationMinutes());

        capacity.setBreakBetweenMatchesMinutes(
                config.getBreakBetweenMatchesMinutes());

        capacity.setSlotsPerGroundPerDay(
                slotsPerGroundPerDay);

        capacity.setSlotsPerDay(
                slotsPerDay);

        // Overall schedule capacity

        capacity.setTotalAvailableSlots(
                totalAvailableSlots);

        // Capacity analysis

        populateCapacityAnalysis(capacity);

        return capacity;
    }

    // ==========================================
    // CALCULATE TOTAL CALENDAR DAYS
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
    // VALIDATE CALENDAR CONFIGURATION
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
    // VALIDATE ESTIMATED SLOT COUNT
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
    // POPULATE CAPACITY ANALYSIS
    // ==========================================

    private void populateCapacityAnalysis(
            ScheduleCapacityResponse capacity) {

        long requiredMatches =
                capacity.getTotalRequiredMatches();

        long availableSlots =
                capacity.getTotalAvailableSlots();

        long spareSlots =
                Math.max(0L,
                        availableSlots - requiredMatches);

        long additionalSlotsRequired =
                Math.max(0L,
                        requiredMatches - availableSlots);

        if (availableSlots <= 0) {

            throw new IllegalStateException(
                    "No available match slots were generated.");
        }

        double utilizationPercentage =
                (requiredMatches * 100.0)
                        / availableSlots;

        utilizationPercentage =
                Math.round(utilizationPercentage * 100.0)
                        / 100.0;

        capacity.setSpareSlots(
                spareSlots);

        capacity.setAdditionalSlotsRequired(
                additionalSlotsRequired);

        capacity.setRequiredCapacityUtilizationPercentage(
                utilizationPercentage);

        capacity.setSufficientCapacity(
                availableSlots >= requiredMatches);
    }

}