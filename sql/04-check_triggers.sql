-- 1. Таблицы и количество строк
SELECT '1. Таблицы и количество строк' AS step;
SELECT 'users' AS tbl, count(*) FROM users
UNION ALL SELECT 'player', count(*) FROM player
UNION ALL SELECT 'team', count(*) FROM team
UNION ALL SELECT 'team_affiliation', count(*) FROM team_affiliation
UNION ALL SELECT 'game_map', count(*) FROM game_map
UNION ALL SELECT 'tournament', count(*) FROM tournament
UNION ALL SELECT 'tournament_registration', count(*) FROM tournament_registration;



-- 2. Турнир создан пользователем-организатором (не игроком)
SELECT '2. Турнир создан пользователем-организатором (не игроком)' AS step;
SELECT t.name, t.status, t.creator_login, p.player_id AS creator_player_profile
FROM tournament t JOIN users u ON u.login = t.creator_login
LEFT JOIN player p ON p.user_id = u.user_id;



-- 3. Заявки команд 3 и 4 через функцию (UC-8)
SELECT '3. Заявки команд 3 и 4 через функцию (UC-8)' AS step;
SELECT register_team_for_tournament(1, 3) AS registration_id;
SELECT register_team_for_tournament(1, 4) AS registration_id;



-- 4. ОЖИДАЕТСЯ ОШИБКА: повторная заявка
SELECT '4. ОЖИДАЕТСЯ ОШИБКА: повторная заявка' AS step;
DO $$ BEGIN
  PERFORM register_team_for_tournament(1, 4);
EXCEPTION WHEN OTHERS THEN RAISE NOTICE 'Ожидаемая ошибка: %', SQLERRM;
END $$;



-- 5. ОЖИДАЕТСЯ ОШИБКА ТРИГГЕРА: в команде 2 игрока, а нужно минимум 5
SELECT '5. ОЖИДАЕТСЯ ОШИБКА ТРИГГЕРА: в команде 2 игрока, а нужно минимум 5' AS step;
INSERT INTO users (login, password_hash, email) VALUES ('test1', 'hash', 'test1@example.com'), ('test2', 'hash', 'test2@example.com');
INSERT INTO player (name, nickname, age, user_id)
SELECT 'Тест ' || u.login, u.login, 20, u.user_id FROM users u WHERE u.login IN ('test1', 'test2');
INSERT INTO team (name, tag) VALUES ('Tiny Team', 'TT');
INSERT INTO team_affiliation (player_id, team_id, is_captain)
SELECT p.player_id, (SELECT team_id FROM team WHERE tag = 'TT'), p.nickname = 'test1'
FROM player p WHERE p.nickname IN ('test1', 'test2');
DO $$ BEGIN
  INSERT INTO tournament_registration (tournament_id, team_id, status)
VALUES (1, (SELECT team_id FROM team WHERE tag = 'TT'), 'applied');
EXCEPTION WHEN OTHERS THEN RAISE NOTICE 'Ожидаемая ошибка: %', SQLERRM;
END $$;



-- 5а. ОЖИДАЕТСЯ ОШИБКА ТРИГГЕРА: после заявки на запланированный турнир из состава нельзя уйти ниже минимума
SELECT '5а. ОЖИДАЕТСЯ ОШИБКА ТРИГГЕРА: выход игрока нарушает требования турнира, куда подана заявка' AS step;
DO $$ BEGIN
  UPDATE team_affiliation SET leave_time = NOW()
  WHERE leave_time IS NULL AND player_id = (SELECT player_id FROM player WHERE nickname = 'Pike');
EXCEPTION WHEN OTHERS THEN RAISE NOTICE 'Ожидаемая ошибка: %', SQLERRM;
END $$;



-- 5б. ОЖИДАЕТСЯ ОШИБКА ТРИГГЕРА: в команде не больше пяти игроков, запасных нет
SELECT '5б. ОЖИДАЕТСЯ ОШИБКА ТРИГГЕРА: шестой игрок в команде' AS step;
DO $$ BEGIN
  INSERT INTO team_affiliation (player_id, team_id)
  VALUES ((SELECT player_id FROM player WHERE nickname = 'Lone'), 3);
EXCEPTION WHEN OTHERS THEN RAISE NOTICE 'Ожидаемая ошибка: %', SQLERRM;
END $$;



-- 6. ОЖИДАЕТСЯ ОШИБКА FK: турнир от несуществующего пользователя
SELECT '6. ОЖИДАЕТСЯ ОШИБКА FK: турнир от несуществующего пользователя' AS step;
DO $$ BEGIN
  INSERT INTO tournament (name, format, status, start_date, creator_login)
