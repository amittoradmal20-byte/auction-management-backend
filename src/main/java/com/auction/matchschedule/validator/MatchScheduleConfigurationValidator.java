package com.auction.matchschedule.validator;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.Locale;
import java.util.Objects;

import org.springframework.stereotype.Component;

import com.auction.matchschedule.dto.request.MatchScheduleCreateRequest;
import com.auction.matchschedule.dto.request.MatchScheduleKnockoutConfigRequest;
import com.auction.matchschedule.dto.request.MatchScheduleStageRestConfigRequest;
import com.auction.matchschedule.enums.KnockoutRestStage;
import com.auction.matchschedule.enums.CompetitionFormat;
import com.auction.matchschedule.enums.PlayoffFormat;
import com.auction.matchschedule.enums.QualificationMethod;

@Component
public class MatchScheduleConfigurationValidator {

    // ==========================================
    // 1. VALIDATE SCHEDULE CONFIGURATION
    // ==========================================

    public void validateScheduleConfiguration(
            MatchScheduleCreateRequest request) {

        if (request == null) {
            throw new IllegalArgumentException(
                    "Match schedule request is required.");
        }

        if (request.getTournamentId() == null) {
            throw new IllegalArgumentException(
                    "Tournament ID is required.");
        }

        if (request.getSchedulingType() == null) {
            throw new IllegalArgumentException(
                    "Scheduling type is required.");
        }

        String leagueFormat = validateLeagueConfiguration(
                request.getLeagueFormat(),
                request.getOpponentsToSkip());

        PlayoffFormat playoffFormat = validatePlayoffConfiguration(
                request.getPlayoffFormat());

        validateCompetitionConfiguration(request, leagueFormat, playoffFormat);
        validateQualificationConfiguration(request, playoffFormat);
        validateKnockoutMappingConfiguration(request, playoffFormat);
        validateStageSpecificRestConfiguration(request, playoffFormat);

        // Validate schedule date range.
        if (request.getStartDate() == null
                || request.getEndDate() == null
                || request.getStartDate().isAfter(request.getEndDate())) {
            throw new IllegalArgumentException(
                    "Invalid schedule start date or end date.");
        }

        // Validate daily playing time.
        if (request.getDailyStartTime() == null
                || request.getDailyEndTime() == null
                || !request.getDailyStartTime().isBefore(request.getDailyEndTime())) {
            throw new IllegalArgumentException(
                    "Daily start time must be before end time.");
        }

        // Validate excluded dates.
        if (request.getExcludedDates() != null
                && request.getExcludedDates().stream().anyMatch(Objects::isNull)) {
            throw new IllegalArgumentException(
                    "Excluded dates cannot contain null.");
        }
    }

    // ==========================================
    // 2. VALIDATE LEAGUE CONFIGURATION
    // ==========================================

    public String validateLeagueConfiguration(
            String leagueFormat, Integer opponentsToSkip) {
        if (leagueFormat == null || leagueFormat.isBlank()) {
            throw new IllegalArgumentException("League format is required.");
        }
        String normalizedLeagueFormat = leagueFormat.trim().toUpperCase(Locale.ROOT);
        if (opponentsToSkip == null || opponentsToSkip < 0) {
            throw new IllegalArgumentException("Opponents to skip must be zero or positive.");
        }
        switch (normalizedLeagueFormat) {
            case "SINGLE_ROUND_ROBIN":
            case "DOUBLE_ROUND_ROBIN":
                if (opponentsToSkip != 0) {
                    throw new IllegalArgumentException("Opponents to skip must be zero for "
                            + normalizedLeagueFormat + ".");
                }
                break;
            case "PARTIAL_ROUND_ROBIN":
                if (opponentsToSkip < 1) {
                    throw new IllegalArgumentException("Opponents to skip must be at least 1 "
                            + "for Partial Round Robin.");
                }
                break;
            default:
                throw new IllegalArgumentException("Unsupported league format: " + normalizedLeagueFormat);
        }
        return normalizedLeagueFormat;
    }

    // ==========================================
    // 3. VALIDATE PLAYOFF CONFIGURATION
    // ==========================================

    public PlayoffFormat validatePlayoffConfiguration(String playoffFormat) {
        return PlayoffFormat.fromValue(playoffFormat);
    }

    // ==========================================
    // 4. VALIDATE PLAYOFF TEAM COUNT
    // ==========================================

    public void validatePlayoffTeamCount(PlayoffFormat playoffFormat, int totalTeams) {
        playoffFormat.validateTeamCount(totalTeams);
    }

    public void validatePlayoffTeamCount(PlayoffFormat playoffFormat,
            int totalTeams, int qualifyingTeamCount) {
        playoffFormat.validateTeamCount(totalTeams, qualifyingTeamCount);
    }

    // ==========================================
    // 5. VALIDATE PARTIAL ROUND ROBIN TEAM COUNT
    // ==========================================

