BEGIN;

SET LOCAL max_parallel_workers_per_gather = 0;  -- без параллельных планов, чтобы вывод был короче


-- на время массовой загрузки триггеры отключаются (данные генерируются заведомо корректными)
ALTER TABLE tournament_registration DISABLE TRIGGER USER;
ALTER TABLE team_affiliation        DISABLE TRIGGER USER;

INSERT INTO users (user_id, login, password_hash, email)
SELECT g, 'bulk_' || g, 'hash', 'bulk_' || g || '@example.com'
FROM generate_series(100001, 200000) g;

INSERT INTO player (player_id, name, nickname, age, user_id)
SELECT g, 'Игрок ' || g, 'bulk_' || g, 18 + g % 15, g
FROM generate_series(100001, 200000) g;

INSERT INTO team (team_id, name, tag)
SELECT g, 'Bulk Team ' || g, 'B' || g
FROM generate_series(100001, 120000) g;



-- по 5 игроков в команде, первый - капитан
INSERT INTO team_affiliation (team_affiliation_id, player_id, team_id, role, join_time, is_captain)
SELECT g, g, 100001 + (g - 100001) / 5, 'rifler', NOW() - INTERVAL '100 days', (g - 100001) % 5 = 0
FROM generate_series(100001, 200000) g;



-- 10 000 турниров: почти все завершены, 2 % запланированы, 2 % идут
INSERT INTO tournament (tournament_id, name, format, status, start_date, end_date, creator_login)
SELECT g, 'Bulk Cup ' || g, 'single_elimination',
       CASE WHEN g % 50 = 0 THEN 'planned' WHEN g % 50 = 1 THEN 'active' ELSE 'finished' END,
       CURRENT_DATE - (g % 1000), CURRENT_DATE - (g % 1000), 'organizer'
FROM generate_series(100001, 110000) g;




INSERT INTO tournament_rules (tournament_rules_id, tournament_id, max_teams, max_players_in_team, min_players_in_team, veto_type)
SELECT g, g, 16, 7, 5, 'standard_cs2'
FROM generate_series(100001, 110000) g;




-- по 8 команд на турнир
INSERT INTO tournament_registration (tournament_registration_id, tournament_id, team_id, status)
SELECT 100001 + (t - 100001) * 8 + k, t, 100001 + ((t - 100001) * 8 + k) % 20000,
       CASE WHEN t % 50 IN (0, 1) THEN 'approved' WHEN k = 0 THEN 'champion' ELSE 'eliminated' END
FROM generate_series(100001, 110000) t, generate_series(0, 7) k;




-- по 7 матчей на турнир
INSERT INTO match (match_id, tournament_id, team_a_id, team_b_id, schedule_time, stage)
SELECT 100001 + (t - 100001) * 7 + k, t,
       100001 + ((t - 100001) * 8 + k)     % 20000,
       100001 + ((t - 100001) * 8 + k + 1) % 20000,
       NOW() - INTERVAL '1 day', 'round_1'
FROM generate_series(100001, 110000) t, generate_series(0, 6) k;




-- по 7 действий вето на матч
INSERT INTO map_veto (match_id, game_map_id, team_id, action_type, side, order_number)
SELECT m.match_id, 1 + n % 9, m.team_a_id, CASE WHEN n < 6 THEN 'ban' ELSE 'pick' END, 'ct', n + 1
FROM match m, generate_series(0, 6) n
WHERE m.match_id > 100000;




-- статистика каждого игрока по двум турнирам
INSERT INTO player_stats (player_id, tournament_id, wins, loses, total_games_played)
SELECT p, 100001 + (p * 7 + k * 13) % 10000, 1, 1, 2
FROM generate_series(100001, 200000) p, generate_series(0, 1) k;

ALTER TABLE tournament_registration ENABLE TRIGGER USER;
ALTER TABLE team_affiliation        ENABLE TRIGGER USER;

ANALYZE;


-- 1. Список турниров (FR-3)
-- индекс idx_tournament_status_start_date
SELECT '1. Запланированные турниры по дате - С ИНДЕКСОМ' AS step;
EXPLAIN (ANALYZE, COSTS OFF)
SELECT tournament_id, name, start_date FROM tournament
WHERE status = 'planned' ORDER BY start_date LIMIT 20;

DROP INDEX idx_tournament_status_start_date;

SELECT '1. Запланированные турниры по дате - БЕЗ ИНДЕКСА' AS step;
EXPLAIN (ANALYZE, COSTS OFF)
SELECT tournament_id, name, start_date FROM tournament
WHERE status = 'planned' ORDER BY start_date LIMIT 20;





