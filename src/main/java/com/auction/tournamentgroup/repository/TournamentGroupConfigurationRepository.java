package com.auction.tournamentgroup.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.auction.tournamentgroup.entity.TournamentGroupConfiguration;
import com.auction.tournamentgroup.enums.TournamentGroupConfigurationStatus;

@Repository
public interface TournamentGroupConfigurationRepository
        extends JpaRepository<TournamentGroupConfiguration, UUID> {

    // ==========================================
    // 1. CONFIGURATION RETRIEVAL
    // ==========================================
    List<TournamentGroupConfiguration> findByTournament_IdOrderByCreatedAtDescIdAsc(UUID tournamentId);

    List<TournamentGroupConfiguration> findByTournament_IdAndStatusOrderByCreatedAtDescIdAsc(
            UUID tournamentId, TournamentGroupConfigurationStatus status);

    // ==========================================
    // 2. DUPLICATE NAME VALIDATION
    // ==========================================
    @Query(value = """
            SELECT EXISTS (SELECT 1 FROM tournament_group_configurations
                WHERE tournament_id = :tournamentId
                  AND lower(btrim(name)) = lower(btrim(:name)))
            """, nativeQuery = true)
    boolean existsByNormalizedName(@Param("tournamentId") UUID tournamentId,
            @Param("name") String name);

    @Query(value = """
            SELECT EXISTS (SELECT 1 FROM tournament_group_configurations
                WHERE tournament_id = :tournamentId AND id <> :configurationId
                  AND lower(btrim(name)) = lower(btrim(:name)))
            """, nativeQuery = true)
    boolean existsByNormalizedNameExcludingId(@Param("tournamentId") UUID tournamentId,
            @Param("name") String name, @Param("configurationId") UUID configurationId);
    // ==========================================
    // 3. LOCKED CONFIGURATION CHECK
    // ==========================================
    boolean existsByTournament_IdAndStatus(
            UUID tournamentId, TournamentGroupConfigurationStatus status);
    // ==========================================
    // 4. TOURNAMENT ID LOOKUP FOR WRITE LOCKING
    // ==========================================
    @Query("SELECT c.tournament.id FROM TournamentGroupConfiguration c WHERE c.id = :configurationId")
    Optional<UUID> findTournamentIdByConfigurationId(
            @Param("configurationId") UUID configurationId);
}
