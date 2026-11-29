package com.auction.matchschedule.engine;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.HashSet;
import java.util.Set;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import org.springframework.stereotype.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import com.auction.matchschedule.enums.PlayoffFormat;
import com.auction.tournamentteam.entity.TournamentTeam;

import com.auction.matchschedule.dto.response.preview.ScheduleTeamAnalysisResponse;

import com.auction.matchschedule.dto.request.MatchScheduleCreateRequest;
import com.auction.matchschedule.dto.response.preview.ScheduleAnalysisResponse;
import com.auction.matchschedule.dto.response.preview.ScheduleCapacityResponse;
import com.auction.matchschedule.dto.response.preview.ScheduleRecommendationResponse;

@Component
public class ScheduleRecommendationEngine {

    // ==========================================
    // RECOMMENDATION CATEGORIES
    // ==========================================
    private static final String CATEGORY_CAPACITY = "CAPACITY";
    private static final String CATEGORY_DAY_BALANCE = "DAY_BALANCE";
    private static final String CATEGORY_TEAM_BALANCE = "TEAM_BALANCE";
    private static final String CATEGORY_FAIRNESS = "FAIRNESS";
    private static final String CATEGORY_BUFFER_CAPACITY = "BUFFER_CAPACITY";
    private static final String CATEGORY_OPTIMIZATION = "OPTIMIZATION";

    // ==========================================
    // SEVERITIES AND PRIORITIES
    // ==========================================
    private static final String SEVERITY_CRITICAL = "CRITICAL";
    private static final String SEVERITY_HIGH = "HIGH";
    private static final String SEVERITY_MEDIUM = "MEDIUM";
    private static final String SEVERITY_LOW = "LOW";
    private static final int PRIORITY_CRITICAL = 1;
    private static final int PRIORITY_HIGH = 2;
    private static final int PRIORITY_MEDIUM = 3;
    private static final int PRIORITY_LOW = 4;

    // ==========================================
    // BALANCE AND CAPACITY THRESHOLDS
    // ==========================================
    private static final double EXCELLENT_BALANCE_SCORE = 90.0;
    private static final double GOOD_BALANCE_SCORE = 70.0;
    private static final int MAXIMUM_GROUNDS = 20;
    private static final int MAXIMUM_CALENDAR_DAYS = 366;

    private static final Logger log = LoggerFactory.getLogger(ScheduleRecommendationEngine.class);
    private static final int MAXIMUM_ALTERNATIVE_SIMULATIONS = 6;

    private final ScheduleCapacityCalculator capacityCalculator;
    private final SchedulingCalendarConfigFactory calendarConfigFactory;
    private final ScheduleSimulationEngine simulationEngine;
    private final ScheduleAnalysisEngine analysisEngine;

    public ScheduleRecommendationEngine(ScheduleCapacityCalculator capacityCalculator,
            SchedulingCalendarConfigFactory calendarConfigFactory,
            ScheduleSimulationEngine simulationEngine,
            ScheduleAnalysisEngine analysisEngine) {
        this.capacityCalculator = capacityCalculator;
        this.calendarConfigFactory = calendarConfigFactory;
        this.simulationEngine = simulationEngine;
        this.analysisEngine = analysisEngine;
    }

    // ==========================================
    // 1. GENERATE SCHEDULE RECOMMENDATIONS
    // ==========================================
    public List<ScheduleRecommendationResponse> generateRecommendations(
            MatchScheduleCreateRequest request,
            ScheduleCapacityResponse capacity,
            ScheduleAnalysisResponse analysis) {
        return generateRecommendations(request, capacity, analysis, null, null);
    }

    public List<ScheduleRecommendationResponse> generateRecommendations(
            MatchScheduleCreateRequest request,
            ScheduleCapacityResponse capacity,
            ScheduleAnalysisResponse analysis,
            List<TournamentTeam> randomizedTeams,
            Long resolvedSeed) {

        // STEP 1: VALIDATE INPUTS
        validateInputs(request, capacity, analysis);

        // STEP 2: INITIALIZE RECOMMENDATIONS
        List<ScheduleRecommendationResponse> recommendations = new ArrayList<>();

        // STEP 3: GENERATE CAPACITY RECOMMENDATIONS
        generateCapacityRecommendations(recommendations, request, capacity, analysis);

        // STEP 4: GENERATE DAY BALANCE RECOMMENDATIONS
        generateDayBalanceRecommendations(recommendations, capacity, analysis);

        // STEP 5: GENERATE TEAM BALANCE RECOMMENDATIONS
        generateTeamBalanceRecommendations(recommendations, capacity, analysis);

        // STEP 6: GENERATE ALTERNATIVE CONFIGURATIONS
        generateAlternativeConfigurations(request, capacity, recommendations);

        // STEP 7: SIMULATE AND VERIFY RECOMMENDATIONS
        if (randomizedTeams != null || resolvedSeed != null) {
            validateSimulationContext(capacity, randomizedTeams, resolvedSeed);
            sortRecommendations(recommendations);
            simulateRecommendations(recommendations, randomizedTeams, resolvedSeed);
        }

        // STEP 8: VERIFY IMPROVEMENTS AND RANK RECOMMENDATIONS
        verifyAndRankRecommendations(recommendations);

        // STEP 9: RETURN RECOMMENDATIONS
        return recommendations;
    }

