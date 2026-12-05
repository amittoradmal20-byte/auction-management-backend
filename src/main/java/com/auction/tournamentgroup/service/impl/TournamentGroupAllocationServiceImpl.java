package com.auction.tournamentgroup.service.impl;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

import com.auction.tournamentgroup.engine.RandomGroupAllocationEngine;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.auction.tournamentgroup.dto.request.TournamentGroupAllocationItemRequest;
import com.auction.tournamentgroup.dto.request.TournamentGroupAllocationRequest;
import com.auction.tournamentgroup.dto.request.TournamentGroupRandomAllocationConfirmRequest;
import com.auction.tournamentgroup.dto.request.TournamentGroupRandomAllocationPreviewRequest;
import com.auction.tournamentgroup.dto.response.TournamentGroupAllocationResponse;
import com.auction.tournamentgroup.dto.response.TournamentGroupEligibleTeamResponse;
import com.auction.tournamentgroup.dto.response.TournamentGroupRandomAllocationPreviewResponse;
import com.auction.tournamentgroup.entity.TournamentGroup;
import com.auction.tournamentgroup.entity.TournamentGroupConfiguration;
import com.auction.tournamentgroup.entity.TournamentGroupTeam;
import com.auction.tournamentgroup.enums.GroupAllocationMethod;
import com.auction.tournamentgroup.repository.TournamentGroupTeamRepository;
import com.auction.tournamentgroup.service.TournamentGroupAllocationService;
import com.auction.tournamentgroup.service.support.TournamentGroupServiceSupport;
import com.auction.tournamentgroup.service.support.TournamentGroupServiceSupport.ConfigurationSnapshot;
import com.auction.tournamentgroup.validator.TournamentGroupConfigurationValidator;
import com.auction.tournamentteam.entity.TournamentTeam;

