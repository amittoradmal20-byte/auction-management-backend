-- =====================================================
-- V27: MATCH SCHEDULE STAGE REST CONFIGURATION
-- =====================================================

-- 1. Create stage-specific rest configuration table
CREATE TABLE match_schedule_stage_rest_configs (
    id UUID PRIMARY KEY,
    match_schedule_id UUID NOT NULL,
    match_stage VARCHAR(50) NOT NULL,
    minimum_rest_minutes INTEGER NOT NULL,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP NOT NULL,

    -- 2. Parent schedule relationship
    CONSTRAINT fk_stage_rest_config_schedule
        FOREIGN KEY (match_schedule_id)
        REFERENCES match_schedules(id)
        ON DELETE CASCADE,

    -- 3. One rest rule per schedule and stage
    CONSTRAINT uk_stage_rest_config_schedule_stage
        UNIQUE (match_schedule_id, match_stage),

    -- 4. Validate supported knockout stages
    -- SEMIFINAL applies to both SEMIFINAL_1 and SEMIFINAL_2.
    CONSTRAINT chk_stage_rest_config_stage
        CHECK (match_stage IN (
            'ROUND_OF_32', 'ROUND_OF_16', 'QUARTERFINAL',
            'SEMIFINAL', 'QUALIFIER_1', 'ELIMINATOR',
            'QUALIFIER_2', 'FINAL'
        )),

    -- 5. Validate non-negative rest duration
    CONSTRAINT chk_stage_rest_config_minutes
        CHECK (minimum_rest_minutes >= 0)
);

-- 6. Index strategy
-- The primary key and unique (match_schedule_id, match_stage)
-- constraints create indexes automatically. No duplicate index is needed.

-- 7. Database documentation
COMMENT ON TABLE match_schedule_stage_rest_configs
    IS 'Optional minimum team rest rules before knockout stages of a match schedule';
COMMENT ON COLUMN match_schedule_stage_rest_configs.match_stage
    IS 'Canonical target knockout stage; SEMIFINAL covers both numbered semifinals';
COMMENT ON COLUMN match_schedule_stage_rest_configs.minimum_rest_minutes
    IS 'Minimum team rest in minutes before the target stage; applied by the scheduling engine when enabled';

-- =====================================================
-- End of V27 Migration
-- =====================================================