    // ==========================================
    // 2. VALIDATE RECOMMENDATION INPUTS
    // ==========================================
    private void validateInputs(MatchScheduleCreateRequest request,
            ScheduleCapacityResponse capacity, ScheduleAnalysisResponse analysis) {
        if (request == null) {
            throw new IllegalArgumentException("Schedule configuration is required for recommendation generation.");
        }
        if (request.getTournamentId() == null) {
            throw new IllegalArgumentException("Tournament ID is required for recommendation generation.");
        }
        if (capacity == null) {
            throw new IllegalArgumentException("Schedule capacity is required for recommendation generation.");
        }
        if (capacity.getTotalTeams() < 2) {
            throw new IllegalArgumentException("At least two tournament teams are required for recommendation generation.");
        }
        if (capacity.getTotalRequiredMatches() <= 0) {
            throw new IllegalArgumentException("Required match count must be positive.");
        }
        if (capacity.getTotalAvailableSlots() < 0) {
            throw new IllegalArgumentException("Available match slots cannot be negative.");
        }
        // Analysis is optional when simulation cannot be performed.
        if (analysis != null) {
            validateAnalysisCapacity(capacity, analysis);
        }
    }

    // ==========================================
    // 3. VALIDATE ANALYSIS CAPACITY
    // ==========================================
    private void validateAnalysisCapacity(ScheduleCapacityResponse capacity,
            ScheduleAnalysisResponse analysis) {
        ScheduleCapacityResponse analyzedCapacity = analysis.getCapacity();
        if (analyzedCapacity == null) {
            throw new IllegalArgumentException("Schedule analysis must contain capacity information.");
        }
        if (capacity.getTotalTeams() != analyzedCapacity.getTotalTeams()) {
            throw new IllegalArgumentException("Recommendation capacity team count does not match schedule analysis.");
        }
        if (capacity.getTotalRequiredMatches() != analyzedCapacity.getTotalRequiredMatches()) {
            throw new IllegalArgumentException("Recommendation required match count does not match schedule analysis.");
        }
        if (capacity.getTotalAvailableSlots() != analyzedCapacity.getTotalAvailableSlots()) {
            throw new IllegalArgumentException("Recommendation available slot count does not match schedule analysis.");
        }
    }

    // ==========================================
    // 4. BUILD BASE RECOMMENDATION
    // ==========================================
    private ScheduleRecommendationResponse buildRecommendation(
            String recommendationCode, String category, String severity, int priority,
            String title, String description, String reason, String expectedBenefit,
            ScheduleCapacityResponse capacity, ScheduleAnalysisResponse analysis) {
        ScheduleRecommendationResponse recommendation = new ScheduleRecommendationResponse();
        recommendation.setRecommendationCode(recommendationCode);
        recommendation.setCategory(category);
        recommendation.setSeverity(severity);
        recommendation.setPriority(priority);
        recommendation.setTitle(title);
        recommendation.setDescription(description);
        recommendation.setReason(reason);
        recommendation.setExpectedBenefit(expectedBenefit);
        recommendation.setCurrentCapacity(capacity);
        if (analysis != null) {
            recommendation.setCurrentDayAnalysis(new ArrayList<>(analysis.getDayAnalysis()));
            recommendation.setCurrentTeamAnalysis(new ArrayList<>(analysis.getTeamAnalysis()));
            recommendation.setCurrentBalanceScore(analysis.getOverallBalanceScore());
        }
        recommendation.setSimulationPerformed(false);
        recommendation.setSimulationSuccessful(null);
        recommendation.setSimulationMessage("Recommendation simulation has not been performed.");
        recommendation.setImprovementVerified(false);
        recommendation.setApplicable(false);
        recommendation.setRequiresOrganizerApproval(true);
        return recommendation;
    }

    // ==========================================
    // 5. SORT RECOMMENDATIONS
    // ==========================================
    private void sortRecommendations(List<ScheduleRecommendationResponse> recommendations) {
        recommendations.sort(Comparator.comparingInt(ScheduleRecommendationResponse::getPriority)
                .thenComparing(ScheduleRecommendationResponse::getRecommendationCode));
    }

    // ==========================================
    // 6. GENERATE CAPACITY RECOMMENDATIONS
    // ==========================================
    private void generateCapacityRecommendations(List<ScheduleRecommendationResponse> recommendations,
            MatchScheduleCreateRequest request, ScheduleCapacityResponse capacity,
            ScheduleAnalysisResponse analysis) {
        long requiredMatches = capacity.getTotalRequiredMatches();
        long availableSlots = capacity.getTotalAvailableSlots();
        if (availableSlots < requiredMatches) {
            generatePlayingDaysRecommendation(recommendations, capacity, analysis);
            generateDailyHoursRecommendation(recommendations, capacity, analysis);
            generateGroundCapacityRecommendation(recommendations, capacity, analysis);
            return;
        }
        if (availableSlots == requiredMatches) {
            generateBufferCapacityRecommendation(recommendations, capacity, analysis);
        }
    }

