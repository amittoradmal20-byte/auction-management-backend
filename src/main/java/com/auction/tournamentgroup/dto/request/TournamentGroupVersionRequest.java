package com.auction.tournamentgroup.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Min;

import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

@Getter
@Setter
@NoArgsConstructor
public class TournamentGroupVersionRequest {

    // ==========================================
    // 1. EXPECTED VERSION
    // ==========================================
    @NotNull
    @Min(0)
    private Long expectedVersion;

	public Long getExpectedVersion() {
		return expectedVersion;
	}

	public void setExpectedVersion(Long expectedVersion) {
		this.expectedVersion = expectedVersion;
	}
}