VALUES ('Bad Cup', 'single_elimination', 'planned', CURRENT_DATE, 'nobody');
EXCEPTION WHEN OTHERS THEN RAISE NOTICE 'Ожидаемая ошибка: %', SQLERRM;
END $$;




-- 7. ОЖИДАЕТСЯ ОШИБКА CHECK: неизвестный статус турнира
SELECT '7. ОЖИДАЕТСЯ ОШИБКА CHECK: неизвестный статус турнира' AS step;
DO $$ BEGIN
  INSERT INTO tournament (name, format, status, start_date, creator_login)
VALUES ('Bad Cup', 'single_elimination', 'cancelled', CURRENT_DATE, 'organizer');
EXCEPTION WHEN OTHERS THEN RAISE NOTICE 'Ожидаемая ошибка: %', SQLERRM;
END $$;




-- 8. Запуск турнира: генерация сетки (UC-9)
SELECT '8. Запуск турнира: генерация сетки (UC-9)' AS step;
SELECT generate_tournament_bracket(1) AS matches_created;
SELECT status FROM tournament WHERE tournament_id = 1;
SELECT match_id, stage, team_a_id, team_b_id FROM match WHERE tournament_id = 1 ORDER BY match_id;




-- 9. ОЖИДАЕТСЯ ОШИБКА: повторная генерация сетки
SELECT '9. ОЖИДАЕТСЯ ОШИБКА: повторная генерация сетки' AS step;
DO $$ BEGIN
  PERFORM generate_tournament_bracket(1);
EXCEPTION WHEN OTHERS THEN RAISE NOTICE 'Ожидаемая ошибка: %', SQLERRM;
END $$;




-- 9а. ОЖИДАЕТСЯ ОШИБКА ТРИГГЕРА: состав команды в активном турнире заморожен
SELECT '9а. ОЖИДАЕТСЯ ОШИБКА ТРИГГЕРА: состав команды в активном турнире заморожен' AS step;
DO $$ BEGIN
  INSERT INTO team_affiliation (player_id, team_id)
  VALUES ((SELECT player_id FROM player WHERE nickname = 'Lone'), 1);
EXCEPTION WHEN OTHERS THEN RAISE NOTICE 'Ожидаемая ошибка: %', SQLERRM;
END $$;




-- 10. Результаты полуфиналов и продвижение победителей (UC-11)
SELECT '10. Результаты полуфиналов и продвижение победителей (UC-11)' AS step;
INSERT INTO match_result (match_id, winner_team_id, duration_minutes, team_a_score, team_b_score) VALUES ((SELECT match_id FROM match WHERE tournament_id = 1 ORDER BY match_id LIMIT 1), 1, 55, 13, 9);
SELECT * FROM create_next_match_if_possible((SELECT match_id FROM match WHERE tournament_id = 1 ORDER BY match_id LIMIT 1), 1);
INSERT INTO match_result (match_id, winner_team_id, duration_minutes, team_a_score, team_b_score) VALUES ((SELECT match_id FROM match WHERE tournament_id = 1 ORDER BY match_id OFFSET 1 LIMIT 1), 4, 48, 7, 13);
SELECT * FROM create_next_match_if_possible((SELECT match_id FROM match WHERE tournament_id = 1 ORDER BY match_id OFFSET 1 LIMIT 1), 4);
SELECT match_id, stage, team_a_id, team_b_id FROM match WHERE tournament_id = 1 ORDER BY match_id;
SELECT * FROM get_remaining_teams(1);
SELECT get_next_opponent(1, 1) AS next_opponent_for_team_1;




-- 11. Финал: турнир завершается, определяется чемпион
SELECT '11. Финал: турнир завершается, определяется чемпион' AS step;
INSERT INTO match_result (match_id, winner_team_id, duration_minutes, team_a_score, team_b_score) VALUES ((SELECT max(match_id) FROM match WHERE tournament_id = 1), 1, 62, 16, 13);
SELECT * FROM create_next_match_if_possible((SELECT max(match_id) FROM match WHERE tournament_id = 1), 1);
SELECT tournament_id, status, end_date FROM tournament WHERE tournament_id = 1;
SELECT t.name, tr.status FROM tournament_registration tr JOIN team t USING (team_id) WHERE tr.tournament_id = 1 ORDER BY t.team_id;



-- 12. Статистика игроков, обновлённая триггером (FR-17, UC-12)
SELECT '12. Статистика игроков, обновлённая триггером (FR-17, UC-12)' AS step;
SELECT p.nickname, s.total_games_played, s.wins, s.loses
FROM player_stats s JOIN player p USING (player_id)
ORDER BY s.wins DESC, p.player_id;




-- 13. Текущая команда игрока через представление player_current_team
SELECT '13. Текущая команда игрока через представление player_current_team' AS step;
SELECT * FROM player_current_team WHERE nickname IN ('Ash', 'Pike', 'test1') ORDER BY player_id;




