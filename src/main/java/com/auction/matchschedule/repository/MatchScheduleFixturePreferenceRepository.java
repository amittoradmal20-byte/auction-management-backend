package com.auction.matchschedule.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.auction.matchschedule.entity.MatchScheduleFixturePreference;

@Repository
public interface MatchScheduleFixturePreferenceRepository
        extends JpaRepository<MatchScheduleFixturePreference, UUID> {

    // =====================================================
    // 1. FIND ALL PREFERENCES BY SCHEDULE ID
    // =====================================================

    List<MatchScheduleFixturePreference>
            findByMatchSchedule_IdOrderByCreatedAtAscIdAsc(
                    UUID scheduleId
            );

    // =====================================================
    // 2. FIND PREFERENCE BY ID AND SCHEDULE ID
    // =====================================================

    Optional<MatchScheduleFixturePreference>
            findByIdAndMatchSchedule_Id(
                    UUID preferenceId,
                    UUID scheduleId
            );

    // =====================================================
    // 3. CHECK WHETHER SCHEDULE HAS PREFERENCES
    // =====================================================

    boolean existsByMatchSchedule_Id(
            UUID scheduleId
    );

    // =====================================================
    // 4. COUNT PREFERENCES BY SCHEDULE ID
    // =====================================================

    long countByMatchSchedule_Id(
            UUID scheduleId
    );

    // =====================================================
    // 5. FIND PREFERENCE BY UNORDERED TEAM PAIR
    // =====================================================

    @Query("""
            SELECT preference
            FROM MatchScheduleFixturePreference preference
            WHERE preference.matchSchedule.id = :scheduleId
              AND (
                    (
                        preference.team1.id = :team1Id
                        AND preference.team2.id = :team2Id
                    )
                    OR
                    (
                        preference.team1.id = :team2Id
                        AND preference.team2.id = :team1Id
                    )
              )
            """)
    Optional<MatchScheduleFixturePreference> findByTeamPair(
            @Param("scheduleId") UUID scheduleId,
            @Param("team1Id") UUID team1Id,
            @Param("team2Id") UUID team2Id
    );

    // =====================================================
    // 6. CHECK DUPLICATE TEAM PAIR DURING UPDATE
    // =====================================================

    @Query("""
            SELECT CASE
                WHEN COUNT(preference) > 0 THEN TRUE
                ELSE FALSE
            END
            FROM MatchScheduleFixturePreference preference
            WHERE preference.matchSchedule.id = :scheduleId
              AND preference.id <> :preferenceId
              AND (
                    (
                        preference.team1.id = :team1Id
                        AND preference.team2.id = :team2Id
                    )
                    OR
                    (
                        preference.team1.id = :team2Id
                        AND preference.team2.id = :team1Id
                    )
              )
            """)
    boolean existsDuplicateTeamPairExcludingPreference(
            @Param("scheduleId") UUID scheduleId,
            @Param("preferenceId") UUID preferenceId,
            @Param("team1Id") UUID team1Id,
            @Param("team2Id") UUID team2Id
    );

    // =====================================================
    // 7. DELETE ALL PREFERENCES BY SCHEDULE ID
    // =====================================================

    @Modifying(flushAutomatically = true)
    @Query("""
            DELETE FROM MatchScheduleFixturePreference preference
            WHERE preference.matchSchedule.id = :scheduleId
            """)
    int deleteAllByScheduleId(
            @Param("scheduleId") UUID scheduleId
    );

}