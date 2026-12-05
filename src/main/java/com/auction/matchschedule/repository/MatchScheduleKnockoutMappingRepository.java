package com.auction.matchschedule.repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.auction.matchschedule.entity.MatchScheduleKnockoutMapping;

@Repository
public interface MatchScheduleKnockoutMappingRepository
        extends JpaRepository<MatchScheduleKnockoutMapping, UUID> {

    // ==========================================
    // 1. RETRIEVE KNOCKOUT MAPPINGS
    // ==========================================

    List<MatchScheduleKnockoutMapping>
            findByKnockoutConfig_IdOrderByBracketMatchNumberAscParticipantSideAsc(
                    UUID knockoutConfigId);

    List<MatchScheduleKnockoutMapping>
            findByMatchSchedule_IdOrderByBracketMatchNumberAscParticipantSideAsc(
                    UUID matchScheduleId);

    // ==========================================
    // 2. EXISTENCE AND COUNT CHECKS
    // ==========================================

    boolean existsByKnockoutConfig_Id(UUID knockoutConfigId);

    long countByKnockoutConfig_Id(UUID knockoutConfigId);

    // ==========================================
    // 3. DELETE MAPPINGS FOR DRAFT REPLACEMENT
    // ==========================================

    // Caller must hold the tournament write lock, validate the parent
    // status and expected version, and execute within a write transaction.
    // Flush deletions before inserting replacement mappings.
    void deleteByKnockoutConfig_Id(UUID knockoutConfigId);
}