    // ==========================================
    // 7. GENERATE PLAYING DAYS RECOMMENDATION
    // ==========================================
    private void generatePlayingDaysRecommendation(List<ScheduleRecommendationResponse> recommendations,
            ScheduleCapacityResponse capacity, ScheduleAnalysisResponse analysis) {
        int currentPlayingDays = capacity.getAvailablePlayingDays();
        long slotsPerDay = capacity.getSlotsPerDay();
        if (slotsPerDay <= 0) {
            return;
        }
        long requiredPlayingDays = divideAndRoundUp(capacity.getTotalRequiredMatches(), slotsPerDay);
        if (requiredPlayingDays <= currentPlayingDays || requiredPlayingDays > MAXIMUM_CALENDAR_DAYS) {
            return;
        }
        long additionalPlayingDays = requiredPlayingDays - currentPlayingDays;
        long estimatedAvailableSlots = requiredPlayingDays * slotsPerDay;
        ScheduleRecommendationResponse recommendation = buildRecommendation(
                "INCREASE_PLAYING_DAYS", CATEGORY_CAPACITY, SEVERITY_CRITICAL, PRIORITY_CRITICAL,
                "Increase available playing days", "Increase the number of available playing dates.",
                "The current playing dates do not provide enough match slots.",
                "Provide sufficient theoretical match capacity.", capacity, analysis);
        recommendation.getCurrentValues().put("availablePlayingDays", currentPlayingDays);
        recommendation.getCurrentValues().put("totalAvailableSlots", capacity.getTotalAvailableSlots());
        recommendation.getRecommendedValues().put("availablePlayingDays", requiredPlayingDays);
        recommendation.getRecommendedValues().put("additionalPlayingDays", additionalPlayingDays);
        recommendation.getRecommendedValues().put("estimatedAvailableSlots", estimatedAvailableSlots);
        recommendation.getBenefits().add("Provides additional match scheduling opportunities.");
        recommendation.getBenefits().add("May improve team rest and match distribution.");
        recommendation.getWarnings().add("Additional playing dates must respect the scheduling type, allowed weekdays and excluded dates.");
        recommendation.getWarnings().add("The extended tournament calendar requires organizer approval.");
        recommendations.add(recommendation);
    }

    // ==========================================
    // 8. GENERATE DAILY HOURS RECOMMENDATION
    // ==========================================
    private void generateDailyHoursRecommendation(List<ScheduleRecommendationResponse> recommendations,
            ScheduleCapacityResponse capacity, ScheduleAnalysisResponse analysis) {
        int playingDays = capacity.getAvailablePlayingDays();
        int numberOfGrounds = capacity.getNumberOfGrounds();
        if (playingDays <= 0 || numberOfGrounds <= 0) {
            return;
        }
        long requiredSlotsPerGroundPerDay = divideAndRoundUp(capacity.getTotalRequiredMatches(),
                (long) playingDays * numberOfGrounds);
        long currentSlotsPerGroundPerDay = capacity.getSlotsPerGroundPerDay();
        if (requiredSlotsPerGroundPerDay <= currentSlotsPerGroundPerDay) {
            return;
        }
        long matchDuration = capacity.getMatchDurationMinutes();
        long breakDuration = capacity.getBreakBetweenMatchesMinutes();
        long requiredDailyPlayingMinutes = requiredSlotsPerGroundPerDay * matchDuration
                + (requiredSlotsPerGroundPerDay - 1) * breakDuration;
        long currentDailyPlayingMinutes = capacity.getDailyPlayingMinutes();
        if (requiredDailyPlayingMinutes <= currentDailyPlayingMinutes || requiredDailyPlayingMinutes > 1439) {
            return;
        }
        long additionalPlayingMinutes = requiredDailyPlayingMinutes - currentDailyPlayingMinutes;
        long estimatedAvailableSlots = requiredSlotsPerGroundPerDay * playingDays * numberOfGrounds;
        ScheduleRecommendationResponse recommendation = buildRecommendation(
                "EXTEND_DAILY_PLAYING_HOURS", CATEGORY_CAPACITY, SEVERITY_CRITICAL, PRIORITY_CRITICAL,
                "Extend daily playing hours", "Increase the daily playing time window.",
                "The current daily playing hours provide insufficient match slots.",
                "Accommodate more matches without increasing the number of playing dates.", capacity, analysis);
        recommendation.getCurrentValues().put("dailyPlayingMinutes", currentDailyPlayingMinutes);
        recommendation.getCurrentValues().put("slotsPerGroundPerDay", currentSlotsPerGroundPerDay);
        recommendation.getRecommendedValues().put("dailyPlayingMinutes", requiredDailyPlayingMinutes);
        recommendation.getRecommendedValues().put("additionalPlayingMinutes", additionalPlayingMinutes);
        recommendation.getRecommendedValues().put("slotsPerGroundPerDay", requiredSlotsPerGroundPerDay);
        recommendation.getRecommendedValues().put("estimatedAvailableSlots", estimatedAvailableSlots);
        recommendation.getBenefits().add("Increases daily match capacity.");
        recommendation.getBenefits().add("Preserves the existing match duration and breaks.");
        recommendation.getWarnings().add("Extended playing hours require ground availability, suitable lighting and organizer approval.");
        recommendations.add(recommendation);
    }

    // ==========================================
    // 9. GENERATE GROUND CAPACITY RECOMMENDATION
    // ==========================================
    private void generateGroundCapacityRecommendation(List<ScheduleRecommendationResponse> recommendations,
            ScheduleCapacityResponse capacity, ScheduleAnalysisResponse analysis) {
        int currentGrounds = capacity.getNumberOfGrounds();
        int playingDays = capacity.getAvailablePlayingDays();
        long slotsPerGround = (long) capacity.getSlotsPerGroundPerDay() * playingDays;
        if (slotsPerGround <= 0) {
            return;
        }
        long requiredGrounds = divideAndRoundUp(capacity.getTotalRequiredMatches(), slotsPerGround);
        if (requiredGrounds <= currentGrounds || requiredGrounds > MAXIMUM_GROUNDS) {
            return;
        }
        long additionalGrounds = requiredGrounds - currentGrounds;
        long estimatedAvailableSlots = requiredGrounds * slotsPerGround;
        ScheduleRecommendationResponse recommendation = buildRecommendation(
                "INCREASE_NUMBER_OF_GROUNDS", CATEGORY_CAPACITY, SEVERITY_CRITICAL, PRIORITY_CRITICAL,
                "Increase number of grounds", "Use additional cricket grounds for parallel match scheduling.",
                "The current ground capacity is insufficient.",
                "Increase available match slots without extending the tournament dates.", capacity, analysis);
        recommendation.getCurrentValues().put("numberOfGrounds", currentGrounds);
        recommendation.getCurrentValues().put("totalAvailableSlots", capacity.getTotalAvailableSlots());
        recommendation.getRecommendedValues().put("numberOfGrounds", requiredGrounds);
        recommendation.getRecommendedValues().put("additionalGrounds", additionalGrounds);
        recommendation.getRecommendedValues().put("estimatedAvailableSlots", estimatedAvailableSlots);
        recommendation.getBenefits().add("Supports additional parallel matches.");
        recommendation.getBenefits().add("Preserves the existing daily playing hours.");
        recommendation.getWarnings().add("Additional grounds may increase tournament costs.");
        recommendation.getWarnings().add("Parallel matches must satisfy team overlap and fairness constraints.");
        recommendations.add(recommendation);
    }

