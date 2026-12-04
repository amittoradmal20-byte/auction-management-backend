package com.auction.tournamentgroup.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.auction.tournamentgroup.entity.TournamentGroup;

@Repository
public interface TournamentGroupRepository extends JpaRepository<TournamentGroup, UUID> {

    // ==========================================
    // 1. GROUP RETRIEVAL
    // ==========================================
    List<TournamentGroup> findByConfiguration_IdOrderByDisplayOrderAsc(UUID configurationId);

    Optional<TournamentGroup> findByIdAndConfiguration_Id(UUID id, UUID configurationId);

    long countByConfiguration_Id(UUID configurationId);

    // ==========================================
    // 2. DUPLICATE NAME VALIDATION
    // ==========================================
    @Query(value = """
            SELECT EXISTS (SELECT 1 FROM tournament_groups
                WHERE configuration_id = :configurationId
                  AND lower(btrim(name)) = lower(btrim(:name)))
            """, nativeQuery = true)
    boolean existsByNormalizedName(@Param("configurationId") UUID configurationId,
            @Param("name") String name);

    @Query(value = """
            SELECT EXISTS (SELECT 1 FROM tournament_groups
                WHERE configuration_id = :configurationId AND id <> :groupId
                  AND lower(btrim(name)) = lower(btrim(:name)))
            """, nativeQuery = true)
    boolean existsByNormalizedNameExcludingId(@Param("configurationId") UUID configurationId,
            @Param("name") String name, @Param("groupId") UUID groupId);

    // ==========================================
    // 3. DISPLAY ORDER VALIDATION
    // ==========================================
    boolean existsByConfiguration_IdAndDisplayOrder(UUID configurationId, Integer displayOrder);

    boolean existsByConfiguration_IdAndDisplayOrderAndIdNot(
            UUID configurationId, Integer displayOrder, UUID id);
}
