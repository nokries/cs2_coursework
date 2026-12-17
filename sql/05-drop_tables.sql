DROP VIEW  IF EXISTS player_current_team;

DROP TABLE IF EXISTS veto_session       CASCADE;
DROP TABLE IF EXISTS player_stats       CASCADE;
DROP TABLE IF EXISTS map_veto           CASCADE;
DROP TABLE IF EXISTS game_map           CASCADE;
DROP TABLE IF EXISTS match_result       CASCADE;
DROP TABLE IF EXISTS match              CASCADE;
DROP TABLE IF EXISTS tournament_registration CASCADE;
DROP TABLE IF EXISTS tournament_rules   CASCADE;
DROP TABLE IF EXISTS tournament         CASCADE;
DROP TABLE IF EXISTS team_request       CASCADE;
DROP TABLE IF EXISTS team_affiliation   CASCADE;
DROP TABLE IF EXISTS team               CASCADE;
DROP TABLE IF EXISTS player             CASCADE;
DROP TABLE IF EXISTS users              CASCADE;

-- функции не удаляются вместе с таблицами, поэтому удаляются явно
DROP FUNCTION IF EXISTS withdraw_team_from_tournament(BIGINT, BIGINT);
DROP FUNCTION IF EXISTS trg_forbid_organizer_in_team();
DROP FUNCTION IF EXISTS trg_forbid_player_creating_tournament();
DROP FUNCTION IF EXISTS register_team_for_tournament(BIGINT, BIGINT);
DROP FUNCTION IF EXISTS trg_validate_tournament_registration();
DROP FUNCTION IF EXISTS trg_update_player_stats_on_match_result();
DROP FUNCTION IF EXISTS trg_validate_team_affiliation_time();
DROP FUNCTION IF EXISTS trg_validate_team_roster_change();
DROP FUNCTION IF EXISTS trg_validate_match_result();
DROP FUNCTION IF EXISTS generate_tournament_bracket(BIGINT);
DROP FUNCTION IF EXISTS get_remaining_teams(BIGINT);
DROP FUNCTION IF EXISTS get_next_opponent(BIGINT, BIGINT);
DROP FUNCTION IF EXISTS eliminate_loser_team(BIGINT, BIGINT);
DROP FUNCTION IF EXISTS complete_tournament_if_needed(BIGINT);
DROP FUNCTION IF EXISTS create_next_match_if_possible(BIGINT, BIGINT);