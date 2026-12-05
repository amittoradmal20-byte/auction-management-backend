package com.auction.matchschedule.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.auction.matchschedule.entity.MatchScheduleStageRestConfig;
import com.auction.matchschedule.enums.KnockoutRestStage;

@Repository
public interface MatchScheduleStageRestConfigRepository
        extends JpaRepository<MatchScheduleStageRestConfig, UUID> {

    // ==========================================
    // 1. RETRIEVE STAGE REST CONFIGURATIONS
    // ==========================================

    List<MatchScheduleStageRestConfig> findByMatchSchedule_Id(
            UUID matchScheduleId
    );

    Optional<MatchScheduleStageRestConfig> findByMatchSchedule_IdAndMatchStage(
            UUID matchScheduleId,
            KnockoutRestStage matchStage
    );

    // ==========================================
    // 2. EXISTENCE CHECK
    // ==========================================

    boolean existsByMatchSchedule_IdAndMatchStage(
            UUID matchScheduleId,
            KnockoutRestStage matchStage
    );

    // ==========================================
    // 3. DELETE STAGE REST CONFIGURATIONS
    // ==========================================

    // Invoke within a writable service transaction.
    // Derived delete removes matching entities, not a bulk JPQL update.
    void deleteByMatchSchedule_Id(UUID matchScheduleId);

}
