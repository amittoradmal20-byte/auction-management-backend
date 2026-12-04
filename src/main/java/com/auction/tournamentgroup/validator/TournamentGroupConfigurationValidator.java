package com.auction.tournamentgroup.validator;

import java.util.*;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import com.auction.tournamentgroup.entity.*;
import com.auction.tournamentgroup.enums.*;
import com.auction.tournamentgroup.repository.*;
import com.auction.tournamentgroup.dto.request.TournamentGroupAllocationItemRequest;
import com.auction.tournamentgroup.dto.response.TournamentGroupValidationResponse;
import com.auction.tournamentteam.entity.TournamentTeam;
import com.auction.tournamentteam.enums.TournamentTeamStatus;

@Component
public class TournamentGroupConfigurationValidator {

    // ==========================================
    // 1. DEPENDENCIES
    // ==========================================
    private final TournamentGroupConfigurationRepository configurationRepository;
    private final TournamentGroupRepository groupRepository;

    public TournamentGroupConfigurationValidator(
            TournamentGroupConfigurationRepository configurationRepository,
            TournamentGroupRepository groupRepository) {
        this.configurationRepository = configurationRepository;
        this.groupRepository = groupRepository;
    }

    // ==========================================
    // 2. LIFECYCLE AND VERSION
    // ==========================================
    public void validateEditable(TournamentGroupConfiguration configuration) {
        requireStatus(configuration, TournamentGroupConfigurationStatus.DRAFT);
    }

    public void validateReopen(TournamentGroupConfiguration configuration) {
        requireStatus(configuration, TournamentGroupConfigurationStatus.READY);
    }

    public void validateNotLocked(TournamentGroupConfiguration configuration) {
        if (configuration.getStatus() == TournamentGroupConfigurationStatus.LOCKED) {
            throw conflict("Group configuration is locked");
        }
    }

    public void validateScheduleUsable(TournamentGroupConfiguration configuration) {
        if (configuration.getStatus() != TournamentGroupConfigurationStatus.READY
                && configuration.getStatus() != TournamentGroupConfigurationStatus.LOCKED) {
            throw conflict("Group configuration must be READY or LOCKED");
        }
    }

    public void validateVersion(TournamentGroupConfiguration configuration, Long expectedVersion) {
        if (expectedVersion == null || expectedVersion < 0) {
            throw invalid("Expected version must be non-negative");
        }
        if (!Objects.equals(configuration.getVersion(), expectedVersion)) {
            throw conflict("Group configuration has changed; reload and retry");
        }
    }

    private void requireStatus(TournamentGroupConfiguration configuration,
            TournamentGroupConfigurationStatus status) {
        if (configuration.getStatus() != status) {
            throw conflict("Group configuration must be " + status);
        }
    }

    // ==========================================
    // 3. NAME AND DISPLAY ORDER VALIDATION
    // ==========================================
    public void validateConfigurationName(UUID tournamentId, String name, UUID excludedId) {
        validateName(name, 150);
        boolean duplicate = excludedId == null
                ? configurationRepository.existsByNormalizedName(tournamentId, name)
                : configurationRepository.existsByNormalizedNameExcludingId(tournamentId, name, excludedId);
        if (duplicate) throw conflict("Configuration name already exists");
    }

    public void validateGroupName(UUID configurationId, String name, UUID excludedId) {
        validateName(name, 100);
        boolean duplicate = excludedId == null
                ? groupRepository.existsByNormalizedName(configurationId, name)
                : groupRepository.existsByNormalizedNameExcludingId(configurationId, name, excludedId);
        if (duplicate) throw conflict("Group name already exists");
    }

    public void validateGroupDisplayOrder(UUID configurationId, Integer order, UUID excludedId) {
        if (order == null || order < 1) throw invalid("Display order must be positive");
        boolean duplicate = excludedId == null
                ? groupRepository.existsByConfiguration_IdAndDisplayOrder(configurationId, order)
                : groupRepository.existsByConfiguration_IdAndDisplayOrderAndIdNot(configurationId, order, excludedId);
        if (duplicate) throw conflict("Group display order already exists");
    }

    private void validateName(String name, int maxLength) {
        if (name == null || name.isBlank() || name.length() > maxLength) {
            throw invalid("Name must be non-blank and at most " + maxLength + " characters");
        }
    }

    public void validateInitialGroupCount(Integer count) {
        if (count == null || count < 2) throw invalid("At least two groups are required");
    }

    // ==========================================
    // 4. ELIGIBLE TEAM AND GROUP SNAPSHOTS
    // ==========================================
    // Caller supplies the complete current tournament roster inside its transaction.
    private Set<UUID> eligibleIds(TournamentGroupConfiguration configuration, List<TournamentTeam> roster) {
        Set<UUID> ids = new HashSet<>();
        UUID tournamentId = configuration.getTournament().getId();
        for (TournamentTeam team : roster) {
            if (team.getStatus() == TournamentTeamStatus.ACTIVE
                    && tournamentId.equals(team.getTournament().getId())) {
                ids.add(team.getId());
            }
        }
        return ids;
    }

    private Map<UUID, Integer> groupSizes(TournamentGroupConfiguration configuration, List<TournamentGroup> groups) {
        Map<UUID, Integer> sizes = new LinkedHashMap<>();
        for (TournamentGroup group : groups) {
            if (!configuration.getId().equals(group.getConfiguration().getId())
                    || group.getId() == null || sizes.putIfAbsent(group.getId(), 0) != null) {
                throw invalid("Invalid or duplicate group in configuration snapshot");
            }
        }
        return sizes;
    }