-- 14. ОЖИДАЕТСЯ ОШИБКА ТРИГГЕРА: вступление в команду в будущем
SELECT '14. ОЖИДАЕТСЯ ОШИБКА ТРИГГЕРА: вступление в команду в будущем' AS step;
INSERT INTO users (login, password_hash, email) VALUES ('test3', 'hash', 'test3@example.com');
INSERT INTO player (name, nickname, age, user_id) SELECT 'Тест test3', 'test3', 20, user_id FROM users WHERE login = 'test3';
DO $$ BEGIN
  INSERT INTO team_affiliation (player_id, team_id, join_time) VALUES ((SELECT player_id FROM player WHERE nickname = 'test3'), (SELECT team_id FROM team WHERE tag = 'TT'), NOW() + INTERVAL '1 day');
EXCEPTION WHEN OTHERS THEN RAISE NOTICE 'Ожидаемая ошибка: %', SQLERRM;
END $$;




-- 15. ОЖИДАЕТСЯ ОШИБКА ТРИГГЕРА: выход из команды раньше вступления
SELECT '15. ОЖИДАЕТСЯ ОШИБКА ТРИГГЕРА: выход из команды раньше вступления' AS step;
DO $$ BEGIN
  UPDATE team_affiliation SET leave_time = join_time - INTERVAL '1 day' WHERE player_id = (SELECT player_id FROM player WHERE nickname = 'Ash');
EXCEPTION WHEN OTHERS THEN RAISE NOTICE 'Ожидаемая ошибка: %', SQLERRM;
END $$;




-- 16. ОЖИДАЕТСЯ ОШИБКА ИНДЕКСА: вторая активная команда у игрока
SELECT '16. ОЖИДАЕТСЯ ОШИБКА ИНДЕКСА: вторая активная команда у игрока' AS step;
DO $$ BEGIN
  INSERT INTO team_affiliation (player_id, team_id) VALUES ((SELECT player_id FROM player WHERE nickname = 'Ash'), (SELECT team_id FROM team WHERE tag = 'TT'));
EXCEPTION WHEN OTHERS THEN RAISE NOTICE 'Ожидаемая ошибка: %', SQLERRM;
END $$;




-- 16а. ОЖИДАЕТСЯ ОШИБКА ТРИГГЕРА: невозможный счёт CS2 (ничья 12:12 и 2:1)
SELECT '16а. ОЖИДАЕТСЯ ОШИБКА ТРИГГЕРА: невозможный счёт CS2' AS step;
DO $$ BEGIN
  INSERT INTO match_result (match_id, winner_team_id, duration_minutes, team_a_score, team_b_score) VALUES ((SELECT match_id FROM match WHERE tournament_id = 1 ORDER BY match_id LIMIT 1), 1, 60, 12, 12);
EXCEPTION WHEN OTHERS THEN RAISE NOTICE 'Ожидаемая ошибка: %', SQLERRM;
END $$;
DO $$ BEGIN
  INSERT INTO match_result (match_id, winner_team_id, duration_minutes, team_a_score, team_b_score) VALUES ((SELECT match_id FROM match WHERE tournament_id = 1 ORDER BY match_id LIMIT 1), 1, 60, 2, 1);
EXCEPTION WHEN OTHERS THEN RAISE NOTICE 'Ожидаемая ошибка: %', SQLERRM;
END $$;

-- 17. ОЖИДАЕТСЯ ОШИБКА ТРИГГЕРА: победитель не играл в матче
SELECT '17. ОЖИДАЕТСЯ ОШИБКА ТРИГГЕРА: победитель не играл в матче' AS step;
DO $$ BEGIN
  INSERT INTO match_result (match_id, winner_team_id, duration_minutes, team_a_score, team_b_score) VALUES ((SELECT match_id FROM match WHERE tournament_id = 1 ORDER BY match_id LIMIT 1), 3, 60, 13, 0);
EXCEPTION WHEN OTHERS THEN RAISE NOTICE 'Ожидаемая ошибка: %', SQLERRM;
END $$;




-- 18. ОЖИДАЕТСЯ ОШИБКА ИНДЕКСА: два ожидающих запроса между одной командой и одним игроком
SELECT '18. ОЖИДАЕТСЯ ОШИБКА ИНДЕКСА: два ожидающих запроса между одной командой и одним игроком' AS step;
INSERT INTO team_request (kind, team_id, player_id)
VALUES ('invitation', 3, (SELECT player_id FROM player WHERE nickname = 'test1'));
DO $$ BEGIN
  INSERT INTO team_request (kind, team_id, player_id)
  VALUES ('application', 3, (SELECT player_id FROM player WHERE nickname = 'test1'));
