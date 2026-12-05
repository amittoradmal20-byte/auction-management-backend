package com.auction.matchschedule.engine.group;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.SplittableRandom;
import java.util.Collections;
import java.util.UUID;
import java.util.Objects;

import org.springframework.stereotype.Component;

import com.auction.tournamentteam.entity.TournamentTeam;

import com.auction.matchschedule.engine.RoundRobinGenerator;
import com.auction.matchschedule.engine.RoundRobinGenerator.RoundRobinMatch;
import com.auction.matchschedule.engine.LeaguePairingValidator;
import com.auction.matchschedule.engine.LeagueMatchCountCalculator;
import com.auction.matchschedule.engine.LeagueMatchCountCalculator.LeagueMatchCountResult;
import com.auction.matchschedule.engine.group.model.GroupPairingInput;
import com.auction.matchschedule.engine.group.model.GroupLeaguePairing;
import com.auction.matchschedule.engine.group.model.GroupLeaguePairingSummary;

/** Generates single round-robin pairings without calendar or database access. */
@Component
public class GroupLeaguePairingEngine {

    private static final String SINGLE_ROUND_ROBIN = "SINGLE_ROUND_ROBIN";

    private final RoundRobinGenerator roundRobinGenerator;
    private final LeaguePairingValidator leaguePairingValidator;
    private final LeagueMatchCountCalculator leagueMatchCountCalculator;
    private final GroupLeaguePairingValidator groupLeaguePairingValidator;

    // ==========================================
    // 1. CONSTRUCTOR
    // ==========================================

    public GroupLeaguePairingEngine(
            RoundRobinGenerator roundRobinGenerator,
            LeaguePairingValidator leaguePairingValidator,
            LeagueMatchCountCalculator leagueMatchCountCalculator,
            GroupLeaguePairingValidator groupLeaguePairingValidator) {
        this.roundRobinGenerator = Objects.requireNonNull(roundRobinGenerator);
        this.leaguePairingValidator = Objects.requireNonNull(leaguePairingValidator);
        this.leagueMatchCountCalculator = Objects.requireNonNull(leagueMatchCountCalculator);
        this.groupLeaguePairingValidator = Objects.requireNonNull(groupLeaguePairingValidator);
    }

    // ==========================================
    // 2. GENERATE GROUP LEAGUE PAIRINGS
    // ==========================================

    public GroupLeaguePairingResult generate(GroupLeaguePairingRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("Group pairing request is required.");
        }

        // Validate aggregate counts before allocating pairing collections.
        request.totalTeams();
        List<GroupPairingInput> orderedGroups = randomizeGroups(request);
        List<GroupLeaguePairingSummary> summaries = new ArrayList<>();
        int expectedTotal = 0;
        for (GroupPairingInput group : orderedGroups) {
            GroupLeaguePairingSummary summary = buildSummary(group);
            expectedTotal = Math.addExact(expectedTotal, summary.totalLeagueMatches());
            summaries.add(summary);
        }

        List<GroupLeaguePairing> pairings = new ArrayList<>();
        for (GroupPairingInput group : orderedGroups) {
            pairings.addAll(generateGroupPairings(group));
        }
        if (pairings.size() != expectedTotal) {
            throw new IllegalStateException("Combined league pairing count is inconsistent.");
        }

        GroupLeaguePairingResult result = new GroupLeaguePairingResult(
                request.tournamentId(), request.groupConfigurationId(),
                request.groupConfigurationVersion(), request.randomSeed(),
                orderedGroups, pairings, summaries);

        // Validate the combined result against the original request.
        groupLeaguePairingValidator.validate(request, result);
        return result;
    }

    // ==========================================
    // 3. GENERATE AND VALIDATE INDIVIDUAL GROUP
    // ==========================================

    private List<GroupLeaguePairing> generateGroupPairings(GroupPairingInput group) {
        List<RoundRobinMatch> matches = roundRobinGenerator.generate(group.teams(), false);
        leaguePairingValidator.validate(group.teams(), matches, SINGLE_ROUND_ROBIN, 0);
        return matches.stream()
                .map(match -> new GroupLeaguePairing(group.groupId(), match))
                .toList();
    }

    // ==========================================
    // 4. BUILD GROUP SUMMARY
    // ==========================================

    private GroupLeaguePairingSummary buildSummary(GroupPairingInput group) {
        int teams = group.totalTeams();
        LeagueMatchCountResult counts = leagueMatchCountCalculator.calculate(
                teams, SINGLE_ROUND_ROBIN, 0);
        int rounds = teams % 2 == 0 ? teams - 1 : teams;
        return new GroupLeaguePairingSummary(
                group.groupId(), group.groupName(), teams,
                counts.leagueMatchesPerTeam(), rounds, counts.totalLeagueMatches());
    }
    // ==========================================
    // 5. DETERMINISTIC GROUP RANDOMIZATION
    // ==========================================

    private List<GroupPairingInput> randomizeGroups(GroupLeaguePairingRequest request) {
        return request.groups().stream()
                .sorted(Comparator.comparingInt(GroupPairingInput::displayOrder)
                        .thenComparing(GroupPairingInput::groupId))
                .map(group -> randomizeGroup(group, request.randomSeed()))
                .toList();
    }

    private GroupPairingInput randomizeGroup(GroupPairingInput group, long seed) {
        List<TournamentTeam> teams = new ArrayList<>(group.teams());
        teams.sort(Comparator.comparing(TournamentTeam::getId));
        SplittableRandom random = new SplittableRandom(deriveGroupSeed(seed, group.groupId()));

        // Fisher-Yates shuffle on a private copy; preserve group membership.
        for (int i = teams.size() - 1; i > 0; i--) {
            Collections.swap(teams, i, random.nextInt(i + 1));
        }
        return new GroupPairingInput(group.groupId(), group.groupName(),
                group.displayOrder(), teams);
    }

    // ==========================================
    // 6. DERIVE INDEPENDENT GROUP SEED
    // ==========================================

    private long deriveGroupSeed(long seed, UUID groupId) {
        return mix64(mix64(seed ^ groupId.getMostSignificantBits())
                ^ groupId.getLeastSignificantBits());
    }

    private long mix64(long value) {
        value = (value ^ (value >>> 30)) * 0xbf58476d1ce4e5b9L;
        value = (value ^ (value >>> 27)) * 0x94d049bb133111ebL;
        return value ^ (value >>> 31);
    }
}
