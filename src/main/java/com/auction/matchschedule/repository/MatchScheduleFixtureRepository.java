
package com.auction.matchschedule.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.auction.matchschedule.entity.MatchScheduleFixture;

@Repository
public interface MatchScheduleFixtureRepository
        extends JpaRepository<MatchScheduleFixture, UUID> {

    // ==========================================
    // 1. GENERAL FIXTURE RETRIEVAL
    // ==========================================

    // Retrieve all fixtures in match-number order
    List<MatchScheduleFixture>
            findByMatchScheduleIdOrderByMatchNumberAsc(
                    UUID matchScheduleId
    );

    // Retrieve fixtures scheduled for a particular date
    List<MatchScheduleFixture>
            findByMatchScheduleIdAndMatchDateOrderByStartTimeAsc(
                    UUID matchScheduleId,
                    LocalDate matchDate
    );

    // Retrieve fixtures belonging to a specific round
    List<MatchScheduleFixture>
            findByMatchScheduleIdAndRoundNumberOrderByMatchNumberAsc(
                    UUID matchScheduleId,
                    Integer roundNumber
    );

    // Retrieve a particular match within a schedule
    Optional<MatchScheduleFixture>
            findByMatchScheduleIdAndMatchNumber(
                    UUID matchScheduleId,
                    Integer matchNumber
    );

    // Retrieve all fixtures involving a particular team
    List<MatchScheduleFixture>
            findByMatchScheduleIdAndHomeTournamentTeamIdOrMatchScheduleIdAndAwayTournamentTeamIdOrderByMatchNumberAsc(
                    UUID homeScheduleId,
                    UUID homeTeamId,
                    UUID awayScheduleId,
                    UUID awayTeamId
    );

    // ==========================================
    // 2. FIXTURE COUNT
    // ==========================================

    long countByMatchScheduleId(
            UUID matchScheduleId
    );

    // ==========================================
    // 3. SAFE BULK FIXTURE DELETION
    // ==========================================

    // Delete all fixtures belonging to the schedule
    // using a single database-level DELETE statement.
    //
    // Used during:
    // 1. Standard schedule regeneration
    // 2. Group-based schedule regeneration
    // 3. Complete schedule deletion
    //
    // V30 defines deferred same-schedule foreign
    // keys for knockout participant dependencies.
    //
    // Bulk deletion avoids individual entity removal
    // and intermediate participant-source updates.
    //
    // The caller must own the write transaction.
    //
    // Do not automatically clear the persistence
    // context because the parent schedule and other
    // managed entities are still required by the
    // calling service.
    //
    // Callers must not reuse deleted fixture entities.

    @Modifying(
            flushAutomatically = true,
            clearAutomatically = false
    )
    @Query(
            value = """
                    DELETE FROM match_schedule_fixtures
                    WHERE match_schedule_id = :matchScheduleId
                    """,
            nativeQuery = true
    )
    void deleteByMatchScheduleId(
            @Param("matchScheduleId")
            UUID matchScheduleId
    );

    // ==========================================
    // 4. GROUP-WISE FIXTURE RETRIEVAL
    // ==========================================

    List<MatchScheduleFixture>
            findByMatchSchedule_IdAndTournamentGroup_IdOrderByMatchNumberAsc(
                    UUID matchScheduleId,
                    UUID tournamentGroupId
    );

    // ==========================================
    // 5. STAGE-WISE FIXTURE RETRIEVAL
    // ==========================================

    // Use MatchStage.name() because the entity
    // stores matchStage as String.

    List<MatchScheduleFixture>
            findByMatchSchedule_IdAndMatchStageOrderByMatchNumberAsc(
                    UUID matchScheduleId,
                    String matchStage
    );

    // Pass LEAGUE to retrieve non-league
    // (playoff) fixtures.

    List<MatchScheduleFixture>
            findByMatchSchedule_IdAndMatchStageNotOrderByMatchNumberAsc(
                    UUID matchScheduleId,
                    String matchStage
    );

    // ==========================================
    // 6. STAGE COUNTS AND EXISTENCE CHECKS
    // ==========================================

    long countByMatchSchedule_IdAndMatchStage(
            UUID matchScheduleId,
            String matchStage
    );

    boolean existsByMatchSchedule_IdAndMatchStageNot(
            UUID matchScheduleId,
            String matchStage
    );
}