    // ==========================================
    // 10. GENERATE BUFFER CAPACITY RECOMMENDATION
    // ==========================================
    private void generateBufferCapacityRecommendation(List<ScheduleRecommendationResponse> recommendations,
            ScheduleCapacityResponse capacity, ScheduleAnalysisResponse analysis) {
        long requiredMatches = capacity.getTotalRequiredMatches();
        long recommendedSpareSlots = Math.max(1L, divideAndRoundUp(requiredMatches, 10L));
        long recommendedAvailableSlots = requiredMatches + recommendedSpareSlots;
        ScheduleRecommendationResponse recommendation = buildRecommendation(
                "ADD_BUFFER_CAPACITY", CATEGORY_BUFFER_CAPACITY, SEVERITY_MEDIUM, PRIORITY_MEDIUM,
                "Introduce spare match capacity", "Provide additional match slots as a tournament scheduling buffer.",
                "All available match slots are required to accommodate scheduled matches.",
                "Provide flexibility for unexpected delays and match rescheduling.", capacity, analysis);
        recommendation.getCurrentValues().put("spareSlots", 0L);
        recommendation.getCurrentValues().put("totalAvailableSlots", capacity.getTotalAvailableSlots());
        recommendation.getRecommendedValues().put("spareSlots", recommendedSpareSlots);
        recommendation.getRecommendedValues().put("targetAvailableSlots", recommendedAvailableSlots);
        recommendation.getBenefits().add("Provides additional scheduling flexibility.");
        recommendation.getBenefits().add("May reduce the impact of unexpected disruptions.");
        recommendation.getWarnings().add("Additional slots do not guarantee recovery from every tournament delay.");
        recommendations.add(recommendation);
    }

    // ==========================================
    // 11. DIVIDE AND ROUND UP
    // ==========================================
    private long divideAndRoundUp(long numerator, long denominator) {
        if (numerator < 0 || denominator <= 0) {
            throw new IllegalArgumentException("Invalid values for capacity calculation.");
        }
        return Math.ceilDiv(numerator, denominator);
    }

    // ==========================================
    // 12. GENERATE DAY BALANCE RECOMMENDATIONS
    // ==========================================
    private void generateDayBalanceRecommendations(
            List<ScheduleRecommendationResponse> recommendations,
            ScheduleCapacityResponse capacity,
            ScheduleAnalysisResponse analysis) {

        if (analysis == null || !analysis.isAllocationSuccessful()) {
            return;
        }

        int playingDays = capacity.getAvailablePlayingDays();
        int totalMatches = analysis.getTotalAllocatedMatches();
        Double score = analysis.getDayBalanceScore();

        if (playingDays < 2 || totalMatches <= 0 || score == null
                || !Double.isFinite(score)) {
            return;
        }

        int idealMinimum = totalMatches / playingDays;
        int idealMaximum = Math.ceilDiv(totalMatches, playingDays);
        int idealDifference = idealMaximum - idealMinimum;

        // Avoid duplicate recommendations for the same distribution issue.
        if (score < GOOD_BALANCE_SCORE
                || analysis.getDailyMatchDifference() > idealDifference) {
            generateDailyDistributionRecommendation(recommendations,
                    capacity, analysis, idealMinimum, idealMaximum);
        }
    }

    // ==========================================
    // 13. GENERATE DAILY DISTRIBUTION RECOMMENDATION
    // ==========================================
    private void generateDailyDistributionRecommendation(
            List<ScheduleRecommendationResponse> recommendations,
            ScheduleCapacityResponse capacity,
            ScheduleAnalysisResponse analysis,
            int idealMinimum, int idealMaximum) {

        boolean lowScore = analysis.getDayBalanceScore() < GOOD_BALANCE_SCORE;
        ScheduleRecommendationResponse recommendation = buildRecommendation(
                "IMPROVE_DAILY_MATCH_DISTRIBUTION", CATEGORY_DAY_BALANCE,
                lowScore ? SEVERITY_HIGH : SEVERITY_MEDIUM,
                lowScore ? PRIORITY_HIGH : PRIORITY_MEDIUM,
                "Improve daily match distribution",
                "Explore a more even distribution of league and playoff matches across available dates.",
                "The current daily match distribution differs from the theoretical balanced target.",
                "Reduce differences in daily workloads while preserving mandatory constraints.",
                capacity, analysis);

        recommendation.getCurrentValues().put("dayBalanceScore", analysis.getDayBalanceScore());
        recommendation.getCurrentValues().put("minimumMatchesPerDay", analysis.getMinimumMatchesPerDay());
        recommendation.getCurrentValues().put("maximumMatchesPerDay", analysis.getMaximumMatchesPerDay());
        recommendation.getCurrentValues().put("dailyMatchDifference", analysis.getDailyMatchDifference());
        recommendation.getCurrentValues().put("unusedPlayingDays", analysis.getUnusedPlayingDays());
        recommendation.getRecommendedValues().put("targetMinimumMatchesPerDay", idealMinimum);
        recommendation.getRecommendedValues().put("targetMaximumMatchesPerDay", idealMaximum);
        recommendation.getRecommendedValues().put("targetDailyMatchDifference", idealMaximum - idealMinimum);
        recommendation.getBenefits().add("May reduce concentrated daily workloads.");
        if (analysis.getUnusedPlayingDays() > 0) {
            recommendation.getRecommendedValues().put("targetUtilizedPlayingDays",
                    Math.min(capacity.getAvailablePlayingDays(), analysis.getTotalAllocatedMatches()));
            recommendation.getWarnings().add("Unused dates may be intentional buffers; retain them when preferred by the organizer.");
        }
        recommendation.getBenefits().add("Preserves the required number of league and playoff matches.");
        recommendation.getWarnings().add("The mathematical target may be infeasible because of rest, ground and playoff constraints.");
        recommendations.add(recommendation);
    }

