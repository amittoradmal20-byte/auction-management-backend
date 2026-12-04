-- =====================================================
-- V23: TOURNAMENT GROUP CONFIGURATIONS
-- =====================================================

-- =====================================================
-- 1. CREATE TOURNAMENT GROUP CONFIGURATIONS TABLE
-- =====================================================

CREATE TABLE tournament_group_configurations (
    id UUID PRIMARY KEY,
    tournament_id UUID NOT NULL,
    name VARCHAR(150) NOT NULL,
    description VARCHAR(500),
    status VARCHAR(30) NOT NULL DEFAULT 'DRAFT',
    allocation_method VARCHAR(30) NOT NULL DEFAULT 'MANUAL',
    random_seed BIGINT,
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP NOT NULL,

    CONSTRAINT fk_tournament_group_config_tournament
        FOREIGN KEY (tournament_id)
        REFERENCES tournaments(id) ON DELETE RESTRICT,

    CONSTRAINT chk_tournament_group_config_name
        CHECK (name ~ '[^[:space:]]'),

    CONSTRAINT chk_tournament_group_config_status
        CHECK (status IN ('DRAFT', 'READY', 'LOCKED')),

    CONSTRAINT chk_tournament_group_config_allocation
        CHECK (allocation_method IN ('MANUAL', 'RANDOM')),

    CONSTRAINT chk_tournament_group_config_seed
        CHECK (
            (allocation_method = 'MANUAL' AND random_seed IS NULL)
            OR (allocation_method = 'RANDOM' AND random_seed IS NOT NULL)
        ),

    CONSTRAINT chk_tournament_group_config_version
        CHECK (version >= 0)
);

-- =====================================================
-- 2. ENFORCE UNIQUE CONFIGURATION NAME PER TOURNAMENT
-- =====================================================

CREATE UNIQUE INDEX uk_tournament_group_config_name
    ON tournament_group_configurations (tournament_id, LOWER(BTRIM(name)));

-- =====================================================
-- 3. CREATE LOOKUP INDEX
-- =====================================================

CREATE INDEX idx_tournament_group_config_status
    ON tournament_group_configurations (tournament_id, status);

-- =====================================================
-- 4. DOCUMENT TABLE AND CONFIGURATION FIELDS
-- =====================================================

COMMENT ON TABLE tournament_group_configurations
    IS 'Named team group configurations belonging to a tournament';

COMMENT ON COLUMN tournament_group_configurations.status
    IS 'Configuration lifecycle: DRAFT, READY or LOCKED';

COMMENT ON COLUMN tournament_group_configurations.allocation_method
    IS 'Method used for the persisted allocation: MANUAL or RANDOM';

COMMENT ON COLUMN tournament_group_configurations.random_seed
    IS 'Seed of the confirmed random allocation; null for manual allocation';

COMMENT ON COLUMN tournament_group_configurations.version
    IS 'Optimistic locking version managed by the application';

-- =====================================================
-- END OF V23 MIGRATION
-- =====================================================