-- 2. Команды турнира (UC-9, FR-15)
-- индекс idx_tournament_registration_tournament_status
-- (уникальный индекс по tournament_id, team_id тоже подходит, поэтому для сравнения удаляются оба)
SELECT '2. Одобренные команды турнира - С ИНДЕКСОМ' AS step;
EXPLAIN (ANALYZE, COSTS OFF)
SELECT team_id FROM tournament_registration
WHERE tournament_id = 105001 AND status = 'approved';

DROP INDEX idx_tournament_registration_tournament_status;
DROP INDEX uq_tournament_registration_tournament_team;

SELECT '2. Одобренные команды турнира - БЕЗ ИНДЕКСА' AS step;
EXPLAIN (ANALYZE, COSTS OFF)
SELECT team_id FROM tournament_registration
WHERE tournament_id = 105001 AND status = 'approved';





-- 3. Матчи турнира (FR-3, UC-11)
-- индекс idx_match_tournament
SELECT '3. Матчи турнира - С ИНДЕКСОМ' AS step;
EXPLAIN (ANALYZE, COSTS OFF)
SELECT match_id, team_a_id, team_b_id, stage FROM match WHERE tournament_id = 105000;

DROP INDEX idx_match_tournament;

SELECT '3. Матчи турнира - БЕЗ ИНДЕКСА' AS step;
EXPLAIN (ANALYZE, COSTS OFF)
SELECT match_id, team_a_id, team_b_id, stage FROM match WHERE tournament_id = 105000;





-- 4. Состав команды (FR-5, UC-8)
-- индекс idx_team_affiliation_team
SELECT '4. Активные игроки команды - С ИНДЕКСОМ' AS step;
EXPLAIN (ANALYZE, COSTS OFF)
SELECT count(*) FROM team_affiliation WHERE team_id = 110000 AND leave_time IS NULL;

DROP INDEX idx_team_affiliation_team;

SELECT '4. Активные игроки команды - БЕЗ ИНДЕКСА' AS step;
EXPLAIN (ANALYZE, COSTS OFF)
SELECT count(*) FROM team_affiliation WHERE team_id = 110000 AND leave_time IS NULL;





-- 5. Текущая команда игрока (FR-4, UC-12)
-- индекс uq_team_affiliation_active_player (частичный: только строки с leave_time IS NULL)
-- индекс (player_id, team_id, join_time) тоже начинается с player_id; убираем его,чтобы в плане был виден именно частичный индекс
DROP INDEX uq_team_affiliation_player_team_joined;

SELECT '5. Текущая команда игрока - С ИНДЕКСОМ' AS step;
EXPLAIN (ANALYZE, COSTS OFF)
SELECT * FROM player_current_team WHERE player_id = 150000;

DROP INDEX uq_team_affiliation_active_player;

SELECT '5. Текущая команда игрока - БЕЗ ИНДЕКСА' AS step;
EXPLAIN (ANALYZE, COSTS OFF)
SELECT * FROM player_current_team WHERE player_id = 150000;





-- 6. Действия вето матча (UC-10, FR-13)
-- индекс uq_map_veto_match_order
SELECT '6. Действия вето матча - С ИНДЕКСОМ' AS step;
EXPLAIN (ANALYZE, COSTS OFF)
SELECT order_number, action_type, game_map_id FROM map_veto
WHERE match_id = 150000 ORDER BY order_number;

DROP INDEX uq_map_veto_match_order;

SELECT '6. Действия вето матча - БЕЗ ИНДЕКСА' AS step;
EXPLAIN (ANALYZE, COSTS OFF)
SELECT order_number, action_type, game_map_id FROM map_veto
WHERE match_id = 150000 ORDER BY order_number;





-- 7. Статистика игрока (UC-12, FR-17)
-- индекс uq_player_stats_player_tournament
SELECT '7. Статистика игрока - С ИНДЕКСОМ' AS step;
EXPLAIN (ANALYZE, COSTS OFF)
SELECT sum(wins) AS wins, sum(loses) AS loses FROM player_stats WHERE player_id = 150000;

DROP INDEX uq_player_stats_player_tournament;

SELECT '7. Статистика игрока - БЕЗ ИНДЕКСА' AS step;
EXPLAIN (ANALYZE, COSTS OFF)
SELECT sum(wins) AS wins, sum(loses) AS loses FROM player_stats WHERE player_id = 150000;


ROLLBACK;  -- удалённые индексы и добавленные строки возвращаются к исходному состоянию
