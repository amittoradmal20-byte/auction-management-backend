-- V30: GROUP AND KNOCKOUT FIXTURE REFERENCES

-- 1. Add nullable fields for backward compatibility
ALTER TABLE match_schedule_fixtures
    ADD COLUMN tournament_group_id UUID,
    ADD COLUMN home_source_type VARCHAR(30),
    ADD COLUMN home_source_group_id UUID,
    ADD COLUMN home_source_rank INTEGER,
    ADD COLUMN home_source_match_id UUID,
    ADD COLUMN away_source_type VARCHAR(30),
    ADD COLUMN away_source_group_id UUID,
    ADD COLUMN away_source_rank INTEGER,
    ADD COLUMN away_source_match_id UUID;

-- 2. Composite key for same-schedule match dependencies
ALTER TABLE match_schedule_fixtures
    ADD CONSTRAINT uk_fixture_id_schedule UNIQUE (id, match_schedule_id);

-- 3. Group references (configuration membership validated by service)
ALTER TABLE match_schedule_fixtures
    ADD CONSTRAINT fk_fixture_tournament_group FOREIGN KEY (tournament_group_id)
        REFERENCES tournament_groups(id) ON DELETE RESTRICT,
    ADD CONSTRAINT fk_fixture_home_source_group FOREIGN KEY (home_source_group_id)
        REFERENCES tournament_groups(id) ON DELETE RESTRICT,
    ADD CONSTRAINT fk_fixture_away_source_group FOREIGN KEY (away_source_group_id)
        REFERENCES tournament_groups(id) ON DELETE RESTRICT;

-- 4. Same-schedule dependencies; deferred checks allow bulk fixture replacement
ALTER TABLE match_schedule_fixtures
    ADD CONSTRAINT fk_fixture_home_source_match FOREIGN KEY (home_source_match_id, match_schedule_id)
        REFERENCES match_schedule_fixtures(id, match_schedule_id)
        ON DELETE NO ACTION DEFERRABLE INITIALLY DEFERRED,
    ADD CONSTRAINT fk_fixture_away_source_match FOREIGN KEY (away_source_match_id, match_schedule_id)
        REFERENCES match_schedule_fixtures(id, match_schedule_id)
        ON DELETE NO ACTION DEFERRABLE INITIALLY DEFERRED;

-- 5. Validate participant source shape, including legacy and unresolved slots
ALTER TABLE match_schedule_fixtures
    ADD CONSTRAINT chk_fixture_home_source CHECK ((
        (home_source_type IS NULL AND home_source_group_id IS NULL AND home_source_rank IS NULL AND home_source_match_id IS NULL)
        OR (home_source_type = 'TOURNAMENT_TEAM' AND home_tournament_team_id IS NOT NULL
            AND home_source_group_id IS NULL AND home_source_rank IS NULL AND home_source_match_id IS NULL)
        OR (home_source_type = 'GROUP_RANK' AND home_source_group_id IS NOT NULL
            AND home_source_rank IS NOT NULL AND home_source_rank > 0 AND home_source_match_id IS NULL)
        OR (home_source_type IN ('MATCH_WINNER', 'MATCH_LOSER') AND home_source_match_id IS NOT NULL
            AND home_source_match_id <> id AND home_source_group_id IS NULL AND home_source_rank IS NULL)
        OR (home_source_type = 'OVERALL_RANK' AND home_source_rank IS NOT NULL AND home_source_rank > 0
            AND home_source_group_id IS NULL AND home_source_match_id IS NULL)
    ) IS TRUE),
    ADD CONSTRAINT chk_fixture_away_source CHECK ((
        (away_source_type IS NULL AND away_source_group_id IS NULL AND away_source_rank IS NULL AND away_source_match_id IS NULL)
        OR (away_source_type = 'TOURNAMENT_TEAM' AND away_tournament_team_id IS NOT NULL
            AND away_source_group_id IS NULL AND away_source_rank IS NULL AND away_source_match_id IS NULL)
        OR (away_source_type = 'GROUP_RANK' AND away_source_group_id IS NOT NULL
            AND away_source_rank IS NOT NULL AND away_source_rank > 0 AND away_source_match_id IS NULL)
        OR (away_source_type IN ('MATCH_WINNER', 'MATCH_LOSER') AND away_source_match_id IS NOT NULL
            AND away_source_match_id <> id AND away_source_group_id IS NULL AND away_source_rank IS NULL)
        OR (away_source_type = 'OVERALL_RANK' AND away_source_rank IS NOT NULL AND away_source_rank > 0
            AND away_source_group_id IS NULL AND away_source_match_id IS NULL)
    ) IS TRUE),
    ADD CONSTRAINT chk_fixture_group_stage CHECK (tournament_group_id IS NULL OR match_stage = 'LEAGUE');

-- 6. Index nullable references for lookups and foreign-key checks
CREATE INDEX idx_fixture_tournament_group_id ON match_schedule_fixtures(tournament_group_id) WHERE tournament_group_id IS NOT NULL;
CREATE INDEX idx_fixture_home_source_group_id ON match_schedule_fixtures(home_source_group_id) WHERE home_source_group_id IS NOT NULL;
CREATE INDEX idx_fixture_away_source_group_id ON match_schedule_fixtures(away_source_group_id) WHERE away_source_group_id IS NOT NULL;
CREATE INDEX idx_fixture_home_source_match_id ON match_schedule_fixtures(home_source_match_id) WHERE home_source_match_id IS NOT NULL;
CREATE INDEX idx_fixture_away_source_match_id ON match_schedule_fixtures(away_source_match_id) WHERE away_source_match_id IS NOT NULL;

-- 7. Document application responsibilities
COMMENT ON COLUMN match_schedule_fixtures.tournament_group_id IS
    'Group for league fixture; service validates membership in schedule configuration';
COMMENT ON COLUMN match_schedule_fixtures.home_source_type IS
    'Structured participant source; null for legacy or unresolved slots';
COMMENT ON COLUMN match_schedule_fixtures.away_source_type IS
    'Structured participant source; null for legacy or unresolved slots';
-- Service validates group ownership, rank limits, earlier-match dependencies,
-- absence of dependency cycles, and consistency with confirmed knockout mappings.
-- Existing display source fields and fixture records are retained unchanged.
-- END OF V30 MIGRATION