EXCEPTION WHEN OTHERS THEN RAISE NOTICE 'Ожидаемая ошибка: %', SQLERRM;
END $$;



-- 18а. ОЖИДАЕТСЯ ОШИБКА ТРИГГЕРА: игрок команды создаёт турнир; организатор турнира вступает в команду
SELECT '18а. ОЖИДАЕТСЯ ОШИБКА ТРИГГЕРА: игрок команды и организатор - разные роли' AS step;
DO $$ BEGIN
  INSERT INTO tournament (name, format, status, start_date, creator_login)
  VALUES ('Cup of player', 'single_elimination', 'planned', CURRENT_DATE, 'test1');
EXCEPTION WHEN OTHERS THEN RAISE NOTICE 'Ожидаемая ошибка: %', SQLERRM;
END $$;
INSERT INTO users (login, password_hash, email) VALUES ('org_player', 'hash', 'org_player@example.com');
INSERT INTO player (name, nickname, age, user_id) SELECT 'Тест org_player', 'org_player', 20, user_id FROM users WHERE login = 'org_player';
INSERT INTO tournament (name, format, status, start_date, creator_login)
VALUES ('Cup of organizer', 'single_elimination', 'planned', CURRENT_DATE, 'org_player');
DO $$ BEGIN
  INSERT INTO team_affiliation (player_id, team_id) VALUES ((SELECT player_id FROM player WHERE nickname = 'org_player'), (SELECT team_id FROM team WHERE tag = 'TT'));
EXCEPTION WHEN OTHERS THEN RAISE NOTICE 'Ожидаемая ошибка: %', SQLERRM;
END $$;




-- 18б. Лимит команд турнира и отзыв заявки (турнир на 2 команды)
SELECT '18б. Лимит команд турнира и отзыв заявки' AS step;
INSERT INTO tournament (name, format, status, start_date, creator_login)
VALUES ('Mini Cup', 'single_elimination', 'planned', CURRENT_DATE + 1, 'organizer');
INSERT INTO tournament_rules (tournament_id, max_teams, max_players_in_team, min_players_in_team, veto_type)
VALUES ((SELECT tournament_id FROM tournament WHERE name = 'Mini Cup'), 2, 5, 5, 'standard_cs2');
SELECT register_team_for_tournament((SELECT tournament_id FROM tournament WHERE name = 'Mini Cup'), 1) AS first_team;
SELECT register_team_for_tournament((SELECT tournament_id FROM tournament WHERE name = 'Mini Cup'), 2) AS second_team;
-- ОЖИДАЕТСЯ ОШИБКА: третья команда в турнир на двух
DO $$ BEGIN
  PERFORM register_team_for_tournament((SELECT tournament_id FROM tournament WHERE name = 'Mini Cup'), 3);
EXCEPTION WHEN OTHERS THEN RAISE NOTICE 'Ожидаемая ошибка: %', SQLERRM;
END $$;
-- команда 2 отзывает заявку, место освобождается, и третья команда проходит
SELECT withdraw_team_from_tournament((SELECT tournament_id FROM tournament WHERE name = 'Mini Cup'), 2);
SELECT register_team_for_tournament((SELECT tournament_id FROM tournament WHERE name = 'Mini Cup'), 3) AS third_team_after_withdraw;
-- ОЖИДАЕТСЯ ОШИБКА: у команды 4 нет заявки на этот турнир
DO $$ BEGIN
  PERFORM withdraw_team_from_tournament((SELECT tournament_id FROM tournament WHERE name = 'Mini Cup'), 4);
EXCEPTION WHEN OTHERS THEN RAISE NOTICE 'Ожидаемая ошибка: %', SQLERRM;
END $$;
-- ОЖИДАЕТСЯ ОШИБКА: из запущенного турнира 1 заявку отозвать нельзя
DO $$ BEGIN
  PERFORM withdraw_team_from_tournament(1, 1);
EXCEPTION WHEN OTHERS THEN RAISE NOTICE 'Ожидаемая ошибка: %', SQLERRM;
END $$;
SELECT t.name AS team, tr.status FROM tournament_registration tr JOIN team t USING (team_id)
WHERE tr.tournament_id = (SELECT tournament_id FROM tournament WHERE name = 'Mini Cup') ORDER BY t.team_id;




-- 19. Индексы
SELECT '19. Индексы' AS step;
SELECT tablename, indexname FROM pg_indexes WHERE schemaname = current_schema() ORDER BY tablename, indexname;



-- Готово. Чтобы вернуть исходные данные, заново выполни 02-insert_test_data.sql
SELECT 'Готово. Чтобы вернуть исходные данные, заново выполни 02-insert_test_data.sql' AS step;