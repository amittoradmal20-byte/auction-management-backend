-- =====================================================
-- V29: DYNAMIC KNOCKOUT QUALIFICATION SLOT MAPPINGS
-- =====================================================

-- 1. Composite keys for schedule and group ownership
ALTER TABLE match_schedule_knockout_configs
    ADD CONSTRAINT uk_knockout_config_id_schedule
        UNIQUE (id, match_schedule_id);

ALTER TABLE match_schedules
    ADD CONSTRAINT uk_match_schedule_id_group_config
        UNIQUE (id, group_configuration_id);

-- 2. Create individual first-round qualification slots
CREATE TABLE match_schedule_knockout_mappings (
    id UUID PRIMARY KEY,
    knockout_config_id UUID NOT NULL,
    match_schedule_id UUID NOT NULL,
    group_configuration_id UUID NOT NULL,
    group_id UUID NOT NULL,
    qualification_rank INTEGER NOT NULL,
    bracket_match_number INTEGER NOT NULL,
    participant_side VARCHAR(10) NOT NULL,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP NOT NULL,

    -- 3. Enforce ownership across all references
    CONSTRAINT fk_knockout_mapping_config_schedule
        FOREIGN KEY (knockout_config_id, match_schedule_id)
        REFERENCES match_schedule_knockout_configs(id, match_schedule_id)
        ON DELETE CASCADE,
    CONSTRAINT fk_knockout_mapping_schedule_group_config
        FOREIGN KEY (match_schedule_id, group_configuration_id)
        REFERENCES match_schedules(id, group_configuration_id)
        ON DELETE CASCADE,
    CONSTRAINT fk_knockout_mapping_group_config
        FOREIGN KEY (group_id, group_configuration_id)
        REFERENCES tournament_groups(id, configuration_id)
        ON DELETE RESTRICT,

    -- 4. Validate individual slot values
    CONSTRAINT chk_knockout_mapping_rank CHECK (qualification_rank > 0),
    CONSTRAINT chk_knockout_mapping_match CHECK (bracket_match_number > 0),
    CONSTRAINT chk_knockout_mapping_side CHECK (participant_side IN ('HOME', 'AWAY')),

    -- 5. Prevent duplicate qualifiers and bracket positions
    CONSTRAINT uk_knockout_mapping_qualifier
        UNIQUE (knockout_config_id, group_id, qualification_rank),
    CONSTRAINT uk_knockout_mapping_slot
        UNIQUE (knockout_config_id, bracket_match_number, participant_side)
);

-- 6. Index foreign-key lookups not covered by unique indexes
CREATE INDEX idx_knockout_mapping_schedule_config
    ON match_schedule_knockout_mappings(match_schedule_id, group_configuration_id);
CREATE INDEX idx_knockout_mapping_group_config
    ON match_schedule_knockout_mappings(group_id, group_configuration_id);

-- 7. Document application validation responsibilities
COMMENT ON TABLE match_schedule_knockout_mappings IS
    'First-round knockout qualification slots; completeness, rank limits, cross-group pairing and lifecycle enforced by application';
COMMENT ON COLUMN match_schedule_knockout_mappings.bracket_match_number IS
    'One-based match position within the first knockout round, not global fixture number';
COMMENT ON COLUMN match_schedule_knockout_mappings.qualification_rank IS
    'One-based finishing rank within the referenced tournament group';
COMMENT ON COLUMN match_schedule_knockout_mappings.participant_side IS
    'HOME or AWAY slot within the first-round bracket match';

-- END OF V29 MIGRATION
