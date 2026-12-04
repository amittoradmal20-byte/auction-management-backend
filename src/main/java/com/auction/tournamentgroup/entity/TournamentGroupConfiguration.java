package com.auction.tournamentgroup.entity;

import com.auction.entity.BaseEntity;
import com.auction.tournament.entity.Tournament;
import com.auction.tournamentgroup.enums.GroupAllocationMethod;
import com.auction.tournamentgroup.enums.TournamentGroupConfigurationStatus;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "tournament_group_configurations")
public class TournamentGroupConfiguration extends BaseEntity {

    // ==========================================
    // 1. TOURNAMENT RELATIONSHIP
    // ==========================================
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "tournament_id", nullable = false)
    private Tournament tournament;

    // ==========================================
    // 2. CONFIGURATION DETAILS
    // ==========================================
    @Column(name = "name", nullable = false, length = 150)
    private String name;

    @Column(name = "description", length = 500)
    private String description;

    // ==========================================
    // 3. CONFIGURATION STATUS
    // ==========================================
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private TournamentGroupConfigurationStatus status =
            TournamentGroupConfigurationStatus.DRAFT;

    // ==========================================
    // 4. ALLOCATION METHOD AND RANDOM SEED
    // ==========================================
    @Enumerated(EnumType.STRING)
    @Column(name = "allocation_method", nullable = false, length = 30)
    private GroupAllocationMethod allocationMethod = GroupAllocationMethod.MANUAL;

    @Column(name = "random_seed")
    private Long randomSeed;

    // ==========================================
    // 5. OPTIMISTIC LOCKING
    // ==========================================
    @Version
    @Column(name = "version", nullable = false)
    private Long version;

    // ==========================================
    // 6. GETTERS AND SETTERS
    // ==========================================
    public Tournament getTournament() {
        return tournament;
    }

    public void setTournament(Tournament tournament) {
        this.tournament = tournament;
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

    public TournamentGroupConfigurationStatus getStatus() {
        return status;
    }

    public void setStatus(TournamentGroupConfigurationStatus status) {
        this.status = status;
    }

    public GroupAllocationMethod getAllocationMethod() {
        return allocationMethod;
    }

    public void setAllocationMethod(GroupAllocationMethod allocationMethod) {
        this.allocationMethod = allocationMethod;
    }

    public Long getRandomSeed() {
        return randomSeed;
    }

    public void setRandomSeed(Long randomSeed) {
        this.randomSeed = randomSeed;
    }

    public Long getVersion() {
        return version;
    }
}
