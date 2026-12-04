package com.auction.tournamentgroup.dto.request;

import java.util.UUID;
import java.util.List;
import jakarta.validation.constraints.NotNull;

import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

@Getter
@Setter
@NoArgsConstructor
public class TournamentGroupAllocationItemRequest {

    // ==========================================
    // 1. GROUP IDENTIFIER
    // ==========================================
    @NotNull
    private UUID groupId;

    // ==========================================
    // 2. ORDERED TOURNAMENT TEAM IDENTIFIERS
    // ==========================================
    @NotNull
    private List<@NotNull UUID> tournamentTeamIds;

	public UUID getGroupId() {
		return groupId;
	}

	public void setGroupId(UUID groupId) {
		this.groupId = groupId;
	}

	public List<UUID> getTournamentTeamIds() {
		return tournamentTeamIds;
	}

	public void setTournamentTeamIds(List<UUID> tournamentTeamIds) {
		this.tournamentTeamIds = tournamentTeamIds;
	}
}
