-- =====================================================
-- V26: GROUP BASED MATCH SCHEDULE CONFIGURATION
-- =====================================================

-- 1. Add backward-compatible configuration columns
ALTER TABLE match_schedules
    ADD COLUMN competition_format VARCHAR(30) NOT NULL DEFAULT 'STANDARD_LEAGUE',
    ADD COLUMN group_configuration_id UUID,
    ADD COLUMN group_configuration_version BIGINT,
    ADD COLUMN qualification_method VARCHAR(30),
    ADD COLUMN qualifiers_per_group INTEGER,
    ADD COLUMN stage_specific_rest_enabled BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN league_to_knockout_gap_minutes INTEGER;

-- 2. Enforce same-tournament configuration references
ALTER TABLE tournament_group_configurations
    ADD CONSTRAINT uk_group_config_id_tournament UNIQUE (id, tournament_id);

ALTER TABLE match_schedules
    ADD CONSTRAINT fk_match_schedules_group_config
        FOREIGN KEY (group_configuration_id, tournament_id)
        REFERENCES tournament_group_configurations(id, tournament_id)
        ON DELETE RESTRICT;

-- 3. Validate competition format and configuration reference
ALTER TABLE match_schedules
    ADD CONSTRAINT chk_match_schedules_competition_format
        CHECK (competition_format IN ('STANDARD_LEAGUE', 'GROUP_BASED_LEAGUE')),
    ADD CONSTRAINT chk_match_schedules_group_config
        CHECK (
            (competition_format = 'STANDARD_LEAGUE'
                AND group_configuration_id IS NULL
                AND group_configuration_version IS NULL)
            OR
            (competition_format = 'GROUP_BASED_LEAGUE'
                AND group_configuration_id IS NOT NULL
                AND group_configuration_version IS NOT NULL
                AND group_configuration_version >= 0
                AND league_format = 'SINGLE_ROUND_ROBIN')
        );

-- 4. Replace V21 playoff constraint without editing V21
ALTER TABLE match_schedules
    DROP CONSTRAINT chk_match_schedules_playoff_configuration,
    ADD CONSTRAINT chk_match_schedules_playoff_configuration
        CHECK (
            (playoff_format = 'NONE' AND qualifying_team_count = 0)
            OR (competition_format = 'STANDARD_LEAGUE' AND (
                (playoff_format = 'TOP_2_FINAL' AND qualifying_team_count = 2)
                OR (playoff_format = 'TOP_3_PLAYOFF' AND qualifying_team_count = 3)
                OR (playoff_format = 'TOP_4_SEMIFINAL' AND qualifying_team_count = 4)
                OR (playoff_format = 'TOP_4_PLAYOFF' AND qualifying_team_count = 4)
            ))
            OR (competition_format = 'GROUP_BASED_LEAGUE'
                AND playoff_format = 'SINGLE_ELIMINATION'
                AND qualifying_team_count IN (2, 4, 8, 16, 32))
        );

-- 5. Validate group qualification settings
ALTER TABLE match_schedules
    ADD CONSTRAINT chk_match_schedules_group_qualification
        CHECK (
            ((competition_format = 'STANDARD_LEAGUE' OR playoff_format = 'NONE')
                AND qualification_method IS NULL AND qualifiers_per_group IS NULL)
            OR (competition_format = 'GROUP_BASED_LEAGUE'
                AND playoff_format = 'SINGLE_ELIMINATION'
                AND qualification_method IS NOT NULL
                AND qualification_method = 'FIXED_PER_GROUP'
                AND qualifiers_per_group IS NOT NULL
                AND qualifiers_per_group > 0
                AND qualifiers_per_group <= qualifying_team_count / 2
                AND MOD(qualifying_team_count, NULLIF(qualifiers_per_group, 0)) = 0)
        );

-- 6. Validate optional league-to-knockout rest
ALTER TABLE match_schedules
    ADD CONSTRAINT chk_match_schedules_knockout_gap
        CHECK (league_to_knockout_gap_minutes IS NULL OR (
            stage_specific_rest_enabled
            AND playoff_format <> 'NONE'
            AND league_to_knockout_gap_minutes >= 0
        ));

-- 7. Index group configuration references
CREATE INDEX idx_match_schedules_group_config
    ON match_schedules(group_configuration_id)
    WHERE group_configuration_id IS NOT NULL;

-- 8. Document new fields
COMMENT ON COLUMN match_schedules.competition_format IS 'STANDARD_LEAGUE or GROUP_BASED_LEAGUE';
COMMENT ON COLUMN match_schedules.group_configuration_id IS 'Group configuration belonging to the same tournament';
COMMENT ON COLUMN match_schedules.group_configuration_version IS 'Version of the locked group configuration captured by the application';
COMMENT ON COLUMN match_schedules.qualification_method IS 'FIXED_PER_GROUP for group knockout schedules; otherwise null';
COMMENT ON COLUMN match_schedules.qualifiers_per_group IS 'Number of qualifying teams per group; null when not applicable';
COMMENT ON COLUMN match_schedules.stage_specific_rest_enabled IS 'Enables optional stage-specific rest rules';
COMMENT ON COLUMN match_schedules.league_to_knockout_gap_minutes IS 'Optional minimum gap from league completion to knockout start';
COMMENT ON CONSTRAINT chk_match_schedules_playoff_configuration ON match_schedules IS 'Valid playoff formats and qualifier counts by competition format';

-- END OF V26 MIGRATION