    // ==========================================
    // 14. GENERATE TEAM BALANCE RECOMMENDATIONS
    // ==========================================
    private void generateTeamBalanceRecommendations(
            List<ScheduleRecommendationResponse> recommendations,
            ScheduleCapacityResponse capacity,
            ScheduleAnalysisResponse analysis) {

        if (analysis == null || !analysis.isAllocationSuccessful()) {
            return;
        }

        Double score = analysis.getTeamBalanceScore();
        if (score == null || !Double.isFinite(score)) {
            return;
        }

        // Match the league scoring dates used by ScheduleAnalysisEngine.
        List<LocalDate> leagueDates = analysis.getDayAnalysis().stream()
                .filter(day -> day.getLeagueMatches() > 0 || day.getPlayoffMatches() == 0)
                .map(day -> day.getMatchDate())
                .distinct().sorted().toList();

        if (leagueDates.size() < 2) {
            return;
        }

        List<Map<String, Object>> affectedTeams = new ArrayList<>();
        for (ScheduleTeamAnalysisResponse team : analysis.getTeamAnalysis()) {
            int total = team.getAllocatedLeagueMatches();
            if (total <= 0) {
                continue;
            }
            List<Integer> counts = leagueDates.stream()
                    .map(date -> team.getDailyMatchCount().getOrDefault(date, 0))
                    .toList();
            int minimum = counts.stream().mapToInt(Integer::intValue).min().orElse(0);
            int maximum = counts.stream().mapToInt(Integer::intValue).max().orElse(0);
            int idealMinimum = total / leagueDates.size();
            int idealMaximum = Math.ceilDiv(total, leagueDates.size());

            if (minimum >= idealMinimum && maximum <= idealMaximum) {
                continue;
            }

            Map<String, Object> detail = new LinkedHashMap<>();
            detail.put("tournamentTeamId", team.getTournamentTeamId());
            detail.put("teamName", team.getTeamName());
            detail.put("allocatedLeagueMatches", total);
            detail.put("minimumMatchesPerDay", minimum);
            detail.put("maximumMatchesPerDay", maximum);
            detail.put("dailyMatchDifference", maximum - minimum);
            detail.put("targetMinimumMatchesPerDay", idealMinimum);
            detail.put("targetMaximumMatchesPerDay", idealMaximum);
            detail.put("targetDailyMatchDifference", idealMaximum - idealMinimum);
            affectedTeams.add(detail);
        }

        if (!affectedTeams.isEmpty()) {
            generateTeamDistributionRecommendation(recommendations, capacity,
                    analysis, leagueDates.size(), affectedTeams);
        }
    }

    // ==========================================
    // 15. GENERATE TEAM DISTRIBUTION RECOMMENDATION
    // ==========================================
    private void generateTeamDistributionRecommendation(
            List<ScheduleRecommendationResponse> recommendations,
            ScheduleCapacityResponse capacity,
            ScheduleAnalysisResponse analysis,
            int leaguePlayingDays,
            List<Map<String, Object>> affectedTeams) {

        boolean lowScore = analysis.getTeamBalanceScore() < GOOD_BALANCE_SCORE;
        ScheduleRecommendationResponse recommendation = buildRecommendation(
                "IMPROVE_TEAM_MATCH_DISTRIBUTION", CATEGORY_TEAM_BALANCE,
                lowScore ? SEVERITY_HIGH : SEVERITY_MEDIUM,
                lowScore ? PRIORITY_HIGH : PRIORITY_MEDIUM,
                "Improve team match distribution",
                "Explore a more even distribution of each team's league matches across eligible dates.",
                "One or more teams have daily workloads outside the theoretical balanced range.",
                "Reduce concentrated team workloads without changing required league match counts.",
                capacity, analysis);

        recommendation.getCurrentValues().put("teamBalanceScore", analysis.getTeamBalanceScore());
        recommendation.getCurrentValues().put("eligibleLeaguePlayingDays", leaguePlayingDays);
        recommendation.getCurrentValues().put("affectedTeamCount", affectedTeams.size());
        recommendation.getCurrentValues().put("affectedTeams", affectedTeams);
        recommendation.getRecommendedValues().put("targetAffectedTeamCount", 0);
        recommendation.getRecommendedValues().put("targetTeamBalanceScore", 100.0);
        recommendation.getBenefits().add("May improve daily team workload distribution.");
        recommendation.getBenefits().add("Preserves required league match counts and mandatory fairness constraints.");
        recommendation.getWarnings().add("Playoff-only dates are excluded; completely unused dates remain eligible for analysis.");
        recommendation.getWarnings().add("The theoretical target may be infeasible under pairing, rest, appearance gap and daily match constraints.");
        recommendations.add(recommendation);
    }

