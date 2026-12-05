package com.auction.tournamentgroup.service.support;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import com.auction.exception.ResourceNotFoundException;
import com.auction.tournament.entity.Tournament;
import com.auction.tournament.repository.TournamentRepository;
import com.auction.tournamentgroup.dto.response.TournamentGroupAllocationResponse;
import com.auction.tournamentgroup.dto.response.TournamentGroupConfigurationResponse;
import com.auction.tournamentgroup.dto.response.TournamentGroupEligibleTeamResponse;
import com.auction.tournamentgroup.dto.response.TournamentGroupResponse;
import com.auction.tournamentgroup.entity.TournamentGroup;
import com.auction.tournamentgroup.entity.TournamentGroupConfiguration;
import com.auction.tournamentgroup.entity.TournamentGroupTeam;
import com.auction.tournamentgroup.mapper.TournamentGroupConfigurationMapper;
import com.auction.tournamentgroup.mapper.TournamentGroupMapper;
import com.auction.tournamentgroup.mapper.TournamentGroupTeamMapper;
import com.auction.tournamentgroup.repository.TournamentGroupConfigurationRepository;
import com.auction.tournamentgroup.repository.TournamentGroupRepository;
import com.auction.tournamentgroup.repository.TournamentGroupTeamRepository;
import com.auction.tournamentgroup.validator.TournamentGroupConfigurationValidator;
import com.auction.tournamentteam.entity.TournamentTeam;
import com.auction.tournamentteam.enums.TournamentTeamStatus;
import com.auction.tournamentteam.repository.TournamentTeamRepository;

@Component
@Transactional(propagation = Propagation.MANDATORY)
public class TournamentGroupServiceSupport {

    // ==========================================
    // 1. DEPENDENCIES AND CONSTRUCTOR
    // ==========================================
    private final TournamentRepository tournamentRepository;
    private final TournamentTeamRepository tournamentTeamRepository;
    private final TournamentGroupConfigurationRepository configurationRepository;
    private final TournamentGroupRepository groupRepository;
    private final TournamentGroupTeamRepository allocationRepository;
    private final TournamentGroupConfigurationMapper configurationMapper;
    private final TournamentGroupMapper groupMapper;
    private final TournamentGroupTeamMapper teamMapper;
    private final TournamentGroupConfigurationValidator validator;

    public TournamentGroupServiceSupport(
            TournamentRepository tournamentRepository,
            TournamentTeamRepository tournamentTeamRepository,
            TournamentGroupConfigurationRepository configurationRepository,
            TournamentGroupRepository groupRepository,
            TournamentGroupTeamRepository allocationRepository,
            TournamentGroupConfigurationMapper configurationMapper,
            TournamentGroupMapper groupMapper,
            TournamentGroupTeamMapper teamMapper,
            TournamentGroupConfigurationValidator validator) {
        this.tournamentRepository = tournamentRepository;
        this.tournamentTeamRepository = tournamentTeamRepository;
        this.configurationRepository = configurationRepository;
        this.groupRepository = groupRepository;
        this.allocationRepository = allocationRepository;
        this.configurationMapper = configurationMapper;
        this.groupMapper = groupMapper;
        this.teamMapper = teamMapper;
        this.validator = validator;
    }

    // ==========================================
    // 2. SCOPED ENTITY RETRIEVAL
    // ==========================================
    public Tournament requireTournament(UUID tournamentId) {
        return tournamentRepository.findById(tournamentId)
                .orElseThrow(() -> new ResourceNotFoundException("Tournament not found: " + tournamentId));
    }

    public TournamentGroupConfiguration requireConfiguration(UUID configurationId) {
        return configurationRepository.findById(configurationId)
                .orElseThrow(() -> new ResourceNotFoundException("Group configuration not found: " + configurationId));
    }

    public TournamentGroup requireGroup(UUID configurationId, UUID groupId) {
        return groupRepository.findByIdAndConfiguration_Id(groupId, configurationId)
                .orElseThrow(() -> new ResourceNotFoundException("Group not found in configuration: " + groupId));
    }

