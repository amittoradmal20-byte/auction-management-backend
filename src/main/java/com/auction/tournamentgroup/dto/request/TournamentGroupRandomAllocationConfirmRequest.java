package com.auction.tournamentgroup.dto.request;

import java.util.List;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Min;

import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

@Getter
@Setter
@NoArgsConstructor
public class TournamentGroupRandomAllocationConfirmRequest {

    // ==========================================
    // 1. EXPECTED VERSION
    // ==========================================
    @NotNull
    @Min(0)
    private Long expectedVersion;

    // ==========================================
    // 2. PREVIEW RANDOM SEED
    // ==========================================
    @NotNull
    private Long randomSeed;

    // ==========================================
    // 3. PREVIEW ALLOCATION
    // ==========================================
    @NotNull
    private List<@NotNull @Valid TournamentGroupAllocationItemRequest> groups;

	public Long getExpectedVersion() {
		return expectedVersion;
	}

	public void setExpectedVersion(Long expectedVersion) {
		this.expectedVersion = expectedVersion;
	}

	public Long getRandomSeed() {
		return randomSeed;
	}

	public void setRandomSeed(Long randomSeed) {
		this.randomSeed = randomSeed;
	}

	public List<TournamentGroupAllocationItemRequest> getGroups() {
		return groups;
	}

	public void setGroups(List<TournamentGroupAllocationItemRequest> groups) {
		this.groups = groups;
	}
}
