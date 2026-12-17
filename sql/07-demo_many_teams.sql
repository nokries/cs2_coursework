-- Демо-данные для проверки сетки и вето на большом числе команд.
-- Запускать ПОСЛЕ 01, 02 и 03 в базе cs2. Скрипт можно запускать повторно: сначала он удаляет свои прежние данные.
-- Добавляет 8 команд (по 5 игроков), турнир «CS2 Demo Cup» со статусом planned и 8 заявок.
-- Логины капитанов: cap1 ... cap8, остальные игроки: t1p2 ... t8p5. Пароль у всех: 111111.

DO $$
DECLARE
    v_hash  TEXT := '$2a$10$DMHIx2DWzUVTBP8dsSLcheXrILLLrAMM4T6wn7ADq.pHOlg5MESFa';
    v_names TEXT[] := ARRAY['Night Wolves','Silver Hawks','Crimson Tide','Storm Riders','Neon Foxes','Iron Bears','Ghost Lynx','Solar Kings'];
    v_tags  TEXT[] := ARRAY['NW','SH','CT','SR','NF','IB','GL','SK'];
    v_roles TEXT[] := ARRAY['igl','awper','entry','rifler','support'];
    v_tid   BIGINT;
    v_user  BIGINT;
    v_pl    BIGINT;
    v_login TEXT;
    t INT;
    p INT;
BEGIN
    -- очистка прежней демо-загрузки (в порядке зависимостей таблиц)
    FOR v_tid IN SELECT tournament_id FROM tournament WHERE name = 'CS2 Demo Cup' LOOP
        DELETE FROM veto_session WHERE match_id IN (SELECT match_id FROM match WHERE tournament_id = v_tid);
        DELETE FROM map_veto     WHERE match_id IN (SELECT match_id FROM match WHERE tournament_id = v_tid);
        DELETE FROM match_result WHERE match_id IN (SELECT match_id FROM match WHERE tournament_id = v_tid);
        DELETE FROM player_stats WHERE tournament_id = v_tid;
        DELETE FROM match WHERE tournament_id = v_tid;
        DELETE FROM tournament_registration WHERE tournament_id = v_tid;
        DELETE FROM tournament_rules WHERE tournament_id = v_tid;
        DELETE FROM tournament WHERE tournament_id = v_tid;
    END LOOP;
    DELETE FROM team_affiliation WHERE team_id IN (SELECT team_id FROM team WHERE tag = ANY(v_tags));
    DELETE FROM player WHERE user_id IN (SELECT user_id FROM users WHERE login ~ '^(cap[1-8]|t[1-8]p[2-5])$');
    DELETE FROM team WHERE tag = ANY(v_tags);
    DELETE FROM users WHERE login ~ '^(cap[1-8]|t[1-8]p[2-5])$';

    FOR t IN 1..8 LOOP
        INSERT INTO team (name, tag) VALUES (v_names[t], v_tags[t]) RETURNING team_id INTO v_tid;
        FOR p IN 1..5 LOOP
            v_login := CASE WHEN p = 1 THEN 'cap' || t ELSE 't' || t || 'p' || p END;
            INSERT INTO users (login, password_hash, email) VALUES (v_login, v_hash, v_login || '@demo.example') RETURNING user_id INTO v_user;
            INSERT INTO player (name, nickname, age, user_id)
            VALUES ('Игрок ' || v_login, v_tags[t] || '_' || p, 20 + p, v_user) RETURNING player_id INTO v_pl;
            INSERT INTO team_affiliation (player_id, team_id, is_captain, role)
            VALUES (v_pl, v_tid, p = 1, v_roles[p]);
        END LOOP;
    END LOOP;

    INSERT INTO tournament (name, description, format, status, start_date, end_date, creator_login)
    VALUES ('CS2 Demo Cup', 'Демо-турнир на 8 команд для проверки сетки и вето', 'single_elimination', 'planned', CURRENT_DATE + 1, CURRENT_DATE + 1, 'organizer')
    RETURNING tournament_id INTO v_tid;
    INSERT INTO tournament_rules (tournament_id, max_teams, max_players_in_team, min_players_in_team, veto_type, additional_rules)
    VALUES (v_tid, 16, 7, 5, 'standard_cs2', 'Демо-турнир');

    FOR t IN 1..8 LOOP
        PERFORM register_team_for_tournament(v_tid, (SELECT team_id FROM team WHERE tag = v_tags[t]));
    END LOOP;
END $$;