    public List<TournamentGroup> getGroups(UUID configurationId) {
        return groupRepository.findByConfiguration_IdOrderByDisplayOrderAsc(configurationId);
    }

    public List<TournamentGroupTeam> getAllocations(UUID configurationId) {
        return allocationRepository.findByConfiguration_IdOrderByGroup_DisplayOrderAscDisplayOrderAsc(configurationId);
    }

    // ==========================================
    // 3. ELIGIBLE ROSTER AND SNAPSHOT
    // ==========================================
    public List<TournamentTeam> getEligibleTeams(TournamentGroupConfiguration configuration) {
        return tournamentTeamRepository.findByTournamentIdAndStatus(
                configuration.getTournament().getId(), TournamentTeamStatus.ACTIVE)
                .stream().sorted(Comparator.comparing(TournamentTeam::getId)).toList();
    }

    public ConfigurationSnapshot loadSnapshot(TournamentGroupConfiguration configuration) {
        return new ConfigurationSnapshot(getGroups(configuration.getId()),
                getEligibleTeams(configuration), getAllocations(configuration.getId()));
    }

    public record ConfigurationSnapshot(List<TournamentGroup> groups,
            List<TournamentTeam> eligibleTeams, List<TournamentGroupTeam> allocations) {
        public ConfigurationSnapshot {
            groups = List.copyOf(groups);
            eligibleTeams = List.copyOf(eligibleTeams);
            allocations = List.copyOf(allocations);
        }
    }

    // ==========================================
    // 4. EDIT VALIDATION AND PARENT VERSION
    // ==========================================
    public TournamentGroupConfiguration requireEditableConfiguration(UUID configurationId, Long expectedVersion) {
        TournamentGroupConfiguration configuration = requireConfiguration(configurationId);
        validator.validateEditable(configuration);
        validator.validateVersion(configuration, expectedVersion);
        return configuration;
    }

    // Call once before child writes, in a writable transaction, after validation.
    // A real dirty parent update forces Hibernate's version-checked SQL UPDATE.
    // Flush now to obtain the new version and detect competing edits early.
    // Never assign the @Version property manually.
    public void touchAndFlush(TournamentGroupConfiguration configuration) {
        LocalDateTime previous = configuration.getUpdatedAt();
        LocalDateTime now = LocalDateTime.now();
        configuration.setUpdatedAt(previous != null && !now.isAfter(previous)
                ? previous.plusNanos(1000) : now);
        configurationRepository.flush();
    }

    // ==========================================
    // 5. GROUP RESPONSE ASSEMBLY
    // ==========================================
    public TournamentGroupResponse buildGroupResponse(TournamentGroup group,
            List<TournamentGroupTeam> allocations) {
        TournamentGroupResponse response = groupMapper.toResponse(group);
        response.setTeams(teamMapper.toResponseList(allocations.stream()
                .filter(a -> group.getId().equals(a.getGroup().getId())).toList()));
        response.setTotalTeams(response.getTeams().size());
        return response;
    }

    public List<TournamentGroupResponse> buildGroupResponses(ConfigurationSnapshot snapshot) {
        Map<UUID, List<TournamentGroupTeam>> byGroup = new HashMap<>();
        for (TournamentGroupTeam allocation : snapshot.allocations()) {
            byGroup.computeIfAbsent(allocation.getGroup().getId(), id -> new ArrayList<>()).add(allocation);
        }
        return snapshot.groups().stream().map(group -> buildGroupResponse(group,
                byGroup.getOrDefault(group.getId(), List.of()))).toList();
    }

