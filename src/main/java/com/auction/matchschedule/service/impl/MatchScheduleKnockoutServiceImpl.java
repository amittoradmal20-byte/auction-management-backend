package com.auction.matchschedule.service.impl;
import java.util.*;
import java.time.LocalDateTime;
import java.util.concurrent.ThreadLocalRandom;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import com.auction.matchschedule.dto.request.*;
import com.auction.matchschedule.dto.response.*;
import com.auction.matchschedule.entity.*;
import com.auction.matchschedule.enums.*;
import com.auction.matchschedule.repository.*;
import com.auction.matchschedule.engine.knockout.*;
import com.auction.matchschedule.engine.knockout.model.*;
import com.auction.matchschedule.mapper.MatchScheduleKnockoutMapper;
import com.auction.matchschedule.service.MatchScheduleKnockoutService;
import com.auction.matchschedule.service.support.DeferredKnockoutFixtureUpdateService;
import com.auction.matchschedule.validator.LeagueCompletionValidator;
import com.auction.tournamentgroup.service.support.TournamentGroupServiceSupport;
import com.auction.tournamentgroup.enums.TournamentGroupConfigurationStatus;
import com.auction.tournamentgroup.entity.TournamentGroup;
import com.auction.repository.UserRepository;
import com.auction.entity.UserAccount;

