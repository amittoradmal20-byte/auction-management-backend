-- =====================================================
-- V28: MATCH SCHEDULE KNOCKOUT CONFIGURATION
-- =====================================================

-- 1. Create one knockout configuration per schedule
CREATE TABLE match_schedule_knockout_configs (
    id UUID PRIMARY KEY,
    match_schedule_id UUID NOT NULL,
    mapping_method VARCHAR(30) NOT NULL DEFAULT 'MANUAL',
    mapping_timing VARCHAR(30) NOT NULL DEFAULT 'AFTER_LEAGUE',
    mapping_status VARCHAR(30) NOT NULL DEFAULT 'PENDING',
    avoid_same_group_in_first_round BOOLEAN NOT NULL DEFAULT TRUE,
    random_seed BIGINT,
    version BIGINT NOT NULL DEFAULT 0,
    confirmed_by UUID,
    confirmed_at TIMESTAMP,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP NOT NULL,

    -- 2. Parent schedule and confirmation actor
    CONSTRAINT fk_knockout_config_schedule
        FOREIGN KEY (match_schedule_id)
        REFERENCES match_schedules(id) ON DELETE CASCADE,
    CONSTRAINT fk_knockout_config_confirmed_by
        FOREIGN KEY (confirmed_by)
        REFERENCES user_accounts(id) ON DELETE RESTRICT,
    CONSTRAINT uk_knockout_config_schedule UNIQUE (match_schedule_id),

    -- 3. Supported mapping options and lifecycle
    CONSTRAINT chk_knockout_config_method
        CHECK (mapping_method IN ('MANUAL', 'RANDOM')),
    CONSTRAINT chk_knockout_config_timing
        CHECK (mapping_timing IN ('BEFORE_LEAGUE', 'AFTER_LEAGUE')),
    CONSTRAINT chk_knockout_config_status
        CHECK (mapping_status IN ('PENDING', 'DRAFT', 'LOCKED')),

    -- 4. Random seed is required once a random mapping is prepared
    CONSTRAINT chk_knockout_config_seed CHECK (
        (mapping_method = 'MANUAL' AND random_seed IS NULL)
        OR (mapping_method = 'RANDOM' AND
            (mapping_status = 'PENDING' OR random_seed IS NOT NULL))
    ),

    -- 5. Confirmation metadata is mandatory only for locked mappings
    CONSTRAINT chk_knockout_config_confirmation CHECK (
        (mapping_status = 'LOCKED' AND confirmed_by IS NOT NULL
            AND confirmed_at IS NOT NULL)
        OR (mapping_status IN ('PENDING', 'DRAFT')
            AND confirmed_by IS NULL AND confirmed_at IS NULL)
    ),
    CONSTRAINT chk_knockout_config_version CHECK (version >= 0)
);

-- 6. Index confirmation actor for foreign-key lookups
-- The unique schedule constraint already indexes match_schedule_id.
CREATE INDEX idx_knockout_config_confirmed_by
    ON match_schedule_knockout_configs(confirmed_by)
    WHERE confirmed_by IS NOT NULL;

-- 7. Document lifecycle and application responsibilities
COMMENT ON TABLE match_schedule_knockout_configs IS
    'Dynamic knockout mapping settings for group-based single-elimination schedules; eligibility and lifecycle transitions enforced by the application';
COMMENT ON COLUMN match_schedule_knockout_configs.mapping_timing IS
    'Controls whether mapping is confirmed before or after the league stage';
COMMENT ON COLUMN match_schedule_knockout_configs.random_seed IS
    'Persisted seed for reproducible random mapping; may be null while pending';
COMMENT ON COLUMN match_schedule_knockout_configs.version IS
    'Optimistic locking version; application must increment on mapping changes';
COMMENT ON COLUMN match_schedule_knockout_configs.avoid_same_group_in_first_round IS
    'Requests cross-group first-round pairings where feasible';

-- End of V28 Migration
