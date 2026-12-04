-- =====================================================
-- V25: CREATE TOURNAMENT GROUP TEAMS
-- =====================================================

-- 1. CREATE TABLE
CREATE TABLE tournament_group_teams (
    id UUID PRIMARY KEY,
    configuration_id UUID NOT NULL,
    group_id UUID NOT NULL,
    tournament_team_id UUID NOT NULL,
    display_order INTEGER NOT NULL,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP NOT NULL,

    -- 2. GROUP AND CONFIGURATION CONSISTENCY
    CONSTRAINT fk_tournament_group_teams_group_config
        FOREIGN KEY (group_id, configuration_id)
        REFERENCES tournament_groups(id, configuration_id)
        ON DELETE CASCADE,

    -- 3. TOURNAMENT TEAM RELATIONSHIP
    CONSTRAINT fk_tournament_group_teams_team
        FOREIGN KEY (tournament_team_id)
        REFERENCES tournament_teams(id)
        ON DELETE RESTRICT,

    -- 4. ALLOCATION VALIDATION
    CONSTRAINT chk_tournament_group_teams_order
        CHECK (display_order > 0),
    CONSTRAINT uk_tournament_group_teams_config_team
        UNIQUE (configuration_id, tournament_team_id),
    CONSTRAINT uk_tournament_group_teams_group_order
        UNIQUE (group_id, display_order)
);

-- 5. LOOKUP INDEX
-- Existing unique indexes support configuration and group lookups.
CREATE INDEX idx_tournament_group_teams_team
    ON tournament_group_teams(tournament_team_id);

-- 6. DATABASE DOCUMENTATION
COMMENT ON TABLE tournament_group_teams IS
    'Tournament team allocations within a group configuration';
COMMENT ON COLUMN tournament_group_teams.configuration_id IS
    'Configuration of the referenced group, enforced by composite foreign key';
COMMENT ON COLUMN tournament_group_teams.tournament_team_id IS
    'Tournament-specific team; service must validate tournament ownership and active status';
COMMENT ON COLUMN tournament_group_teams.display_order IS
    'Positive display position unique within the group';
COMMENT ON CONSTRAINT uk_tournament_group_teams_config_team ON tournament_group_teams IS
    'Prevents allocating the same tournament team more than once per configuration';

-- 7. SERVICE-LEVEL RULES
-- Validate that the team and configuration belong to the same tournament.
-- Permit allocation changes only in DRAFT configurations.
-- Validate eligibility, minimum group size and complete allocation before READY.
-- Increment the parent configuration version on allocation changes.

-- END OF V25 MIGRATION