    public void validatePartialRoundRobinTeamCount(int totalTeams, Integer opponentsToSkip) {
        if (totalTeams < 3) {
            throw new IllegalArgumentException("At least three active teams are required "
                    + "for Partial Round Robin.");
        }
        if (opponentsToSkip == null || opponentsToSkip < 1) {
            throw new IllegalArgumentException("Opponents to skip must be at least 1.");
        }
        int maximumOpponentsToSkip = totalTeams - 2;
        if (opponentsToSkip > maximumOpponentsToSkip) {
            throw new IllegalArgumentException("Opponents to skip cannot exceed "
                    + maximumOpponentsToSkip + " for " + totalTeams + " active teams.");
        }
        int matchesPerTeam = totalTeams - 1 - opponentsToSkip;
        long totalAppearances = (long) totalTeams * matchesPerTeam;
        if (totalAppearances % 2 != 0) {
            throw new IllegalArgumentException("Invalid Partial Round Robin configuration. "
                    + totalTeams + " teams cannot each play " + matchesPerTeam
                    + " matches equally. Please change the opponents to skip.");
        }
    }

    // ==========================================
    // 6. VALIDATE MINIMUM MATCH GAP
    // ==========================================

    public void validateMinimumMatchGap(Integer minimumGap) {
        if (minimumGap == null || minimumGap < 1) {
            throw new IllegalArgumentException("Minimum matches between appearances "
                    + "must be at least 1 for the current fairness ordering engine.");
        }
    }

    // ==========================================
    // 7. VALIDATE COMPETITION CONFIGURATION
    // ==========================================

    private void validateCompetitionConfiguration(MatchScheduleCreateRequest request,
            String leagueFormat, PlayoffFormat playoffFormat) {
        CompetitionFormat competitionFormat = request.getCompetitionFormat();
        if (competitionFormat == null) {
            throw new IllegalArgumentException("Competition format is required.");
        }
        if (competitionFormat == CompetitionFormat.STANDARD_LEAGUE) {
            if (request.getGroupConfigurationId() != null
                    || request.getGroupConfigurationVersion() != null) {
                throw new IllegalArgumentException("Group configuration is not allowed for Standard League.");
            }
            if (playoffFormat.isDynamic()) {
                throw new IllegalArgumentException("Single Elimination requires Group-Based League.");
            }
            return;
        }
        if (competitionFormat != CompetitionFormat.GROUP_BASED_LEAGUE) {
            throw new IllegalArgumentException("Unsupported competition format: " + competitionFormat);
        }
        if (request.getGroupConfigurationId() == null) {
            throw new IllegalArgumentException("Group configuration ID is required.");
        }
        if (request.getGroupConfigurationVersion() == null
                || request.getGroupConfigurationVersion() < 0) {
            throw new IllegalArgumentException("A non-negative group configuration version is required.");
        }
        if (!"SINGLE_ROUND_ROBIN".equals(leagueFormat)) {
            throw new IllegalArgumentException("Group-Based League requires Single Round Robin.");
        }
        if (playoffFormat != PlayoffFormat.NONE && playoffFormat != PlayoffFormat.SINGLE_ELIMINATION) {
            throw new IllegalArgumentException("Group-Based League supports only NONE or SINGLE_ELIMINATION playoffs.");
        }
    }

    // ==========================================
    // 8. VALIDATE QUALIFICATION CONFIGURATION
    // ==========================================

    private void validateQualificationConfiguration(MatchScheduleCreateRequest request,
            PlayoffFormat playoffFormat) {
        boolean groupBased = request.getCompetitionFormat() == CompetitionFormat.GROUP_BASED_LEAGUE;
        if (!groupBased || playoffFormat == PlayoffFormat.NONE) {
            if (request.getQualificationMethod() != null || request.getQualifiersPerGroup() != null) {
                throw new IllegalArgumentException("Group qualification is allowed only for Group-Based League with playoffs.");
            }
            // Preserve existing fixed-format count handling for Standard League.
            if (groupBased && !Integer.valueOf(0).equals(request.getQualifyingTeamCount())) {
                throw new IllegalArgumentException("Qualifying team count must be zero without playoffs.");
            }
            return;
        }
        if (request.getQualificationMethod() != QualificationMethod.FIXED_PER_GROUP) {
            throw new IllegalArgumentException("FIXED_PER_GROUP qualification is required.");
        }
        Integer qualifiers = request.getQualifiersPerGroup();
        Integer count = request.getQualifyingTeamCount();
        if (qualifiers == null || qualifiers < 1) {
            throw new IllegalArgumentException("Qualifiers per group must be positive.");
        }
        if (count == null) {
            throw new IllegalArgumentException("Qualifying team count is required.");
        }
        playoffFormat.getQualifyingTeamCount(count);
        if (qualifiers > count / 2 || count % qualifiers != 0) {
            throw new IllegalArgumentException("Qualifying team count must be divisible by qualifiers per group "
                    + "and represent at least two groups.");
        }
        // Actual group count, membership and capacity are validated in the database-dependent step.
    }
    // ==========================================
    // 9. VALIDATE KNOCKOUT MAPPING CONFIGURATION
    // ==========================================

