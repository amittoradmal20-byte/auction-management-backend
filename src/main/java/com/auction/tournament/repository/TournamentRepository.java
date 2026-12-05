package com.auction.tournament.repository;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;

import com.auction.tournament.entity.Tournament;

public interface TournamentRepository extends JpaRepository<Tournament, UUID> {

    Optional<Tournament> findByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCase(String name);
    // ==========================================
    // TOURNAMENT WRITE LOCK
    // ==========================================
    // Must be called within an active write transaction.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT t FROM Tournament t WHERE t.id = :id")
    Optional<Tournament> findByIdForUpdate(@Param("id") UUID id);

}