    // ==========================================
    // 5. MANUAL OR PROPOSED ALLOCATION VALIDATION
    // ==========================================
    // Omitted groups and teams remain unallocated in a complete replacement.
    public void validateAllocation(TournamentGroupConfiguration configuration,
            List<TournamentGroup> groups, List<TournamentTeam> roster,
            List<TournamentGroupAllocationItemRequest> items) {
        validateEditable(configuration);
        Set<UUID> validGroups = groupSizes(configuration, groups).keySet();
        Set<UUID> eligible = eligibleIds(configuration, roster);
        Set<UUID> seenGroups = new HashSet<>();
        Set<UUID> seenTeams = new HashSet<>();
        if (items == null) throw invalid("Allocation groups are required");
        for (TournamentGroupAllocationItemRequest item : items) {
            if (item == null || !validGroups.contains(item.getGroupId())
                    || !seenGroups.add(item.getGroupId())) {
                throw invalid("Unknown or duplicate allocation group");
            }
            if (item.getTournamentTeamIds() == null) throw invalid("Team list is required");
            for (UUID teamId : item.getTournamentTeamIds()) {
                if (!eligible.contains(teamId)) throw invalid("Ineligible tournament team: " + teamId);
                if (!seenTeams.add(teamId)) throw invalid("Duplicate tournament team: " + teamId);
            }
        }
    }

    // ==========================================
    // 6. RANDOM ALLOCATION PRECONDITIONS
    // ==========================================
    public void validateRandomAllocation(TournamentGroupConfiguration configuration,
            List<TournamentGroup> groups, List<TournamentTeam> roster) {
        validateEditable(configuration);
        int count = groupSizes(configuration, groups).size();
        validateInitialGroupCount(count);
        if (eligibleIds(configuration, roster).size() < 2L * count) {
            throw invalid("Random allocation requires at least two eligible teams per group");
        }
    }

    // ==========================================
    // 7. READINESS VALIDATION (NO STATE CHANGES)
    // ==========================================
    public TournamentGroupValidationResponse validateReadiness(
            TournamentGroupConfiguration configuration, List<TournamentGroup> groups,
            List<TournamentTeam> roster, List<TournamentGroupTeam> allocations) {
        TournamentGroupValidationResponse result = new TournamentGroupValidationResponse();
        result.setConfigurationId(configuration.getId());
        result.setStatus(configuration.getStatus());
        result.setVersion(configuration.getVersion());
        Map<UUID, Integer> sizes = groupSizes(configuration, groups);
        Set<UUID> eligible = eligibleIds(configuration, roster);
        Set<UUID> seen = new HashSet<>();
        Set<UUID> assignedEligible = new HashSet<>();
        boolean duplicate = false;
        boolean allEligible = true;
        boolean validReferences = true;
        for (TournamentGroupTeam allocation : allocations) {
            UUID teamId = allocation.getTournamentTeam().getId();
            UUID groupId = allocation.getGroup().getId();
            if (!seen.add(teamId)) duplicate = true;
            boolean teamEligible = eligible.contains(teamId);
            if (!teamEligible) allEligible = false;
            if (!configuration.getId().equals(allocation.getConfiguration().getId())
                    || !configuration.getId().equals(allocation.getGroup().getConfiguration().getId())
                    || !sizes.containsKey(groupId)) {
                validReferences = false;
                continue;
            }
            if (teamEligible && assignedEligible.add(teamId)) sizes.merge(groupId, 1, Integer::sum);
        }
        boolean minimum = !sizes.isEmpty() && sizes.values().stream().allMatch(n -> n >= 2);
        boolean complete = assignedEligible.containsAll(eligible);
        IntSummaryStatistics stats = sizes.values().stream().mapToInt(Integer::intValue).summaryStatistics();
        boolean balanced = !sizes.isEmpty() && stats.getMax() - stats.getMin() <= 1;
        result.setTotalGroups(sizes.size());
        result.setTotalEligibleTeams(eligible.size());
        result.setTotalAllocatedTeams(allocations.size());
        result.setTotalUnallocatedTeams(eligible.size() - assignedEligible.size());
        result.setDuplicateTeamsFound(duplicate);
        result.setAllTeamsEligible(allEligible);
        result.setMinimumGroupSizeSatisfied(minimum);
        result.setAllTeamsAllocated(complete);
        result.setBalancedGroupSizes(balanced);
        List<String> errors = result.getErrors();
        if (sizes.size() < 2) errors.add("At least two groups are required");
        if (!minimum) errors.add("Every group requires at least two eligible teams");
        if (duplicate) errors.add("Duplicate team allocations found");
        if (!allEligible) errors.add("Ineligible tournament teams found");
        if (!validReferences) errors.add("Allocation belongs to an invalid group or configuration");
        if (!complete) errors.add("All eligible teams must be allocated");
        if (configuration.getAllocationMethod() == GroupAllocationMethod.RANDOM) {
            if (configuration.getRandomSeed() == null) errors.add("Random seed is required");
            if (!balanced) errors.add("Random allocation must have balanced group sizes");
        } else if (configuration.getAllocationMethod() != GroupAllocationMethod.MANUAL
                || configuration.getRandomSeed() != null) {
            errors.add("Invalid allocation method or seed");
        }
        if (!balanced && !sizes.isEmpty()) result.getWarnings().add("Group sizes differ by more than one team");
        result.setConfigurationValid(errors.isEmpty());
        return result;
    }

    // ==========================================
    // 8. VALIDATION EXCEPTIONS
    // ==========================================
    private ResponseStatusException invalid(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }

    private ResponseStatusException conflict(String message) {
        return new ResponseStatusException(HttpStatus.CONFLICT, message);
    }
}