    // ==========================================
    // 16. GENERATE ALTERNATIVE CONFIGURATIONS
    // ==========================================
    private void generateAlternativeConfigurations(MatchScheduleCreateRequest request,
            ScheduleCapacityResponse capacity, List<ScheduleRecommendationResponse> recommendations) {
        for (ScheduleRecommendationResponse recommendation : recommendations) {
            MatchScheduleCreateRequest candidate = copyConfiguration(request);
            Map<String, Object> values = recommendation.getRecommendedValues();
            boolean changed = switch (recommendation.getRecommendationCode()) {
                case "INCREASE_PLAYING_DAYS" -> extendPlayingDates(candidate,
                        capacity.getAvailablePlayingDays(), number(values, "availablePlayingDays"));
                case "EXTEND_DAILY_PLAYING_HOURS" -> resizeDailyWindow(candidate,
                        number(values, "dailyPlayingMinutes"));
                case "INCREASE_NUMBER_OF_GROUNDS" -> {
                    candidate.setNumberOfGrounds(Math.toIntExact(number(values, "numberOfGrounds")));
                    yield true;
                }
                case "ADD_BUFFER_CAPACITY" -> extendPlayingDates(candidate,
                        capacity.getAvailablePlayingDays(), Math.ceilDiv(
                                number(values, "targetAvailableSlots"), (long) capacity.getSlotsPerDay()));
                case "IMPROVE_DAILY_MATCH_DISTRIBUTION" -> {
                    long slots = Math.ceilDiv(number(values, "targetMaximumMatchesPerDay"),
                            (long) capacity.getNumberOfGrounds());
                    long minutes = slots * capacity.getMatchDurationMinutes()
                            + Math.max(0, slots - 1) * capacity.getBreakBetweenMatchesMinutes();
                    yield minutes < capacity.getDailyPlayingMinutes() && resizeDailyWindow(candidate, minutes);
                }
                case "IMPROVE_TEAM_MATCH_DISTRIBUTION" -> {
                    int days = ((Number) recommendation.getCurrentValues().get("eligibleLeaguePlayingDays")).intValue();
                    int target = Math.ceilDiv(capacity.getLeagueMatchesPerTeam(), days);
                    if (target > 0 && target < candidate.getMaxMatchesPerTeamPerDay()) {
                        candidate.setMaxMatchesPerTeamPerDay(target);
                        yield true;
                    }
                    yield false;
                }
                default -> false;
            };
            if (!changed) {
                recommendation.getWarnings().add("No automatic configuration candidate is available under the current rules.");
                continue;
            }
            try {
                ScheduleCapacityResponse estimated = capacityCalculator.calculate(candidate, capacity.getTotalTeams());
                long target = "ADD_BUFFER_CAPACITY".equals(recommendation.getRecommendationCode())
                        ? number(values, "targetAvailableSlots") : capacity.getTotalRequiredMatches();
                if (estimated.getTotalAvailableSlots() < target) {
                    recommendation.getWarnings().add("Alternative configuration does not meet the required slot target.");
                    continue;
                }
                recommendation.setRecommendedConfiguration(candidate);
                recommendation.setRecommendedCapacity(estimated);
                values.put("calculatedAvailableSlots", estimated.getTotalAvailableSlots());
                recommendation.setSimulationMessage("Alternative configuration prepared; fixture simulation pending.");
            } catch (IllegalArgumentException | IllegalStateException ex) {
                recommendation.getWarnings().add("Alternative configuration rejected by capacity calculator: " + ex.getMessage());
            }
        }
    }

    // ==========================================
    // 17. COPY ORIGINAL CONFIGURATION
    // ==========================================
    private MatchScheduleCreateRequest copyConfiguration(MatchScheduleCreateRequest source) {
        MatchScheduleCreateRequest copy = new MatchScheduleCreateRequest();
        copy.setTournamentId(source.getTournamentId());
        copy.setName(source.getName());
        copy.setSchedulingType(source.getSchedulingType());
        copy.setLeagueFormat(source.getLeagueFormat());
        copy.setOpponentsToSkip(source.getOpponentsToSkip());
        copy.setPlayoffFormat(source.getPlayoffFormat());
        copy.setQualifyingTeamCount(source.getQualifyingTeamCount());
        copy.setStartDate(source.getStartDate());
        copy.setEndDate(source.getEndDate());
        copy.setAllowedDaysOfWeek(copySet(source.getAllowedDaysOfWeek()));
        copy.setSelectedDates(copySet(source.getSelectedDates()));
        copy.setExcludedDates(copySet(source.getExcludedDates()));
        copy.setDailyStartTime(source.getDailyStartTime());
        copy.setDailyEndTime(source.getDailyEndTime());
        copy.setMatchDurationMinutes(source.getMatchDurationMinutes());
        copy.setBreakBetweenMatchesMinutes(source.getBreakBetweenMatchesMinutes());
        copy.setMinimumRestMinutes(source.getMinimumRestMinutes());
        copy.setMinimumMatchesBetweenAppearances(source.getMinimumMatchesBetweenAppearances());
        copy.setMaxMatchesPerTeamPerDay(source.getMaxMatchesPerTeamPerDay());
        copy.setNumberOfGrounds(source.getNumberOfGrounds());
        copy.setRandomSeed(source.getRandomSeed());
        return copy;
    }

    // ==========================================
    // 18. COPY DATE COLLECTIONS
    // ==========================================
    private <T> Set<T> copySet(Set<T> source) {
        return source == null ? null : new HashSet<>(source);
    }