@Service
@Transactional(readOnly = true)
public class MatchScheduleKnockoutServiceImpl implements MatchScheduleKnockoutService {
    // 1. DEPENDENCIES
    private final MatchScheduleRepository schedules;
    private final MatchScheduleKnockoutConfigRepository configs;
    private final MatchScheduleKnockoutMappingRepository mappings;
    private final MatchScheduleFixtureRepository fixtures;
    private final TournamentGroupServiceSupport groups;
    private final QualificationSlotGenerator slots;
    private final KnockoutMappingValidator validator;
    private final RandomKnockoutMappingEngine random;
    private final DynamicKnockoutBracketGenerator brackets;
    private final MatchScheduleKnockoutMapper mapper;
    private final UserRepository users;
    private final LeagueCompletionValidator leagueCompletionValidator;
    private final DeferredKnockoutFixtureUpdateService deferredFixtureUpdateService;
    public MatchScheduleKnockoutServiceImpl(MatchScheduleRepository schedules,
            MatchScheduleKnockoutConfigRepository configs,
            MatchScheduleKnockoutMappingRepository mappings,
            MatchScheduleFixtureRepository fixtures,
            TournamentGroupServiceSupport groups,
            QualificationSlotGenerator slots,
            KnockoutMappingValidator validator,
            RandomKnockoutMappingEngine random,
            DynamicKnockoutBracketGenerator brackets,
            MatchScheduleKnockoutMapper mapper,
            UserRepository users,
            LeagueCompletionValidator leagueCompletionValidator,
            DeferredKnockoutFixtureUpdateService deferredFixtureUpdateService) {
        this.schedules = schedules;
        this.configs = configs;
        this.mappings = mappings;
        this.fixtures = fixtures;
        this.groups = groups;
        this.slots = slots;
        this.validator = validator;
        this.random = random;
        this.brackets = brackets;
        this.mapper = mapper;
        this.users = users;
        this.leagueCompletionValidator = Objects.requireNonNull(leagueCompletionValidator);
        this.deferredFixtureUpdateService = Objects.requireNonNull(deferredFixtureUpdateService);
    }
    // 2. READ OPERATIONS
    @Override public MatchScheduleKnockoutConfigResponse getConfiguration(UUID id) { return mapper.configuration(load(id, false).config()); }
    @Override public KnockoutQualificationResponse getQualifiers(UUID id) {
        var c = load(id, false); return mapper.qualifiers(c.config(), c.request(), slots.generate(c.request()));
    }
    @Override public KnockoutMappingResponse getMappings(UUID id) {
        var c = load(id, false); return mapper.mapping(c.config(), c.request(), saved(c), false);
    }
    @Override public DynamicKnockoutBracketResponse getBracket(UUID id) {
        var c = load(id, false);
        var m = c.config().getMappingStatus() == KnockoutMappingStatus.LOCKED ? saved(c) : null;
        return mapper.bracket(c.config(), brackets.generate(new DynamicKnockoutBracketRequest(c.request(), m)));
    }
    // 3. MANUAL AND RANDOM MAPPING
    @Override @Transactional public KnockoutMappingResponse saveManualMapping(UUID id, KnockoutManualMappingRequest r) {
        var c = load(id, true); editable(c, r.getExpectedVersion(), KnockoutMappingMethod.MANUAL);
        return replace(c, submitted(c, KnockoutMappingMethod.MANUAL, null, r.getMappings()));
    }
    @Override public KnockoutMappingResponse previewRandomMapping(UUID id, KnockoutRandomPreviewRequest r) {
        var c = load(id, false); editable(c, r.getExpectedVersion(), KnockoutMappingMethod.RANDOM);
        long seed = r.getRandomSeed() == null ? ThreadLocalRandom.current().nextLong(1L << 48) : r.getRandomSeed();
        return mapper.mapping(c.config(), c.request(), random.generate(c.request(), seed), true);
    }
    @Override @Transactional public KnockoutMappingResponse confirmRandomMapping(UUID id, KnockoutRandomConfirmRequest r) {
        var c = load(id, true); editable(c, r.getExpectedVersion(), KnockoutMappingMethod.RANDOM);
        if (r.getRandomSeed() == null) throw bad("Random seed required.");
        var expected = random.generate(c.request(), r.getRandomSeed());
        var actual = submitted(c, KnockoutMappingMethod.RANDOM, r.getRandomSeed(), r.getMappings());
        if (!new HashSet<>(expected.mappings()).equals(new HashSet<>(actual.mappings()))) throw conflict("Random preview no longer matches.");
        return replace(c, expected);
    }
    // 4. FINAL CONFIRMATION
    @Override @Transactional public KnockoutMappingResponse confirmMapping(UUID id, KnockoutMappingConfirmRequest r) {
        var c = load(id, true); editable(c, r.getExpectedVersion(), c.config().getMappingMethod());
        if (c.config().getMappingStatus() != KnockoutMappingStatus.DRAFT) throw conflict("Save mapping before confirmation.");

        var m = saved(c);
        if (m == null) throw conflict("Mapping is incomplete.");
        var confirmedBy = currentUser();
        // Update deferred fixtures before locking the mapping, in the same transaction.
        if (c.config().getMappingTiming() == KnockoutMappingTiming.AFTER_LEAGUE) {
            requireVerifiedLeagueResults(c.config().getMatchSchedule());
            deferredFixtureUpdateService.update(c.config().getMatchSchedule(), c.config(), m);
        }
        c.config().setConfirmedBy(confirmedBy); c.config().setConfirmedAt(LocalDateTime.now());
        c.config().setMappingStatus(KnockoutMappingStatus.LOCKED); touch(c.config());
        return mapper.mapping(c.config(), c.request(), m, false);
    }
    // 5. SCOPED CONFIGURATION AND ROSTER
    private record Context(MatchScheduleKnockoutConfig config, KnockoutMappingRequest request, Map<UUID,TournamentGroup> groupById) {}
    private Context load(UUID id, boolean write) {
        if (write) groups.requireTournamentForUpdate(schedules.findTournamentIdByScheduleId(id).orElseThrow(() -> missing("Schedule not found.")));
        var schedule = schedules.findById(id).orElseThrow(() -> missing("Schedule not found."));
        if (schedule.getCompetitionFormat() != CompetitionFormat.GROUP_BASED_LEAGUE || !"SINGLE_ELIMINATION".equals(schedule.getPlayoffFormat())) throw conflict("Dynamic knockout configuration required.");
        var config = configs.findByMatchSchedule_Id(id).orElseThrow(() -> missing("Knockout configuration not found."));
        var gc = schedule.getGroupConfiguration();
        if (gc == null || !schedule.getTournament().getId().equals(gc.getTournament().getId()) || gc.getStatus() != TournamentGroupConfigurationStatus.LOCKED || !Objects.equals(gc.getVersion(), schedule.getGroupConfigurationVersion())) throw conflict("Group configuration changed or is not locked.");
        var snapshot = groups.loadSnapshot(gc);
        Map<UUID,TournamentGroup> byId = new HashMap<>(); Map<UUID,Integer> counts = new HashMap<>();
        for (var g : snapshot.groups()) { byId.put(g.getId(), g); counts.put(g.getId(), 0); }
        Set<UUID> eligible = new HashSet<>(); snapshot.eligibleTeams().forEach(t -> eligible.add(t.getId()));
        Set<UUID> allocated = new HashSet<>();
        for (var a : snapshot.allocations()) {
            UUID gid = a.getGroup().getId(), tid = a.getTournamentTeam().getId();
            if (!byId.containsKey(gid) || !eligible.contains(tid) || !allocated.add(tid)) throw conflict("Invalid group allocation.");
            counts.merge(gid, 1, Integer::sum);
        }
        if (!allocated.equals(eligible)) throw conflict("Incomplete group allocation.");
        try {
            var inputs = snapshot.groups().stream().map(g -> new KnockoutGroupInput(g.getId(), g.getName(), g.getDisplayOrder(), counts.get(g.getId()))).toList();
            var q = new KnockoutMappingRequest(schedule.getTournament().getId(), gc.getId(), gc.getVersion(), inputs, schedule.getQualifiersPerGroup(), Boolean.TRUE.equals(config.getAvoidSameGroupInFirstRound()));
            if (!Objects.equals(schedule.getQualifyingTeamCount(), q.totalQualifiers())) throw conflict("Qualification count changed.");
            return new Context(config, q, byId);
        } catch (IllegalArgumentException e) { throw conflict(e.getMessage()); }
    }
    // 6. VALIDATION AND PERSISTENCE
    private void editable(Context c, Long version, KnockoutMappingMethod method) {
        if (!Objects.equals(version, c.config().getVersion())) throw conflict("Mapping version changed.");
        if (c.config().getMappingStatus() == KnockoutMappingStatus.LOCKED) throw conflict("Mapping is locked.");
        if (c.config().getMappingMethod() != method) throw conflict("Mapping method mismatch.");
        var schedule = c.config().getMatchSchedule();
        if (schedule.getStatus() == MatchScheduleStatus.CANCELLED || schedule.getStatus() == MatchScheduleStatus.COMPLETED) throw conflict("Schedule is closed.");
        if (c.config().getMappingTiming() == KnockoutMappingTiming.BEFORE_LEAGUE) {
            if (schedule.getStatus() != MatchScheduleStatus.DRAFT) throw conflict("Before-league mapping requires a draft schedule.");
            if (fixtures.existsByMatchSchedule_IdAndMatchStageNot(schedule.getId(), MatchStage.LEAGUE.name())) throw conflict("Knockout fixtures already exist.");
        } else if (c.config().getMappingTiming() == KnockoutMappingTiming.AFTER_LEAGUE) {
            if (schedule.getStatus() != MatchScheduleStatus.IN_PROGRESS) throw conflict("After-league mapping requires an in-progress schedule.");
            leagueCompletionValidator.requireCompleted(schedule);
            if (!fixtures.existsByMatchSchedule_IdAndMatchStageNot(schedule.getId(), MatchStage.LEAGUE.name())) throw conflict("Deferred knockout fixtures are required.");
        } else {
            throw conflict("Unsupported knockout mapping timing.");
        }
    }
    private KnockoutMappingResult submitted(Context c, KnockoutMappingMethod method, Long seed, List<KnockoutMappingSlotRequest> rows) {
        if (rows == null) throw bad("Mappings required.");
        try {
            List<KnockoutMappingSlot> result = new ArrayList<>();
            for (var r : rows) {
                if (r == null || r.getQualificationRank() == null || r.getBracketMatchNumber() == null) throw bad("Incomplete mapping slot.");
                var g = c.groupById().get(r.getGroupId()); if (g == null) throw bad("Unknown group.");
                result.add(new KnockoutMappingSlot(r.getBracketMatchNumber(), r.getParticipantSide(), new QualificationSlot(g.getId(), g.getName(), r.getQualificationRank())));
            }
            return validator.validate(c.request(), method, seed, result);
        } catch (IllegalArgumentException e) { throw bad(e.getMessage()); }
    }
    private KnockoutMappingResult saved(Context c) {
        var rows = mappings.findByKnockoutConfig_IdOrderByBracketMatchNumberAscParticipantSideAsc(c.config().getId());
        if (c.config().getMappingStatus() == KnockoutMappingStatus.PENDING && rows.isEmpty()) return null;
        try {
            return validator.validate(c.request(), c.config().getMappingMethod(), c.config().getRandomSeed(), rows.stream().map(r -> new KnockoutMappingSlot(r.getBracketMatchNumber(), r.getParticipantSide(), new QualificationSlot(r.getGroup().getId(), r.getGroup().getName(), r.getQualificationRank()))).toList());
        } catch (IllegalArgumentException e) { throw conflict("Stored mapping invalid: " + e.getMessage()); }
    }
    private KnockoutMappingResponse replace(Context c, KnockoutMappingResult m) {
        var config = c.config(); config.setMappingStatus(KnockoutMappingStatus.DRAFT); config.setRandomSeed(m.randomSeed());
        touch(config); mappings.deleteByKnockoutConfig_Id(config.getId()); mappings.flush();
        var rows = m.mappings().stream().map(s -> {
            var row = new MatchScheduleKnockoutMapping(); row.setKnockoutConfig(config); row.setMatchSchedule(config.getMatchSchedule());
            row.setGroupConfiguration(config.getMatchSchedule().getGroupConfiguration()); row.setGroup(c.groupById().get(s.qualificationSlot().groupId()));
            row.setQualificationRank(s.qualificationSlot().qualificationRank()); row.setBracketMatchNumber(s.bracketMatchNumber()); row.setParticipantSide(s.participantSide()); return row;
        }).toList();
        mappings.saveAllAndFlush(rows); return mapper.mapping(config, c.request(), m, false);
    }
    private void touch(MatchScheduleKnockoutConfig c) {
        var now = LocalDateTime.now(); var previous = c.getUpdatedAt();
        c.setUpdatedAt(previous != null && !now.isAfter(previous) ? previous.plusNanos(1000) : now); configs.flush();
    }
    // 7. VERIFIED LEAGUE RESULT GATE
    private void requireVerifiedLeagueResults(MatchSchedule schedule) {
        leagueCompletionValidator.requireCompleted(schedule);
        // Fail closed until authoritative match-result verification is implemented.
        // Fixture completion status alone is not sufficient evidence.
        throw conflict("Verified league results are not available yet.");
    }
    // 8. AUTHENTICATION AND ERRORS
    private UserAccount currentUser() {
        var a = SecurityContextHolder.getContext().getAuthentication();
        if (a == null || !a.isAuthenticated() || a instanceof AnonymousAuthenticationToken) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication required.");
        return users.findByUsernameWithProfile(a.getName()).orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User not found."));
    }
    private ResponseStatusException bad(String m) { return new ResponseStatusException(HttpStatus.BAD_REQUEST, m); }
    private ResponseStatusException conflict(String m) { return new ResponseStatusException(HttpStatus.CONFLICT, m); }
    private ResponseStatusException missing(String m) { return new ResponseStatusException(HttpStatus.NOT_FOUND, m); }
}
