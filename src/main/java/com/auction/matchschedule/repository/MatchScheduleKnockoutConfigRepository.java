package com.auction.matchschedule.repository;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.auction.matchschedule.entity.MatchScheduleKnockoutConfig;

@Repository
public interface MatchScheduleKnockoutConfigRepository
        extends JpaRepository<MatchScheduleKnockoutConfig, UUID> {

    // ==========================================
    // 1. RETRIEVE KNOCKOUT CONFIGURATION
    // ==========================================

    Optional<MatchScheduleKnockoutConfig> findByMatchSchedule_Id(
            UUID matchScheduleId);

    // ==========================================
    // 2. EXISTENCE CHECK
    // ==========================================

    boolean existsByMatchSchedule_Id(UUID matchScheduleId);
}
