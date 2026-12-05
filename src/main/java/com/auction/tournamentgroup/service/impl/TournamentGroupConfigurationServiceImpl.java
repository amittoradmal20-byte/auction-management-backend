package com.auction.tournamentgroup.service.impl;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.auction.tournament.entity.Tournament;
import com.auction.tournamentgroup.dto.request.TournamentGroupConfigurationCreateRequest;
import com.auction.tournamentgroup.dto.request.TournamentGroupConfigurationUpdateRequest;
import com.auction.tournamentgroup.dto.request.TournamentGroupVersionRequest;
import com.auction.tournamentgroup.dto.response.TournamentGroupConfigurationResponse;
import com.auction.tournamentgroup.dto.response.TournamentGroupValidationResponse;
import com.auction.tournamentgroup.entity.TournamentGroup;
import com.auction.tournamentgroup.entity.TournamentGroupConfiguration;
import com.auction.tournamentgroup.enums.GroupAllocationMethod;
import com.auction.tournamentgroup.enums.TournamentGroupConfigurationStatus;
import com.auction.tournamentgroup.repository.TournamentGroupConfigurationRepository;
import com.auction.tournamentgroup.repository.TournamentGroupRepository;
import com.auction.tournamentgroup.service.TournamentGroupConfigurationService;
import com.auction.tournamentgroup.service.support.TournamentGroupServiceSupport;
import com.auction.tournamentgroup.service.support.TournamentGroupServiceSupport.ConfigurationSnapshot;
import com.auction.tournamentgroup.validator.TournamentGroupConfigurationValidator;