    private void validateKnockoutMappingConfiguration(
            MatchScheduleCreateRequest request,
            PlayoffFormat playoffFormat) {

        MatchScheduleKnockoutConfigRequest knockoutConfig =
                request.getKnockoutConfig();

        boolean mappingRequired =
                request.getCompetitionFormat() == CompetitionFormat.GROUP_BASED_LEAGUE
                        && playoffFormat == PlayoffFormat.SINGLE_ELIMINATION;

        if (!mappingRequired) {
            if (knockoutConfig != null) {
                throw new IllegalArgumentException(
                        "Knockout mapping is allowed only for Group-Based League with Single Elimination.");
            }
            return;
        }

        if (knockoutConfig == null) {
            throw new IllegalArgumentException(
                    "Knockout mapping configuration is required for Single Elimination.");
        }

        if (knockoutConfig.getMappingMethod() == null) {
            throw new IllegalArgumentException("Knockout mapping method is required.");
        }

        if (knockoutConfig.getMappingTiming() == null) {
            throw new IllegalArgumentException("Knockout mapping timing is required.");
        }

        if (knockoutConfig.getAvoidSameGroupInFirstRound() == null) {
            throw new IllegalArgumentException("Same-group avoidance preference is required.");
        }
    }

    // ==========================================
    // 10. VALIDATE STAGE-SPECIFIC REST CONFIGURATION
    // ==========================================

    private void validateStageSpecificRestConfiguration(
            MatchScheduleCreateRequest request,
            PlayoffFormat playoffFormat) {

        Boolean enabled = request.getStageSpecificRestEnabled();
        Integer transitionGap = request.getLeagueToKnockoutGapMinutes();
        List<MatchScheduleStageRestConfigRequest> rules = request.getStageRestConfigs();

        if (enabled == null || rules == null) {
            throw new IllegalArgumentException(
                    "Stage-specific rest flag and configuration list are required.");
        }
        if (!enabled) {
            if (transitionGap != null || !rules.isEmpty()) {
                throw new IllegalArgumentException(
                        "Rest rules and transition gap require stage-specific rest to be enabled.");
            }
            return;
        }
        if (!playoffFormat.hasPlayoffs()) {
            throw new IllegalArgumentException(
                    "Stage-specific rest requires playoffs.");
        }
        if (transitionGap != null && transitionGap < 0) {
            throw new IllegalArgumentException(
                    "League-to-knockout gap must be zero or positive.");
        }
        Set<KnockoutRestStage> allowedStages = getApplicableRestStages(
                playoffFormat, request.getQualifyingTeamCount());
        Set<KnockoutRestStage> seen = EnumSet.noneOf(KnockoutRestStage.class);
        for (MatchScheduleStageRestConfigRequest rule : rules) {
            if (rule == null || rule.getMatchStage() == null
                    || rule.getMinimumRestMinutes() == null
                    || rule.getMinimumRestMinutes() < 0) {
                throw new IllegalArgumentException(
                        "Each stage rest rule requires a stage and non-negative rest minutes.");
            }
            if (!allowedStages.contains(rule.getMatchStage())) {
                throw new IllegalArgumentException(
                        "Rest stage is not applicable to the playoff format: " + rule.getMatchStage());
            }
            if (!seen.add(rule.getMatchStage())) {
                throw new IllegalArgumentException(
                        "Duplicate stage rest configuration: " + rule.getMatchStage());
            }
        }
    }

    private Set<KnockoutRestStage> getApplicableRestStages(
            PlayoffFormat playoffFormat, Integer qualifyingTeamCount) {
        return switch (playoffFormat) {
            case NONE -> EnumSet.noneOf(KnockoutRestStage.class);
            case TOP_2_FINAL -> EnumSet.of(KnockoutRestStage.FINAL);
            case TOP_3_PLAYOFF, TOP_4_SEMIFINAL -> EnumSet.of(
                    KnockoutRestStage.SEMIFINAL, KnockoutRestStage.FINAL);
            case TOP_4_PLAYOFF -> EnumSet.of(KnockoutRestStage.QUALIFIER_1,
                    KnockoutRestStage.ELIMINATOR, KnockoutRestStage.QUALIFIER_2,
                    KnockoutRestStage.FINAL);
            case SINGLE_ELIMINATION -> {
                if (qualifyingTeamCount == null) {
                    throw new IllegalArgumentException("Qualifying team count is required.");
                }
                int count = playoffFormat.getQualifyingTeamCount(qualifyingTeamCount);
                EnumSet<KnockoutRestStage> stages = EnumSet.of(KnockoutRestStage.FINAL);
                if (count >= 4) stages.add(KnockoutRestStage.SEMIFINAL);
                if (count >= 8) stages.add(KnockoutRestStage.QUARTERFINAL);
                if (count >= 16) stages.add(KnockoutRestStage.ROUND_OF_16);
                if (count >= 32) stages.add(KnockoutRestStage.ROUND_OF_32);
                yield stages;
            }
        };
    }
}
