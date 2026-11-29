package com.auction.matchschedule.engine;

import java.util.HashSet;
import java.util.Set;

import org.springframework.stereotype.Component;

import com.auction.matchschedule.dto.request.MatchScheduleCreateRequest;

@Component
public class SchedulingCalendarConfigFactory {

    // ==========================================
    // CREATE CALENDAR CONFIGURATION FROM REQUEST
    // ==========================================

    public SchedulingCalendarConfig fromRequest(
            MatchScheduleCreateRequest request) {

        if (request == null) {
            throw new IllegalArgumentException(
                    "Match schedule create request is required.");
        }

        SchedulingCalendarConfig config =
                new SchedulingCalendarConfig();

        // ==========================================
        // 1. SCHEDULING TYPE
        // ==========================================

        config.setSchedulingType(
                request.getSchedulingType());

        // ==========================================
        // 2. TOURNAMENT DATE RANGE
        // ==========================================

        config.setStartDate(
                request.getStartDate());

        config.setEndDate(
                request.getEndDate());

        // ==========================================
        // 3. ALLOWED PLAYING DAYS
        // ==========================================

        config.setAllowedDaysOfWeek(
                copySet(
                        request.getAllowedDaysOfWeek(),
                        "Allowed days of week"));

        config.setSelectedDates(
                copySet(
                        request.getSelectedDates(),
                        "Selected dates"));

        config.setExcludedDates(
                copySet(
                        request.getExcludedDates(),
                        "Excluded dates"));

        // ==========================================
        // 4. DAILY MATCH TIMINGS
        // ==========================================

        config.setDailyStartTime(
                request.getDailyStartTime());

        config.setDailyEndTime(
                request.getDailyEndTime());

        config.setMatchDurationMinutes(
                request.getMatchDurationMinutes());

        config.setBreakBetweenMatchesMinutes(
                request.getBreakBetweenMatchesMinutes());

        // ==========================================
        // 5. MATCH FAIRNESS
        // ==========================================

        config.setMinimumRestMinutes(
                request.getMinimumRestMinutes());

        config.setMinimumMatchesBetweenAppearances(
                request.getMinimumMatchesBetweenAppearances());

        config.setMaxMatchesPerTeamPerDay(
                request.getMaxMatchesPerTeamPerDay());

        // ==========================================
        // 6. GROUND CONFIGURATION
        // ==========================================

        config.setNumberOfGrounds(
                request.getNumberOfGrounds());

        return config;
    }

    // ==========================================
    // DEFENSIVE COLLECTION COPY
    // ==========================================

    private <T> Set<T> copySet(
            Set<T> source,
            String fieldName) {

        if (source == null) {
            return new HashSet<>();
        }

        Set<T> copy = new HashSet<>(source);

        if (copy.contains(null)) {
            throw new IllegalArgumentException(
                    fieldName + " cannot contain null values.");
        }

        return copy;
    }

}