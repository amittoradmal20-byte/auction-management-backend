package com.auction.tournamentgroup.entity;

import com.auction.entity.BaseEntity;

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
@Table(name = "tournament_groups", uniqueConstraints = {
    @UniqueConstraint(name = "uk_tournament_groups_display_order",
            columnNames = {"configuration_id", "display_order"}),
    @UniqueConstraint(name = "uk_tournament_groups_id_configuration",
            columnNames = {"id", "configuration_id"})
})
public class TournamentGroup extends BaseEntity {

    // ==========================================
    // 1. CONFIGURATION RELATIONSHIP
    // ==========================================
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "configuration_id", nullable = false)
    private TournamentGroupConfiguration configuration;

    // ==========================================
    // 2. GROUP DETAILS
    // ==========================================
    @Column(name = "name", nullable = false, length = 100)
    private String name;

    @Column(name = "description", length = 500)
    private String description;

    // ==========================================
    // 3. DISPLAY ORDER
    // ==========================================
    @Column(name = "display_order", nullable = false)
    private Integer displayOrder;

    // ==========================================
    // 4. GETTERS AND SETTERS
    // ==========================================
    public TournamentGroupConfiguration getConfiguration() {
        return configuration;
    }

    public void setConfiguration(TournamentGroupConfiguration configuration) {
        this.configuration = configuration;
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
