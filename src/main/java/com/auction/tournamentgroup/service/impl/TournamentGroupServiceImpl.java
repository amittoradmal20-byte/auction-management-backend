package com.auction.tournamentgroup.service.impl;

import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.auction.tournamentgroup.dto.request.TournamentGroupCreateRequest;
import com.auction.tournamentgroup.dto.request.TournamentGroupUpdateRequest;
import com.auction.tournamentgroup.dto.response.TournamentGroupResponse;
import com.auction.tournamentgroup.entity.TournamentGroup;
import com.auction.tournamentgroup.entity.TournamentGroupConfiguration;
import com.auction.tournamentgroup.enums.GroupAllocationMethod;
import com.auction.tournamentgroup.repository.TournamentGroupRepository;
import com.auction.tournamentgroup.repository.TournamentGroupTeamRepository;
import com.auction.tournamentgroup.service.TournamentGroupService;
import com.auction.tournamentgroup.service.support.TournamentGroupServiceSupport;
import com.auction.tournamentgroup.validator.TournamentGroupConfigurationValidator;

@Service
@Transactional
public class TournamentGroupServiceImpl implements TournamentGroupService {

    // ==========================================
    // 1. DEPENDENCIES AND CONSTRUCTOR
    // ==========================================
    private final TournamentGroupRepository groupRepository;
    private final TournamentGroupTeamRepository allocationRepository;
    private final TournamentGroupServiceSupport support;
    private final TournamentGroupConfigurationValidator validator;

    public TournamentGroupServiceImpl(
            TournamentGroupRepository groupRepository,
            TournamentGroupTeamRepository allocationRepository,
            TournamentGroupServiceSupport support,
            TournamentGroupConfigurationValidator validator) {
        this.groupRepository = groupRepository;
        this.allocationRepository = allocationRepository;
        this.support = support;
        this.validator = validator;
    }

    // ==========================================
    // 2. CREATE GROUP
    // ==========================================
    @Override
    public TournamentGroupResponse createGroup(UUID configurationId,
            TournamentGroupCreateRequest request) {
        TournamentGroupConfiguration configuration = support.requireEditableConfigurationForUpdate(
                configurationId, request.getExpectedVersion());
        String name = normalize(request.getName());
        String description = normalize(request.getDescription());
        validator.validateGroupName(configurationId, name, null);
        validator.validateGroupDisplayOrder(configurationId, request.getDisplayOrder(), null);
        validateDescription(description);
        if (groupRepository.countByConfiguration_Id(configurationId)
                >= configuration.getTournament().getMaxTeams() / 2) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Group count exceeds tournament capacity for two teams per group");
        }
        // Changing the group structure invalidates random allocation provenance.
        resetRandomAllocation(configuration);
        support.touchAndFlush(configuration);
        TournamentGroup group = new TournamentGroup();
        group.setConfiguration(configuration);
        group.setName(name);
        group.setDescription(description);
        group.setDisplayOrder(request.getDisplayOrder());
        group = groupRepository.saveAndFlush(group);
        return support.buildGroupResponse(group, List.of());
    }

    // ==========================================
    // 3. RETRIEVE GROUPS
    // ==========================================
    @Override
    @Transactional(readOnly = true)
    public List<TournamentGroupResponse> getGroups(UUID configurationId) {
        TournamentGroupConfiguration configuration = support.requireConfiguration(configurationId);
        return support.buildGroupResponses(support.loadSnapshot(configuration));
    }

    @Override
    @Transactional(readOnly = true)
    public TournamentGroupResponse getGroup(UUID configurationId, UUID groupId) {
        support.requireConfiguration(configurationId);
        TournamentGroup group = support.requireGroup(configurationId, groupId);
        return support.buildGroupResponse(group,
                allocationRepository.findByGroup_IdAndConfiguration_IdOrderByDisplayOrderAsc(
                        groupId, configurationId));
    }

    // ==========================================
    // 4. UPDATE GROUP
    // ==========================================
    @Override
    public TournamentGroupResponse updateGroup(UUID configurationId, UUID groupId,
            TournamentGroupUpdateRequest request) {
        TournamentGroupConfiguration configuration = support.requireEditableConfigurationForUpdate(
                configurationId, request.getExpectedVersion());
        TournamentGroup group = support.requireGroup(configurationId, groupId);
        String name = normalize(request.getName());
        String description = normalize(request.getDescription());
        validator.validateGroupName(configurationId, name, groupId);
        validator.validateGroupDisplayOrder(configurationId, request.getDisplayOrder(), groupId);
        validateDescription(description);
        // Metadata edits preserve allocation provenance; order changes do not.
        if (!group.getDisplayOrder().equals(request.getDisplayOrder())) {
            resetRandomAllocation(configuration);
        }
        support.touchAndFlush(configuration);
        group.setName(name);
        group.setDescription(description);
        group.setDisplayOrder(request.getDisplayOrder());
        group = groupRepository.saveAndFlush(group);
        return support.buildGroupResponse(group,
                allocationRepository.findByGroup_IdAndConfiguration_IdOrderByDisplayOrderAsc(
                        groupId, configurationId));
    }

    // ==========================================
    // 5. DELETE EMPTY GROUP
    // ==========================================
    @Override
    public void deleteGroup(UUID configurationId, UUID groupId, Long expectedVersion) {
        TournamentGroupConfiguration configuration = support.requireEditableConfigurationForUpdate(
                configurationId, expectedVersion);
        TournamentGroup group = support.requireGroup(configurationId, groupId);
        if (groupRepository.countByConfiguration_Id(configurationId) <= 2) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Configuration must retain at least two groups");
        }
        // Require explicit removal or reassignment before deleting a populated group.
        if (allocationRepository.countByGroup_IdAndConfiguration_Id(groupId, configurationId) > 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Remove or reassign all allocated teams before deleting this group");
        }
        resetRandomAllocation(configuration);
        support.touchAndFlush(configuration);
        groupRepository.delete(group);
        groupRepository.flush();
    }

    // ==========================================
    // 6. SHARED VALIDATION AND NORMALIZATION
    // ==========================================
    private String normalize(String value) {
        return value == null || value.isBlank() ? null : value.strip();
    }

    private void validateDescription(String description) {
        if (description != null && description.length() > 500) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Description must be at most 500 characters");
        }
    }

    private void resetRandomAllocation(TournamentGroupConfiguration configuration) {
        configuration.setAllocationMethod(GroupAllocationMethod.MANUAL);
        configuration.setRandomSeed(null);
    }
}
