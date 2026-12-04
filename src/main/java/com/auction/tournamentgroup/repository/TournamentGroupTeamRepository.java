package com.auction.tournamentgroup.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.auction.tournamentgroup.entity.TournamentGroupTeam;

@Repository
public interface TournamentGroupTeamRepository extends JpaRepository<TournamentGroupTeam, UUID> {

    // ==========================================
    // 1. ALLOCATION RETRIEVAL
    // ==========================================
    List<TournamentGroupTeam> findByConfiguration_IdOrderByGroup_DisplayOrderAscDisplayOrderAsc(
            UUID configurationId);

    List<TournamentGroupTeam> findByGroup_IdAndConfiguration_IdOrderByDisplayOrderAsc(
            UUID groupId, UUID configurationId);

    Optional<TournamentGroupTeam> findByConfiguration_IdAndTournamentTeam_Id(
            UUID configurationId, UUID tournamentTeamId);

    // ==========================================
    // 2. ALLOCATION COUNTS
    // ==========================================
    long countByConfiguration_Id(UUID configurationId);

    long countByGroup_IdAndConfiguration_Id(UUID groupId, UUID configurationId);

    // ==========================================
    // 3. DUPLICATE ALLOCATION VALIDATION
    // ==========================================
    boolean existsByConfiguration_IdAndTournamentTeam_Id(UUID configurationId, UUID tournamentTeamId);

    boolean existsByGroup_IdAndDisplayOrder(UUID groupId, Integer displayOrder);

    boolean existsByGroup_IdAndDisplayOrderAndIdNot(UUID groupId, Integer displayOrder, UUID id);
}