@Service
@Transactional
public class TournamentGroupConfigurationServiceImpl
        implements TournamentGroupConfigurationService {

    // ==========================================
    // 1. DEPENDENCIES AND CONSTRUCTOR
    // ==========================================
    private final TournamentGroupConfigurationRepository configurationRepository;
    private final TournamentGroupRepository groupRepository;
    private final TournamentGroupServiceSupport support;
    private final TournamentGroupConfigurationValidator validator;

    public TournamentGroupConfigurationServiceImpl(
            TournamentGroupConfigurationRepository configurationRepository,
            TournamentGroupRepository groupRepository,
            TournamentGroupServiceSupport support,
            TournamentGroupConfigurationValidator validator) {
        this.configurationRepository = configurationRepository;
        this.groupRepository = groupRepository;
        this.support = support;
        this.validator = validator;
    }

    // ==========================================
    // 2. CREATE CONFIGURATION AND INITIAL GROUPS
    // ==========================================
    @Override
    public TournamentGroupConfigurationResponse createConfiguration(
            TournamentGroupConfigurationCreateRequest request) {
        Tournament tournament = support.requireTournamentForUpdate(request.getTournamentId());
        String name = normalize(request.getName());
        String description = normalize(request.getDescription());
        validator.validateConfigurationName(tournament.getId(), name, null);
        validateDescription(description);
        validator.validateInitialGroupCount(request.getNumberOfGroups());
        int count = request.getNumberOfGroups();
        // Draft groups may be empty, but must fit the tournament's capacity.
        if (count > tournament.getMaxTeams() / 2) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Group count exceeds tournament capacity for two teams per group");
        }
        TournamentGroupConfiguration configuration = new TournamentGroupConfiguration();
        configuration.setTournament(tournament);
        configuration.setName(name);
        configuration.setDescription(description);
        configuration.setStatus(TournamentGroupConfigurationStatus.DRAFT);
        configuration.setAllocationMethod(GroupAllocationMethod.MANUAL);
        configuration.setRandomSeed(null);
        configuration = configurationRepository.saveAndFlush(configuration);

        List<TournamentGroup> groups = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            TournamentGroup group = new TournamentGroup();
            group.setConfiguration(configuration);
            group.setName("Group " + groupLabel(i + 1));
            group.setDisplayOrder(i + 1);
            groups.add(group);
        }
        groupRepository.saveAllAndFlush(groups);
        return support.buildConfigurationResponse(configuration);
    }

    // ==========================================
    // 3. RETRIEVE CONFIGURATIONS
    // ==========================================
    @Override
    @Transactional(readOnly = true)
    public TournamentGroupConfigurationResponse getConfiguration(UUID configurationId) {
        return support.buildConfigurationResponse(support.requireConfiguration(configurationId));
    }

    @Override
    @Transactional(readOnly = true)
    public List<TournamentGroupConfigurationResponse> getConfigurationsByTournament(UUID tournamentId) {
        support.requireTournament(tournamentId);
        return configurationRepository.findByTournament_IdOrderByCreatedAtDescIdAsc(tournamentId)
                .stream().map(support::buildConfigurationResponse).toList();
    }

    // ==========================================
    // 4. UPDATE CONFIGURATION METADATA
    // ==========================================
    @Override
    public TournamentGroupConfigurationResponse updateConfiguration(UUID configurationId,
            TournamentGroupConfigurationUpdateRequest request) {
        TournamentGroupConfiguration configuration = support.requireEditableConfigurationForUpdate(
                configurationId, request.getExpectedVersion());
        String name = normalize(request.getName());
        String description = normalize(request.getDescription());
        validator.validateConfigurationName(configuration.getTournament().getId(), name, configurationId);
        validateDescription(description);
        configuration.setName(name);
        configuration.setDescription(description);
        support.touchAndFlush(configuration);
        return support.buildConfigurationResponse(configuration);
    }

    // ==========================================
    // 5. DELETE UNLOCKED CONFIGURATION
    // ==========================================
    @Override
    public void deleteConfiguration(UUID configurationId, Long expectedVersion) {
        TournamentGroupConfiguration configuration = support.requireConfigurationForUpdate(configurationId);
        validator.validateNotLocked(configuration);
        validator.validateVersion(configuration, expectedVersion);
        // Version-checked parent DELETE; database cascades remove groups and allocations.
        // Schedule foreign keys protect referenced configurations.
        configurationRepository.delete(configuration);
        configurationRepository.flush();
    }

    // ==========================================
    // 6. VALIDATE AND TRANSITION TO READY
    // ==========================================
    @Override
    public TournamentGroupValidationResponse validateConfiguration(UUID configurationId,
            TournamentGroupVersionRequest request) {
        TournamentGroupConfiguration configuration = support.requireEditableConfigurationForUpdate(
                configurationId, request.getExpectedVersion());
        ConfigurationSnapshot snapshot = support.loadSnapshot(configuration);
        TournamentGroupValidationResponse response = validator.validateReadiness(configuration,
                snapshot.groups(), snapshot.eligibleTeams(), snapshot.allocations());
        if (response.isConfigurationValid()) {
            configuration.setStatus(TournamentGroupConfigurationStatus.READY);
            support.touchAndFlush(configuration);
            response.setStatus(configuration.getStatus());
            response.setVersion(configuration.getVersion());
        }
        return response;
    }

    // ==========================================
    // 7. REOPEN READY CONFIGURATION
    // ==========================================
    @Override
    public TournamentGroupConfigurationResponse reopenConfiguration(UUID configurationId,
            TournamentGroupVersionRequest request) {
        TournamentGroupConfiguration configuration = support.requireConfigurationForUpdate(configurationId);
        validator.validateReopen(configuration);
        validator.validateVersion(configuration, request.getExpectedVersion());
        configuration.setStatus(TournamentGroupConfigurationStatus.DRAFT);
        support.touchAndFlush(configuration);
        return support.buildConfigurationResponse(configuration);
    }

    // ==========================================
    // 8. NORMALIZATION AND GROUP LABELS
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

    // 1 -> A, 26 -> Z, 27 -> AA, 28 -> AB.
    private String groupLabel(int number) {
        StringBuilder label = new StringBuilder();
        while (number > 0) {
            number--;
            label.append((char) ('A' + number % 26));
            number /= 26;
        }
        return label.reverse().toString();
    }
}