    // ==========================================
    // 6. ELIGIBLE AND UNALLOCATED RESPONSES
    // ==========================================
    public List<TournamentGroupEligibleTeamResponse> buildEligibleTeamResponses(ConfigurationSnapshot snapshot) {
        Map<UUID, TournamentGroupTeam> byTeam = new HashMap<>();
        for (TournamentGroupTeam allocation : snapshot.allocations()) {
            byTeam.put(allocation.getTournamentTeam().getId(), allocation);
        }
        return snapshot.eligibleTeams().stream().map(team -> {
            TournamentGroupEligibleTeamResponse response = teamMapper.toEligibleTeamResponse(team);
            TournamentGroupTeam allocation = byTeam.get(team.getId());
            if (allocation != null) {
                response.setAllocated(true);
                response.setGroupId(allocation.getGroup().getId());
                response.setGroupName(allocation.getGroup().getName());
            }
            return response;
        }).toList();
    }

    public List<TournamentGroupEligibleTeamResponse> buildUnallocatedTeamResponses(ConfigurationSnapshot snapshot) {
        return buildEligibleTeamResponses(snapshot).stream().filter(team -> !team.isAllocated()).toList();
    }

    // ==========================================
    // 7. CONFIGURATION AND ALLOCATION RESPONSES
    // ==========================================
    public TournamentGroupConfigurationResponse buildConfigurationResponse(TournamentGroupConfiguration configuration) {
        ConfigurationSnapshot snapshot = loadSnapshot(configuration);
        TournamentGroupConfigurationResponse response = configurationMapper.toResponse(configuration);
        response.setGroups(buildGroupResponses(snapshot));
        response.setTotalGroups(snapshot.groups().size());
        response.setTotalEligibleTeams(snapshot.eligibleTeams().size());
        response.setTotalAllocatedTeams(snapshot.allocations().size());
        response.setTotalUnallocatedTeams(buildUnallocatedTeamResponses(snapshot).size());
        return response;
    }

    public TournamentGroupAllocationResponse buildAllocationResponse(TournamentGroupConfiguration configuration) {
        ConfigurationSnapshot snapshot = loadSnapshot(configuration);
        TournamentGroupAllocationResponse response = new TournamentGroupAllocationResponse();
        response.setConfigurationId(configuration.getId());
        response.setVersion(configuration.getVersion());
        response.setStatus(configuration.getStatus());
        response.setAllocationMethod(configuration.getAllocationMethod());
        response.setRandomSeed(configuration.getRandomSeed());
        response.setGroups(buildGroupResponses(snapshot));
        response.setUnallocatedTeams(buildUnallocatedTeamResponses(snapshot));
        response.setTotalGroups(snapshot.groups().size());
        response.setTotalEligibleTeams(snapshot.eligibleTeams().size());
        response.setTotalAllocatedTeams(snapshot.allocations().size());
        response.setTotalUnallocatedTeams(response.getUnallocatedTeams().size());
        return response;
    }

    // ==========================================
    // 8. TOURNAMENT-FIRST WRITE LOCKING
    // ==========================================
    // Call before loading mutable entities or roster snapshots.
    // The caller owns the transaction and the lock lasts until completion.
    public Tournament requireTournamentForUpdate(UUID tournamentId) {
        if (!TransactionSynchronizationManager.isActualTransactionActive()
                || TransactionSynchronizationManager.isCurrentTransactionReadOnly()) {
            throw new IllegalStateException("Tournament locking requires an active write transaction.");
        }
        return tournamentRepository.findByIdForUpdate(tournamentId)
                .orElseThrow(() -> new ResourceNotFoundException("Tournament not found: " + tournamentId));
    }

    public TournamentGroupConfiguration requireConfigurationForUpdate(UUID configurationId) {
        UUID tournamentId = configurationRepository.findTournamentIdByConfigurationId(configurationId)
                .orElseThrow(() -> new ResourceNotFoundException("Group configuration not found: " + configurationId));
        requireTournamentForUpdate(tournamentId);
        // Load after acquiring the lock, including after any concurrent deletion.
        return requireConfiguration(configurationId);
    }

    public TournamentGroupConfiguration requireEditableConfigurationForUpdate(
            UUID configurationId, Long expectedVersion) {
        TournamentGroupConfiguration configuration = requireConfigurationForUpdate(configurationId);
        validator.validateEditable(configuration);
        validator.validateVersion(configuration, expectedVersion);
        return configuration;
    }
}
