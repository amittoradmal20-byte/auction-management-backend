package com.auction.tournamentgroup.entity;

import com.auction.entity.BaseEntity;
import com.auction.tournamentteam.entity.TournamentTeam;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "tournament_group_teams", uniqueConstraints = {
    @UniqueConstraint(name = "uk_tournament_group_teams_config_team",
            columnNames = {"configuration_id", "tournament_team_id"}),
    @UniqueConstraint(name = "uk_tournament_group_teams_group_order",
            columnNames = {"group_id", "display_order"})
})
public class TournamentGroupTeam extends BaseEntity {

    // ==========================================
    // 1. CONFIGURATION RELATIONSHIP
    // ==========================================
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "configuration_id", nullable = false)
    private TournamentGroupConfiguration configuration;

    // ==========================================
    // 2. GROUP RELATIONSHIP
    // ==========================================
    // Flyway V25 enforces the composite foreign key
    // (group_id, configuration_id) -> tournament_groups(id, configuration_id).
    // Each column has one writable JPA mapping; the service must keep them consistent.
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "group_id", nullable = false)
    private TournamentGroup group;

    // ==========================================
    // 3. TOURNAMENT TEAM RELATIONSHIP
    // ==========================================
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "tournament_team_id", nullable = false)
    private TournamentTeam tournamentTeam;

    // ==========================================
    // 4. DISPLAY ORDER
    // ==========================================
    @Column(name = "display_order", nullable = false)
    private Integer displayOrder;

    // ==========================================
    // 5. GETTERS AND SETTERS
    // ==========================================
    public TournamentGroupConfiguration getConfiguration() {
        return configuration;
    }

    public void setConfiguration(TournamentGroupConfiguration configuration) {
        this.configuration = configuration;
    }

    public TournamentGroup getGroup() {
        return group;
    }

    public void setGroup(TournamentGroup group) {
        this.group = group;
    }

    public TournamentTeam getTournamentTeam() {
        return tournamentTeam;
    }

    public void setTournamentTeam(TournamentTeam tournamentTeam) {
        this.tournamentTeam = tournamentTeam;
    }

    public Integer getDisplayOrder() {
        return displayOrder;
    }

    public void setDisplayOrder(Integer displayOrder) {
        this.displayOrder = displayOrder;
    }
}