@Service
@Transactional
public class TournamentGroupAllocationServiceImpl
        implements TournamentGroupAllocationService {

    // ==========================================
    // 1. DEPENDENCIES AND CONSTRUCTOR
    // ==========================================
    private final TournamentGroupTeamRepository allocationRepository;
    private final TournamentGroupServiceSupport support;
    private final TournamentGroupConfigurationValidator validator;

    private final RandomGroupAllocationEngine randomEngine;

    public TournamentGroupAllocationServiceImpl(
            TournamentGroupTeamRepository allocationRepository,
            TournamentGroupServiceSupport support,
            TournamentGroupConfigurationValidator validator,
            RandomGroupAllocationEngine randomEngine) {
        this.allocationRepository = allocationRepository;
        this.support = support;
        this.validator = validator;
        this.randomEngine = randomEngine;
    }

    // ==========================================
    // 2. ALLOCATION RETRIEVAL
    // ==========================================
    @Override
    @Transactional(readOnly = true)
    public List<TournamentGroupEligibleTeamResponse> getEligibleTeams(UUID configurationId) {
        return support.buildEligibleTeamResponses(
                support.loadSnapshot(support.requireConfiguration(configurationId)));
    }

    @Override
    @Transactional(readOnly = true)
    public List<TournamentGroupEligibleTeamResponse> getUnallocatedTeams(UUID configurationId) {
        return support.buildUnallocatedTeamResponses(
                support.loadSnapshot(support.requireConfiguration(configurationId)));
    }

    @Override
    @Transactional(readOnly = true)
    public TournamentGroupAllocationResponse getAllocation(UUID configurationId) {
        return support.buildAllocationResponse(support.requireConfiguration(configurationId));
    }

    // ==========================================
    // 3. MANUAL ALLOCATION
    // ==========================================
    @Override
    public TournamentGroupAllocationResponse saveManualAllocation(
            UUID configurationId, TournamentGroupAllocationRequest request) {
        if (request == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Allocation request is required");
        }
        TournamentGroupConfiguration configuration = support.requireEditableConfigurationForUpdate(
                configurationId, request.getExpectedVersion());
        ConfigurationSnapshot snapshot = support.loadSnapshot(configuration);
        validator.validateAllocation(configuration, snapshot.groups(),
                snapshot.eligibleTeams(), request.getGroups());
        return replaceAllocation(configuration, snapshot, request.getGroups(),
                GroupAllocationMethod.MANUAL, null);
    }

    // ==========================================
    // 4. ATOMIC ALLOCATION REPLACEMENT
    // ==========================================
    // Caller must validate the request and expected version before invoking.
    private TournamentGroupAllocationResponse replaceAllocation(
            TournamentGroupConfiguration configuration,
            ConfigurationSnapshot snapshot,
            List<TournamentGroupAllocationItemRequest> items,
            GroupAllocationMethod method, Long seed) {
        List<TournamentGroupTeam> replacements = buildReplacements(configuration, snapshot, items);

        // Version-checked parent update before changing child records.
        configuration.setAllocationMethod(method);
        configuration.setRandomSeed(seed);
        support.touchAndFlush(configuration);

        // Flush deletes before inserts to avoid unique constraint collisions.
        allocationRepository.deleteAll(snapshot.allocations());
        allocationRepository.flush();
        allocationRepository.saveAll(replacements);
        allocationRepository.flush();

        return support.buildAllocationResponse(configuration);
    }

    private List<TournamentGroupTeam> buildReplacements(
            TournamentGroupConfiguration configuration, ConfigurationSnapshot snapshot,
            List<TournamentGroupAllocationItemRequest> items) {
        Map<UUID, TournamentGroup> groups = new HashMap<>();
        for (TournamentGroup group : snapshot.groups()) {
            groups.put(group.getId(), group);
        }
        Map<UUID, TournamentTeam> teams = new HashMap<>();
        for (TournamentTeam team : snapshot.eligibleTeams()) {
            teams.put(team.getId(), team);
        }
        List<TournamentGroupTeam> replacements = new ArrayList<>();
        for (TournamentGroupAllocationItemRequest item : items) {
            int order = 1;
            for (UUID teamId : item.getTournamentTeamIds()) {
                TournamentGroupTeam allocation = new TournamentGroupTeam();
                allocation.setConfiguration(configuration);
                allocation.setGroup(groups.get(item.getGroupId()));
                allocation.setTournamentTeam(teams.get(teamId));
                allocation.setDisplayOrder(order++);
                replacements.add(allocation);
            }
        }

        return replacements;
    }

    // ==========================================
    // 5. RANDOM ALLOCATION PREVIEW (READ ONLY)
    // ==========================================
    @Override
    @Transactional(readOnly = true)
    public TournamentGroupRandomAllocationPreviewResponse previewRandomAllocation(
            UUID configurationId, TournamentGroupRandomAllocationPreviewRequest request) {
        if (request == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Preview request is required");
        }
        TournamentGroupConfiguration configuration = support.requireEditableConfiguration(
                configurationId, request.getExpectedVersion());
        ConfigurationSnapshot snapshot = support.loadSnapshot(configuration);
        validator.validateRandomAllocation(configuration, snapshot.groups(), snapshot.eligibleTeams());
        long seed = request.getRandomSeed() == null
                ? ThreadLocalRandom.current().nextLong(1L << 48) : request.getRandomSeed();
        List<TournamentGroupAllocationItemRequest> items = generate(snapshot, seed);
        validator.validateAllocation(configuration, snapshot.groups(), snapshot.eligibleTeams(), items);
        List<TournamentGroupTeam> proposed = buildReplacements(configuration, snapshot, items);
        TournamentGroupRandomAllocationPreviewResponse response = new TournamentGroupRandomAllocationPreviewResponse();
        response.setConfigurationId(configurationId);
        response.setExpectedVersion(configuration.getVersion());
        response.setRandomSeed(seed);
        response.setPreviewSuccessful(true);
        response.setTotalGroups(snapshot.groups().size());
        response.setTotalEligibleTeams(snapshot.eligibleTeams().size());
        response.setTotalAllocatedTeams(proposed.size());
        response.setTotalUnallocatedTeams(0);
        response.setBalancedGroupSizes(true);
        response.setGroups(support.buildGroupResponses(new ConfigurationSnapshot(
                snapshot.groups(), snapshot.eligibleTeams(), proposed)));
        if (!snapshot.allocations().isEmpty()) {
            response.setWarnings(List.of("Confirmation will replace existing allocations."));
        }
        return response;
    }

    // ==========================================
    // 6. RANDOM ALLOCATION CONFIRMATION
    // ==========================================
    @Override
    public TournamentGroupAllocationResponse confirmRandomAllocation(
            UUID configurationId, TournamentGroupRandomAllocationConfirmRequest request) {
        if (request == null || request.getRandomSeed() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Confirmation request and seed are required");
        }
        TournamentGroupConfiguration configuration = support.requireEditableConfigurationForUpdate(
                configurationId, request.getExpectedVersion());
        ConfigurationSnapshot snapshot = support.loadSnapshot(configuration);
        validator.validateRandomAllocation(configuration, snapshot.groups(), snapshot.eligibleTeams());
        validator.validateAllocation(configuration, snapshot.groups(), snapshot.eligibleTeams(), request.getGroups());
        List<TournamentGroupAllocationItemRequest> expected = generate(snapshot, request.getRandomSeed());
        if (!asMap(expected).equals(asMap(request.getGroups()))) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Allocation no longer matches the generated preview. Generate a new preview.");
        }
        return replaceAllocation(configuration, snapshot, expected,
                GroupAllocationMethod.RANDOM, request.getRandomSeed());
    }

    // ==========================================
    // 7. RANDOM ALLOCATION HELPERS
    // ==========================================
    private List<TournamentGroupAllocationItemRequest> generate(ConfigurationSnapshot snapshot, long seed) {
        return randomEngine.allocate(snapshot.groups().stream().map(TournamentGroup::getId).toList(),
                snapshot.eligibleTeams().stream().map(TournamentTeam::getId).toList(), seed)
                .entrySet().stream().map(entry -> {
                    TournamentGroupAllocationItemRequest item = new TournamentGroupAllocationItemRequest();
                    item.setGroupId(entry.getKey());
                    item.setTournamentTeamIds(entry.getValue());
                    return item;
                }).toList();
    }

    private Map<UUID, List<UUID>> asMap(List<TournamentGroupAllocationItemRequest> items) {
        Map<UUID, List<UUID>> result = new HashMap<>();
        for (TournamentGroupAllocationItemRequest item : items) {
            result.put(item.getGroupId(), item.getTournamentTeamIds());
        }
        return result;
    }
}
