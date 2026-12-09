-- =====================================================
-- V31: CREATE MATCH SCHEDULE FIXTURE PREFERENCES
-- =====================================================

-- =====================================================
-- 1. CREATE FIXTURE PREFERENCES TABLE
-- =====================================================

CREATE TABLE match_schedule_fixture_preferences (

    id UUID PRIMARY KEY,

    match_schedule_id UUID NOT NULL,

    team1_id UUID NOT NULL,

    team2_id UUID NOT NULL,

    preference_type VARCHAR(30) NOT NULL,

    minimum_position INTEGER NOT NULL,

    maximum_position INTEGER NOT NULL,

    mandatory BOOLEAN NOT NULL DEFAULT TRUE,

    created_at TIMESTAMP NOT NULL,

    updated_at TIMESTAMP NOT NULL,

    -- =================================================
    -- 2. FOREIGN KEY CONSTRAINTS
    -- =================================================

    CONSTRAINT fk_fixture_pref_schedule
        FOREIGN KEY (match_schedule_id)
        REFERENCES match_schedules(id)
        ON DELETE CASCADE,

    CONSTRAINT fk_fixture_pref_team1
        FOREIGN KEY (team1_id)
        REFERENCES tournament_teams(id)
        ON DELETE RESTRICT,

    CONSTRAINT fk_fixture_pref_team2
        FOREIGN KEY (team2_id)
        REFERENCES tournament_teams(id)
        ON DELETE RESTRICT,

    -- =================================================
    -- 3. VALIDATE TEAM IDENTIFICATION
    -- =================================================

    CONSTRAINT chk_fixture_pref_distinct_teams
        CHECK (team1_id <> team2_id),

    -- =================================================
    -- 4. VALIDATE PREFERENCE TYPE
    -- =================================================

    CONSTRAINT chk_fixture_pref_type
        CHECK (
            preference_type IN (
                'EXACT_MATCH_POSITION',
                'MATCH_POSITION_RANGE'
            )
        ),

    -- =================================================
    -- 5. VALIDATE MATCH POSITION RANGE
    -- =================================================

    CONSTRAINT chk_fixture_pref_min_position
        CHECK (minimum_position >= 1),

    CONSTRAINT chk_fixture_pref_max_position
        CHECK (maximum_position >= minimum_position),

    -- =================================================
    -- 6. VALIDATE EXACT MATCH POSITION
    -- =================================================

    CONSTRAINT chk_fixture_pref_exact_position
        CHECK (
            preference_type <> 'EXACT_MATCH_POSITION'
            OR minimum_position = maximum_position
        )

);

-- =====================================================
-- 7. PREVENT DUPLICATE UNORDERED TEAM PAIRS
-- =====================================================

CREATE UNIQUE INDEX uk_fixture_pref_schedule_pair
    ON match_schedule_fixture_preferences (
        match_schedule_id,
        LEAST(team1_id, team2_id),
        GREATEST(team1_id, team2_id)
    );

-- =====================================================
-- 8. CREATE FOREIGN KEY LOOKUP INDEXES
-- =====================================================

CREATE INDEX idx_fixture_pref_team1
    ON match_schedule_fixture_preferences(team1_id);

CREATE INDEX idx_fixture_pref_team2
    ON match_schedule_fixture_preferences(team2_id);

-- The unique index already starts with match_schedule_id.
-- A separate schedule lookup index is not required.

-- =====================================================
-- 9. DATABASE DOCUMENTATION
-- =====================================================

COMMENT ON TABLE match_schedule_fixture_preferences
    IS 'Optional schedule-specific league fixture position preferences';

COMMENT ON COLUMN match_schedule_fixture_preferences.team1_id
    IS 'First tournament team participating in the preferred fixture';

COMMENT ON COLUMN match_schedule_fixture_preferences.team2_id
    IS 'Second tournament team participating in the preferred fixture';

COMMENT ON COLUMN match_schedule_fixture_preferences.preference_type
    IS 'Exact match position or inclusive match position range';

COMMENT ON COLUMN match_schedule_fixture_preferences.minimum_position
    IS 'Minimum permitted one-based league match position';

COMMENT ON COLUMN match_schedule_fixture_preferences.maximum_position
    IS 'Maximum permitted one-based league match position';

COMMENT ON COLUMN match_schedule_fixture_preferences.mandatory
    IS 'True requires satisfaction; false represents a best-effort preference';

-- =====================================================
-- 10. APPLICATION VALIDATION RESPONSIBILITIES
-- =====================================================

-- The application must validate:
--
-- 1. Schedule supports group-based league scheduling.
-- 2. Both teams belong to the schedule tournament.
-- 3. Both teams belong to the same configured group.
-- 4. Positions do not exceed total league matches.
-- 5. Mandatory preferences do not conflict.
-- 6. Schedule lifecycle permits preference modification.
-- 7. Final fixtures satisfy mandatory preferences.
--
-- These rules require access to related configuration
-- and scheduling engine results.

-- =====================================================
-- END OF V31 MIGRATION
-- =====================================================