    // ==========================================
    // 19. EXTEND PLAYING DATES
    // ==========================================
    private boolean extendPlayingDates(MatchScheduleCreateRequest candidate, int currentDays, long targetDays) {
        if (targetDays <= currentDays || targetDays > MAXIMUM_CALENDAR_DAYS) return false;
        String type = candidate.getSchedulingType().name();
        if ("TWO_DAY".equals(type) || "THREE_DAY".equals(type)) return false;
        LocalDate end = candidate.getEndDate();
        LocalDate limit = candidate.getStartDate().plusDays(MAXIMUM_CALENDAR_DAYS - 1L);
        long remaining = targetDays - currentDays;
        Set<LocalDate> excluded = candidate.getExcludedDates() == null ? Set.of() : candidate.getExcludedDates();
        while (remaining > 0 && end.isBefore(limit)) {
            end = end.plusDays(1);
            if (excluded.contains(end)) continue;
            boolean allowed = switch (type) {
                case "DAILY", "CUSTOM" -> true;
                case "WEEKLY", "WEEKEND" -> candidate.getAllowedDaysOfWeek() != null
                        && candidate.getAllowedDaysOfWeek().contains(end.getDayOfWeek());
                default -> false;
            };
            if (allowed) {
                if ("CUSTOM".equals(type)) {
                    if (candidate.getSelectedDates() == null) candidate.setSelectedDates(new HashSet<>());
                    candidate.getSelectedDates().add(end);
                }
                remaining--;
            }
        }
        if (remaining != 0) return false;
        candidate.setEndDate(end);
        return true;
    }

    // ==========================================
    // 20. RESIZE DAILY PLAYING WINDOW
    // ==========================================
    private boolean resizeDailyWindow(MatchScheduleCreateRequest candidate, long minutes) {
        if (minutes <= 0 || minutes > 1439) return false;
        LocalTime start = candidate.getDailyStartTime();
        if (minutes > ChronoUnit.MINUTES.between(start, LocalTime.of(23, 59))) return false;
        LocalTime end = start.plusMinutes(minutes);
        if (end.equals(candidate.getDailyEndTime())) return false;
        candidate.setDailyEndTime(end);
        return true;
    }

    // ==========================================
    // 21. READ NUMERIC RECOMMENDATION TARGET
    // ==========================================
    private long number(Map<String, Object> values, String key) {
        return ((Number) values.get(key)).longValue();
    }

    // ==========================================
    // 22. VALIDATE SIMULATION CONTEXT
    // ==========================================
    private void validateSimulationContext(ScheduleCapacityResponse capacity,
            List<TournamentTeam> randomizedTeams, Long resolvedSeed) {
        if (resolvedSeed == null || randomizedTeams == null
                || randomizedTeams.size() != capacity.getTotalTeams()) {
            throw new IllegalArgumentException("Original team draw and resolved seed are required for recommendation simulation.");
        }
        Set<java.util.UUID> ids = new HashSet<>();
        for (TournamentTeam team : randomizedTeams) {
            if (team == null || team.getId() == null || !ids.add(team.getId())) {
                throw new IllegalArgumentException("Invalid original randomized team draw.");
            }
        }
    }

    // ==========================================
    // 23. SIMULATE ALTERNATIVE CONFIGURATIONS
    // ==========================================
    private void simulateRecommendations(List<ScheduleRecommendationResponse> recommendations,
            List<TournamentTeam> randomizedTeams, long resolvedSeed) {
        int attempts = 0;
        for (ScheduleRecommendationResponse recommendation : recommendations) {
            if (recommendation.getRecommendedConfiguration() == null
                    || recommendation.getRecommendedCapacity() == null) {
                continue;
            }
            if (attempts >= MAXIMUM_ALTERNATIVE_SIMULATIONS) {
                recommendation.getWarnings().add("Alternative simulation limit reached.");
                continue;
            }
            attempts++;
            simulateRecommendation(recommendation, randomizedTeams, resolvedSeed);
        }
    }

    // ==========================================
    // 24. SIMULATE AND VALIDATE ONE RECOMMENDATION
    // ==========================================
    private void simulateRecommendation(ScheduleRecommendationResponse recommendation,
            List<TournamentTeam> randomizedTeams, long resolvedSeed) {
        MatchScheduleCreateRequest candidate = recommendation.getRecommendedConfiguration();
        recommendation.setImprovementVerified(false);
        recommendation.setApplicable(false);
        try {
            candidate.setRandomSeed(resolvedSeed);
            SchedulingCalendarConfig config = calendarConfigFactory.fromRequest(candidate);
            ScheduleSimulationRequest simulationRequest = new ScheduleSimulationRequest();
            simulationRequest.setTournamentId(candidate.getTournamentId());
            simulationRequest.setRandomSeed(resolvedSeed);
            simulationRequest.setRandomizedTeams(randomizedTeams);
            simulationRequest.setLeagueFormat(candidate.getLeagueFormat());
            simulationRequest.setOpponentsToSkip(candidate.getOpponentsToSkip());
            simulationRequest.setPlayoffFormat(PlayoffFormat.fromValue(candidate.getPlayoffFormat()));
            simulationRequest.setCalendarConfig(config);

            recommendation.setSimulationPerformed(true);
            ScheduleSimulationResult result = simulationEngine.simulate(simulationRequest);
            ScheduleAnalysisResponse analysis = analysisEngine.analyze(result, config,
                    recommendation.getRecommendedCapacity());

            recommendation.setRecommendedDayAnalysis(new ArrayList<>(analysis.getDayAnalysis()));
            recommendation.setRecommendedTeamAnalysis(new ArrayList<>(analysis.getTeamAnalysis()));
            recommendation.setRecommendedBalanceScore(analysis.getOverallBalanceScore());
            recommendation.getRecommendedValues().put("actualDayBalanceScore", analysis.getDayBalanceScore());
            recommendation.getRecommendedValues().put("actualTeamBalanceScore", analysis.getTeamBalanceScore());
            boolean successful = analysis.isValidationPerformed()
                    && analysis.isAllocationSuccessful()
                    && analysis.isAllMandatoryConstraintsSatisfied()
                    && analysis.getErrors().isEmpty();
            recommendation.setSimulationSuccessful(successful);
            recommendation.setSimulationMessage(successful
                    ? "Alternative schedule is feasible; improvement verification pending."
                    : "Alternative schedule failed mandatory validation.");
            recommendation.getWarnings().addAll(analysis.getWarnings());
            if (!successful) recommendation.getWarnings().addAll(analysis.getErrors());
        } catch (IllegalArgumentException | IllegalStateException ex) {
            log.warn("Alternative schedule rejected: {}", recommendation.getRecommendationCode(), ex);
            recommendation.setSimulationSuccessful(recommendation.isSimulationPerformed() ? Boolean.FALSE : null);
            recommendation.setSimulationMessage("Alternative schedule could not be verified.");
            recommendation.getWarnings().add("Alternative configuration or simulation failed validation.");
        }
    }

