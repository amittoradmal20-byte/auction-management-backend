-- =====================================================
-- V24: CREATE TOURNAMENT GROUPS
-- =====================================================

-- =====================================================
-- 1. CREATE TABLE
-- =====================================================
CREATE TABLE tournament_groups (
    id UUID PRIMARY KEY,
    configuration_id UUID NOT NULL,
    name VARCHAR(100) NOT NULL,
    description VARCHAR(500),
    display_order INTEGER NOT NULL,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP NOT NULL,

    -- 2. CONFIGURATION RELATIONSHIP
    CONSTRAINT fk_tournament_groups_configuration
        FOREIGN KEY (configuration_id)
        REFERENCES tournament_group_configurations(id)
        ON DELETE CASCADE,

    -- 3. GROUP VALIDATION
    CONSTRAINT chk_tournament_groups_name
        CHECK (name ~ '[^[:space:]]'),
    CONSTRAINT chk_tournament_groups_display_order
        CHECK (display_order > 0),

    -- 4. UNIQUE DISPLAY ORDER WITHIN CONFIGURATION
    CONSTRAINT uk_tournament_groups_display_order
        UNIQUE (configuration_id, display_order),

    -- 5. COMPOSITE KEY FOR FUTURE GROUP TEAM REFERENCES
    CONSTRAINT uk_tournament_groups_id_configuration
        UNIQUE (id, configuration_id)
);

-- =====================================================
-- 6. CASE-INSENSITIVE GROUP NAME UNIQUENESS
-- =====================================================
CREATE UNIQUE INDEX uk_tournament_groups_name
    ON tournament_groups (configuration_id, lower(btrim(name)));

-- The display-order unique index also supports configuration lookups.
-- No redundant standalone configuration_id index is required.

-- =====================================================
-- 7. DATABASE DOCUMENTATION
-- =====================================================
COMMENT ON TABLE tournament_groups IS
    'Groups belonging to a tournament group configuration';
COMMENT ON COLUMN tournament_groups.configuration_id IS
    'Parent tournament group configuration';
COMMENT ON COLUMN tournament_groups.name IS
    'Custom group name, unique within the configuration ignoring case and surrounding spaces';
COMMENT ON COLUMN tournament_groups.display_order IS
    'Positive display position, unique within the configuration';
COMMENT ON CONSTRAINT uk_tournament_groups_id_configuration ON tournament_groups IS
    'Supports composite foreign keys ensuring group membership belongs to the same configuration';

-- =====================================================
-- END OF V24 MIGRATION
-- =====================================================
