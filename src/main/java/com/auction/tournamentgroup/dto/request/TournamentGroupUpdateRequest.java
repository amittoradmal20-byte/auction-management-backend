package com.auction.tournamentgroup.dto.request;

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
public class TournamentGroupUpdateRequest {

    // ==========================================
    // 1. EXPECTED VERSION
    // ==========================================
    @NotNull
    @Min(0)
    private Long expectedVersion;

    // ==========================================
    // 2. GROUP DETAILS
    // ==========================================
    @NotBlank
    @Size(max = 100)
    private String name;

    @Size(max = 500)
    private String description;

    // ==========================================
    // 3. DISPLAY ORDER
    // ==========================================
    @NotNull
    @Min(1)
    private Integer displayOrder;

	public Long getExpectedVersion() {
		return expectedVersion;
	}

	public void setExpectedVersion(Long expectedVersion) {
		this.expectedVersion = expectedVersion;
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

	public Integer getDisplayOrder() {
		return displayOrder;
	}

	public void setDisplayOrder(Integer displayOrder) {
		this.displayOrder = displayOrder;
	}
}