    // ==========================================
    // 25. VERIFY IMPROVEMENTS AND RANK RECOMMENDATIONS
    // ==========================================
    private void verifyAndRankRecommendations(List<ScheduleRecommendationResponse> recommendations) {
        for (ScheduleRecommendationResponse recommendation : recommendations) {
            verifyImprovement(recommendation);
        }
        recommendations.sort(Comparator
                .comparing((ScheduleRecommendationResponse r) -> !r.isApplicable())
                .thenComparingInt(ScheduleRecommendationResponse::getPriority)
                .thenComparing(r -> r.getImprovementPercentage(),
                        Comparator.nullsLast(Comparator.reverseOrder()))
                .thenComparing(ScheduleRecommendationResponse::getRecommendationCode));
    }

    // ==========================================
    // 26. VERIFY CATEGORY-SPECIFIC IMPROVEMENT
    // ==========================================
    private void verifyImprovement(ScheduleRecommendationResponse recommendation) {
        recommendation.setImprovementVerified(false);
        recommendation.setApplicable(false);
        recommendation.setImprovementPercentage(null);
        if (!recommendation.isSimulationPerformed()
                || !Boolean.TRUE.equals(recommendation.getSimulationSuccessful())) {
            return;
        }
        ScheduleCapacityResponse current = recommendation.getCurrentCapacity();
        ScheduleCapacityResponse alternative = recommendation.getRecommendedCapacity();
        if (current == null || alternative == null
                || current.getTotalRequiredMatches() != alternative.getTotalRequiredMatches()
                || current.getTotalTeams() != alternative.getTotalTeams()
                || !alternative.isSufficientCapacity()) {
            recommendation.getWarnings().add("Alternative capacity is not comparable with the original schedule.");
            return;
        }
        double before;
        double after;
        boolean improved;
        switch (recommendation.getCategory()) {
            case CATEGORY_CAPACITY -> {
                before = current.getTotalAvailableSlots();
                after = alternative.getTotalAvailableSlots();
                improved = before < current.getTotalRequiredMatches()
                        && after >= current.getTotalRequiredMatches();
            }
            case CATEGORY_BUFFER_CAPACITY -> {
                before = current.getSpareSlots();
                after = alternative.getSpareSlots();
                improved = after > before && after >= number(recommendation.getRecommendedValues(), "spareSlots");
            }
            case CATEGORY_DAY_BALANCE, CATEGORY_TEAM_BALANCE -> {
                boolean day = CATEGORY_DAY_BALANCE.equals(recommendation.getCategory());
                Object oldScore = recommendation.getCurrentValues().get(day ? "dayBalanceScore" : "teamBalanceScore");
                Object newScore = recommendation.getRecommendedValues().get(day ? "actualDayBalanceScore" : "actualTeamBalanceScore");
                if (!(oldScore instanceof Number oldValue) || !(newScore instanceof Number newValue)) {
                    recommendation.getWarnings().add("Comparable balance scores are unavailable.");
                    return;
                }
                before = oldValue.doubleValue();
                after = newValue.doubleValue();
                Double oldOverall = recommendation.getCurrentBalanceScore();
                Double newOverall = recommendation.getRecommendedBalanceScore();
                improved = after > before && oldOverall != null && newOverall != null
                        && Double.isFinite(oldOverall) && Double.isFinite(newOverall)
                        && newOverall >= oldOverall;
            }
            default -> { return; }
        }
        if (!Double.isFinite(before) || !Double.isFinite(after)) return;
        recommendation.setImprovementPercentage(calculateImprovementPercentage(before, after));
        recommendation.setImprovementVerified(improved);
        recommendation.setApplicable(improved);
        recommendation.setSimulationMessage(improved
                ? "Alternative schedule is feasible and the expected improvement is verified."
                : "Alternative schedule is feasible, but the expected improvement was not verified.");
        if (!improved) recommendation.getWarnings().add("The alternative did not meet the improvement criteria.");
    }

    // ==========================================
    // 27. CALCULATE RELATIVE IMPROVEMENT PERCENTAGE
    // ==========================================
    private Double calculateImprovementPercentage(double before, double after) {
        // Relative percentage is undefined for a zero baseline.
        if (before <= 0) return null;
        return Math.round((after - before) / before * 10000.0) / 100.0;
    }
}
