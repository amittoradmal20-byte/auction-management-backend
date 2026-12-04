package com.auction.tournamentgroup.dto.request;

import java.util.UUID;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

@Getter
@Setter
@NoArgsConstructor
public class TournamentGroupConfigurationCreateRequest {

    // ==========================================
    // 1. TOURNAMENT
    // ==========================================
    @NotNull
    private UUID tournamentId;

    // ==========================================
    // 2. CONFIGURATION DETAILS
    // ==========================================
    @NotBlank
    @Size(max = 150)
    private String name;

    @Size(max = 500)
    private String description;

    // ==========================================
    // 3. INITIAL GROUP COUNT
    // ==========================================
    @NotNull
    @Min(2)
    private Integer numberOfGroups;

	public UUID getTournamentId() {
		return tournamentId;
	}

	public void setTournamentId(UUID tournamentId) {
		this.tournamentId = tournamentId;
	}

	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = name;
	}

	public String getDescription() {
		return description;
	}

	public void setDescription(String description) {
		this.description = description;
	}

	public Integer getNumberOfGroups() {
		return numberOfGroups;
	}

	public void setNumberOfGroups(Integer numberOfGroups) {
		this.numberOfGroups = numberOfGroups;
	}
}
