-- Функция регистрации команды на турнир
CREATE OR REPLACE FUNCTION register_team_for_tournament(
    p_tournament_id BIGINT,
    p_team_id       BIGINT
)
RETURNS BIGINT
LANGUAGE plpgsql
AS $$
DECLARE
    v_rules              tournament_rules;
    v_active_players_cnt INTEGER;
    v_registered_cnt     INTEGER;
    v_registration_id    BIGINT;
BEGIN
    PERFORM 1
    FROM tournament t
    WHERE t.tournament_id = p_tournament_id
      AND t.status = 'planned';

    IF NOT FOUND THEN
        RAISE EXCEPTION 'Tournament % not found or not in planned status', p_tournament_id
            USING ERRCODE = 'foreign_key_violation';
    END IF;

    SELECT *
    INTO v_rules
    FROM tournament_rules r
    WHERE r.tournament_id = p_tournament_id;

    IF NOT FOUND THEN
        RAISE EXCEPTION 'Rules for tournament % not found', p_tournament_id;
    END IF;

    PERFORM 1
    FROM tournament_registration tr
    WHERE tr.tournament_id = p_tournament_id
      AND tr.team_id       = p_team_id;

    IF FOUND THEN
        RAISE EXCEPTION 'Registration for team % in tournament % already exists',
            p_team_id, p_tournament_id;
    END IF;

    SELECT COUNT(*)
    INTO v_active_players_cnt
    FROM team_affiliation tm
    WHERE tm.team_id = p_team_id
      AND tm.leave_time IS NULL;

    IF v_active_players_cnt < v_rules.min_players_in_team THEN
        RAISE EXCEPTION 'Team % has % active players, required at least %',
            p_team_id, v_active_players_cnt, v_rules.min_players_in_team;
    END IF;

    IF v_active_players_cnt > v_rules.max_players_in_team THEN
        RAISE EXCEPTION 'Team % has % active players, allowed not more than %',
            p_team_id, v_active_players_cnt, v_rules.max_players_in_team;
    END IF;

    -- лимит команд турнира (поле max_teams регламента)
    SELECT COUNT(*)
    INTO v_registered_cnt
    FROM tournament_registration tr
    WHERE tr.tournament_id = p_tournament_id
      AND tr.status IN ('applied', 'approved');

    IF v_registered_cnt >= v_rules.max_teams THEN
        RAISE EXCEPTION 'В турнире уже заявлено максимальное число команд: %', v_rules.max_teams;
    END IF;

    INSERT INTO tournament_registration (tournament_id, team_id, status)
    VALUES (p_tournament_id, p_team_id, 'approved')
    RETURNING tournament_registration_id INTO v_registration_id;

    RETURN v_registration_id;
END;
$$;




-- Отзыв заявки команды: только пока турнир запланирован (после запуска сетка уже сформирована)
CREATE OR REPLACE FUNCTION withdraw_team_from_tournament(
    p_tournament_id BIGINT,
    p_team_id       BIGINT
)
RETURNS VOID
LANGUAGE plpgsql
AS $$
BEGIN
    PERFORM 1 FROM tournament t WHERE t.tournament_id = p_tournament_id AND t.status = 'planned';
    IF NOT FOUND THEN
        RAISE EXCEPTION 'Заявку можно отозвать только до запуска турнира';
    END IF;

    DELETE FROM tournament_registration tr
    WHERE tr.tournament_id = p_tournament_id
      AND tr.team_id = p_team_id
      AND tr.status IN ('applied', 'approved');

    IF NOT FOUND THEN
        RAISE EXCEPTION 'У команды нет заявки на этот турнир';
    END IF;
END;
$$;





-- Триггер для валидации команды при вставке заявки
CREATE OR REPLACE FUNCTION trg_validate_tournament_registration()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
DECLARE
    v_rules              tournament_rules;
    v_active_players_cnt INTEGER;
BEGIN
    SELECT *
    INTO v_rules
    FROM tournament_rules r
    WHERE r.tournament_id = NEW.tournament_id;

    IF NOT FOUND THEN
        RAISE EXCEPTION 'Rules for tournament % not found', NEW.tournament_id;
    END IF;

    SELECT COUNT(*)
    INTO v_active_players_cnt
    FROM team_affiliation tm
    WHERE tm.team_id = NEW.team_id
      AND tm.leave_time IS NULL;

    IF v_active_players_cnt < v_rules.min_players_in_team THEN
        RAISE EXCEPTION 'Team % has % active players, required at least %',
            NEW.team_id, v_active_players_cnt, v_rules.min_players_in_team;
    END IF;

    IF v_active_players_cnt > v_rules.max_players_in_team THEN
        RAISE EXCEPTION 'Team % has % active players, allowed not more than %',
            NEW.team_id, v_active_players_cnt, v_rules.max_players_in_team;
    END IF;

    RETURN NEW;
END;
$$;

DROP TRIGGER IF EXISTS before_insert_tournament_registration ON tournament_registration;

CREATE TRIGGER before_insert_tournament_registration
BEFORE INSERT ON tournament_registration
FOR EACH ROW
EXECUTE FUNCTION trg_validate_tournament_registration();





-- Триггер обновления статистики игроков при фиксации результата матча
CREATE OR REPLACE FUNCTION trg_update_player_stats_on_match_result()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
DECLARE
    v_tournament_id BIGINT;
BEGIN
    SELECT m.tournament_id
    INTO v_tournament_id
    FROM match m
    WHERE m.match_id = NEW.match_id;

    IF NOT FOUND THEN
        RAISE EXCEPTION 'Match % not found', NEW.match_id;
    END IF;

    INSERT INTO player_stats (player_id, tournament_id, total_games_played, wins, loses, kills, deaths, assists)
    SELECT                    tm.player_id, v_tournament_id, 1, 1, 0, 0, 0, 0
    FROM team_affiliation tm
    WHERE tm.team_id = NEW.winner_team_id
      AND tm.leave_time IS NULL
    ON CONFLICT (player_id, tournament_id)
    DO UPDATE SET
        total_games_played = player_stats.total_games_played + 1,
        wins         = player_stats.wins + 1;

    INSERT INTO player_stats (player_id, tournament_id, total_games_played, wins, loses, kills, deaths, assists)
    SELECT                    tm.player_id, v_tournament_id, 1, 0, 1, 0, 0, 0
    FROM team_affiliation tm
    WHERE tm.team_id IN (
        SELECT CASE
                WHEN NEW.winner_team_id = m.team_a_id THEN m.team_b_id
                ELSE m.team_a_id
                END
        FROM match m
        WHERE m.match_id = NEW.match_id
    )
      AND tm.leave_time IS NULL
    ON CONFLICT (player_id, tournament_id)
    DO UPDATE SET
        total_games_played = player_stats.total_games_played + 1,
        loses        = player_stats.loses + 1;

    RETURN NEW;
END;
$$;

DROP TRIGGER IF EXISTS after_insert_match_result ON match_result;

CREATE TRIGGER after_insert_match_result
AFTER INSERT ON match_result
FOR EACH ROW
EXECUTE FUNCTION trg_update_player_stats_on_match_result();





-- Функция генерации сетки матчей для турнира
CREATE OR REPLACE FUNCTION generate_tournament_bracket(
    p_tournament_id BIGINT
)
RETURNS INTEGER
LANGUAGE plpgsql
AS $$
DECLARE
    v_teams BIGINT[];
    v_team_count INTEGER;
    v_match_count INTEGER := 0;
    v_scheduled_time TIMESTAMPTZ;
    i INTEGER;
BEGIN
    SELECT ARRAY_AGG(tr.team_id ORDER BY tr.tournament_registration_id)
    INTO v_teams
    FROM tournament_registration tr
    WHERE tr.tournament_id = p_tournament_id
      AND tr.status = 'approved';
    
    v_team_count := COALESCE(array_length(v_teams, 1), 0);
    
    IF v_team_count < 2 THEN
        RAISE EXCEPTION 'Для запуска нужно минимум 2 допущенные команды, сейчас: %', v_team_count;
    END IF;

    -- олимпийская система: число команд должно быть степенью двойки (2, 4, 8, 16...), иначе у кого-то не будет соперника
    IF v_team_count & (v_team_count - 1) <> 0 THEN
        RAISE EXCEPTION 'Допущено команд: %. Для олимпийской системы их должно быть 2, 4, 8, 16... Дождитесь недостающих заявок',
            v_team_count;
    END IF;
    
    PERFORM 1
    FROM match m
    WHERE m.tournament_id = p_tournament_id;
    
    IF FOUND THEN
        RAISE EXCEPTION 'Matches already exist for tournament %', p_tournament_id;
    END IF;
    
    -- запуск турнира: турнир должен быть запланирован и переходит в статус 'active'
    UPDATE tournament
    SET status = 'active'
    WHERE tournament_id = p_tournament_id
      AND status = 'planned';

    IF NOT FOUND THEN
        RAISE EXCEPTION 'Tournament % not found or not in planned status', p_tournament_id;
    END IF;

    v_scheduled_time := NOW() + INTERVAL '1 hour';
    
    FOR i IN 1..(v_team_count / 2) LOOP
        INSERT INTO match (
            tournament_id, 
            team_a_id, 
            team_b_id, 
            schedule_time, 
            stage, 
            type_best_of
        )
        VALUES (
            p_tournament_id,
            v_teams[i * 2 - 1],
            v_teams[i * 2],
            v_scheduled_time,
            'round_1',
            1
        );
        
        v_match_count := v_match_count + 1;
        v_scheduled_time := v_scheduled_time + INTERVAL '1 hour';
    END LOOP;
    RETURN v_match_count;
END;
$$;





-- Функция получения невыбывших команд турнира
CREATE OR REPLACE FUNCTION get_remaining_teams(
    p_tournament_id BIGINT
)
RETURNS TABLE(team_id BIGINT, team_name VARCHAR)
LANGUAGE plpgsql
STABLE
AS $$
BEGIN
    RETURN QUERY
    SELECT tr.team_id, t.name
    FROM tournament_registration tr
    JOIN team t ON tr.team_id = t.team_id
    WHERE tr.tournament_id = p_tournament_id
      AND tr.status = 'approved';
END;
$$;





-- Функция выбора следующего соперника для выигравшей команды
CREATE OR REPLACE FUNCTION get_next_opponent(
    p_tournament_id BIGINT,
    p_winning_team_id BIGINT
)
RETURNS BIGINT
LANGUAGE plpgsql
STABLE
AS $$
DECLARE
    v_opponent_team_id BIGINT;
BEGIN
    SELECT tr.team_id
    INTO v_opponent_team_id
    FROM tournament_registration tr
    WHERE tr.tournament_id = p_tournament_id
      AND tr.status = 'approved'
      AND tr.team_id <> p_winning_team_id
    LIMIT 1;

    RETURN v_opponent_team_id;
END;
$$;





-- Функция исключения проигравшей команды после матча
CREATE OR REPLACE FUNCTION eliminate_loser_team(
    p_match_id BIGINT,
    p_winner_team_id BIGINT
)
RETURNS VOID
LANGUAGE plpgsql
AS $$
DECLARE
    v_loser_team_id BIGINT;
    v_tournament_id BIGINT;
BEGIN
    SELECT tournament_id,
           CASE 
               WHEN team_a_id = p_winner_team_id THEN team_b_id
               ELSE team_a_id
           END
    INTO v_tournament_id, v_loser_team_id
    FROM match
    WHERE match_id = p_match_id;

    IF v_loser_team_id IS NULL THEN
        RAISE EXCEPTION 'Match % not found or invalid winner', p_match_id;
    END IF;

    UPDATE tournament_registration
    SET status = 'eliminated'
    WHERE tournament_id = v_tournament_id
      AND team_id = v_loser_team_id;
END;
$$;





-- Функция проверки завершения турнира
CREATE OR REPLACE FUNCTION complete_tournament_if_needed(
    p_tournament_id BIGINT
)
RETURNS BIGINT
LANGUAGE plpgsql
AS $$
DECLARE
    v_remaining_count INTEGER;
    v_champion_team_id BIGINT;
BEGIN
    SELECT COUNT(*)
    INTO v_remaining_count
    FROM tournament_registration
    WHERE tournament_id = p_tournament_id
      AND status = 'approved';

    IF v_remaining_count = 1 THEN
        SELECT team_id
        INTO v_champion_team_id
        FROM tournament_registration
        WHERE tournament_id = p_tournament_id
          AND status = 'approved'
        LIMIT 1;

        UPDATE tournament_registration
        SET status = 'champion'
        WHERE tournament_id = p_tournament_id
          AND team_id = v_champion_team_id;

        UPDATE tournament
        SET status   = 'finished',
            end_date = CURRENT_DATE  -- дата завершения турнира
        WHERE tournament_id = p_tournament_id;

        RETURN v_champion_team_id;
    END IF;

    RETURN NULL;
END;
$$;





-- Функция создания следующего матча после победы
CREATE OR REPLACE FUNCTION create_next_match_if_possible(
    p_match_id BIGINT,
    p_winner_team_id BIGINT
)
RETURNS TABLE(
    next_match_id BIGINT,
    champion_team_id BIGINT
)
LANGUAGE plpgsql
AS $$
DECLARE
    v_tournament_id BIGINT;
    v_current_stage VARCHAR;
    v_next_stage VARCHAR;
    v_existing_match_id BIGINT;
    v_new_match_id BIGINT;
    v_champion_id BIGINT;
    v_scheduled_time TIMESTAMPTZ;
    v_remaining_count INTEGER;
BEGIN
    SELECT tournament_id, stage
    INTO v_tournament_id, v_current_stage
    FROM match
    WHERE match_id = p_match_id;

    IF v_tournament_id IS NULL THEN
        RAISE EXCEPTION 'Match % not found', p_match_id;
    END IF;

    PERFORM eliminate_loser_team(p_match_id, p_winner_team_id);

    SELECT COUNT(*)
    INTO v_remaining_count
    FROM tournament_registration
    WHERE tournament_id = v_tournament_id
      AND status = 'approved';

    IF v_remaining_count = 1 THEN
        v_champion_id := complete_tournament_if_needed(v_tournament_id);
        RETURN QUERY SELECT NULL::BIGINT as next_match_id, v_champion_id as champion_team_id;
        RETURN;
    END IF;

    v_next_stage := COALESCE(v_current_stage, 'round_1');
    IF v_next_stage LIKE 'round_%' THEN
        v_next_stage := 'round_' || (SUBSTRING(v_next_stage FROM 'round_(\d+)')::INTEGER + 1)::TEXT;
    ELSE
        v_next_stage := 'next_round';
    END IF;

    SELECT match_id
    INTO v_existing_match_id
    FROM match
    WHERE tournament_id = v_tournament_id
      AND team_b_id IS NULL
      AND stage = v_next_stage
    ORDER BY match_id
    LIMIT 1;

    IF v_existing_match_id IS NOT NULL THEN
        UPDATE match
        SET team_b_id = p_winner_team_id
        WHERE match_id = v_existing_match_id;

        RETURN QUERY SELECT v_existing_match_id as next_match_id, NULL::BIGINT as champion_team_id;
    ELSE
        v_scheduled_time := NOW() + INTERVAL '2 hours';

        INSERT INTO match (
            tournament_id,
            team_a_id,
            team_b_id,
            schedule_time,
            stage,
            type_best_of
        )
        VALUES (
            v_tournament_id,
            p_winner_team_id,
            NULL,
            v_scheduled_time,
            v_next_stage,
            1
        )
        RETURNING match.match_id INTO v_new_match_id;

        RETURN QUERY SELECT v_new_match_id as next_match_id, NULL::BIGINT as champion_team_id;
    END IF;
END;
$$;





-- Триггер проверки времени вступления и выхода игрока из команды
CREATE OR REPLACE FUNCTION trg_validate_team_affiliation_time()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
BEGIN
    -- нельзя вступить в команду в будущем
    IF NEW.join_time > NOW() THEN
        RAISE EXCEPTION 'join_time % cannot be in the future', NEW.join_time;
    END IF;

    IF NEW.leave_time IS NOT NULL THEN
        -- выйти из команды можно только после вступления
        IF NEW.leave_time < NEW.join_time THEN
            RAISE EXCEPTION 'leave_time % cannot be earlier than join_time %',
                NEW.leave_time, NEW.join_time;
        END IF;

        -- и тоже не в будущем
        IF NEW.leave_time > NOW() THEN
            RAISE EXCEPTION 'leave_time % cannot be in the future', NEW.leave_time;
        END IF;
    END IF;

    RETURN NEW;
END;
$$;

DROP TRIGGER IF EXISTS before_insert_or_update_team_affiliation ON team_affiliation;

CREATE TRIGGER before_insert_or_update_team_affiliation
BEFORE INSERT OR UPDATE ON team_affiliation
FOR EACH ROW
EXECUTE FUNCTION trg_validate_team_affiliation_time();





-- Триггер ограничений на изменение состава команды:
--   * в составе не больше 5 игроков (запасных нет);
--   * пока команда играет в активном турнире (заявка 'approved'/'applied'), состав заморожен;
--   * после заявки на запланированный турнир состав не должен выйти за пределы min/max его правил.
-- Срабатывает при вступлении (INSERT без leave_time) и выходе (leave_time: NULL -> значение).
-- Смена капитана и роли состав не меняет и не проверяется.
CREATE OR REPLACE FUNCTION trg_validate_team_roster_change()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
DECLARE
    c_max_roster CONSTANT INTEGER := 5;
    v_delta      INTEGER;
    v_count      INTEGER;
    v_after      INTEGER;
    v_team_active BOOLEAN;
    v_reg        RECORD;
BEGIN
    IF TG_OP = 'INSERT' THEN
        IF NEW.leave_time IS NOT NULL THEN
            RETURN NEW;                      -- историческая запись, состав не меняется
        END IF;
        v_delta := 1;
    ELSIF OLD.leave_time IS NULL AND NEW.leave_time IS NOT NULL THEN
        v_delta := -1;
    ELSE
        RETURN NEW;
    END IF;

    SELECT COUNT(*) INTO v_count
    FROM team_affiliation ta
    WHERE ta.team_id = NEW.team_id AND ta.leave_time IS NULL;

    SELECT t.is_active INTO v_team_active FROM team t WHERE t.team_id = NEW.team_id;
    v_after := v_count + v_delta;

    FOR v_reg IN
        SELECT t.name AS tournament_name, t.status AS tournament_status,
               r.min_players_in_team, r.max_players_in_team
        FROM tournament_registration tr
        JOIN tournament t       ON t.tournament_id = tr.tournament_id
        JOIN tournament_rules r ON r.tournament_id = t.tournament_id
        WHERE tr.team_id = NEW.team_id
          AND tr.status IN ('applied', 'approved')
          AND t.status IN ('planned', 'active')
    LOOP
        IF v_reg.tournament_status = 'active' THEN
            RAISE EXCEPTION 'Команда участвует в активном турнире «%»: состав нельзя менять до его окончания',
                v_reg.tournament_name;
        END IF;

        -- расформирование (команда уже неактивна) заявку на запланированный турнир не нарушает
        IF v_team_active
           AND (v_after < v_reg.min_players_in_team OR v_after > v_reg.max_players_in_team) THEN
            RAISE EXCEPTION 'Команда подала заявку на турнир «%»: в составе должно быть от % до % игроков, после изменения станет %',
                v_reg.tournament_name, v_reg.min_players_in_team, v_reg.max_players_in_team, v_after;
        END IF;
    END LOOP;

    -- общий предел состава: пять игроков, запасных нет
    IF v_delta = 1 AND v_count >= c_max_roster THEN
        RAISE EXCEPTION 'В команде уже % игроков - это максимум', c_max_roster;
    END IF;

    RETURN NEW;
END;
$$;

DROP TRIGGER IF EXISTS before_change_team_roster ON team_affiliation;

CREATE TRIGGER before_change_team_roster
BEFORE INSERT OR UPDATE ON team_affiliation
FOR EACH ROW
EXECUTE FUNCTION trg_validate_team_roster_change();





-- Организатор и игрок - разные роли: игрок команды не создаёт турниры,
-- а организатор незавершённого турнира не вступает в команду (иначе он судил бы собственные матчи)
CREATE OR REPLACE FUNCTION trg_forbid_organizer_in_team()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
DECLARE
    v_tournament VARCHAR;
BEGIN
    IF NEW.leave_time IS NOT NULL THEN
        RETURN NEW;
    END IF;

    SELECT t.name
    INTO v_tournament
    FROM tournament t
    JOIN users u ON u.login = t.creator_login
    JOIN player p ON p.user_id = u.user_id
    WHERE p.player_id = NEW.player_id
      AND t.status <> 'finished'
    LIMIT 1;

    IF FOUND THEN
        RAISE EXCEPTION 'Вы организуете турнир «%»: пока он не завершён, вступать в команду нельзя', v_tournament;
    END IF;
    RETURN NEW;
END;
$$;

DROP TRIGGER IF EXISTS before_team_affiliation_organizer ON team_affiliation;
CREATE TRIGGER before_team_affiliation_organizer
    BEFORE INSERT ON team_affiliation
    FOR EACH ROW
    EXECUTE FUNCTION trg_forbid_organizer_in_team();

CREATE OR REPLACE FUNCTION trg_forbid_player_creating_tournament()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
DECLARE
    v_team VARCHAR;
BEGIN
    SELECT tm.name
    INTO v_team
    FROM users u
    JOIN player p ON p.user_id = u.user_id
    JOIN team_affiliation a ON a.player_id = p.player_id AND a.leave_time IS NULL
    JOIN team tm ON tm.team_id = a.team_id
    WHERE u.login = NEW.creator_login
    LIMIT 1;

    IF FOUND THEN
        RAISE EXCEPTION 'Вы играете за команду «%»: игрок команды не может создавать турниры. Сначала выйдите из команды', v_team;
    END IF;
    RETURN NEW;
END;
$$;

DROP TRIGGER IF EXISTS before_tournament_creator ON tournament;
CREATE TRIGGER before_tournament_creator
    BEFORE INSERT ON tournament
    FOR EACH ROW
    EXECUTE FUNCTION trg_forbid_player_creating_tournament();




-- Триггер проверки результата матча перед вставкой
CREATE OR REPLACE FUNCTION trg_validate_match_result()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
DECLARE
    v_match  match;
    v_status VARCHAR;
BEGIN
    SELECT *
    INTO v_match
    FROM match m
    WHERE m.match_id = NEW.match_id;

    IF NOT FOUND THEN
        RAISE EXCEPTION 'Match % not found', NEW.match_id;
    END IF;

    -- победитель должен быть одной из двух команд матча
    IF NEW.winner_team_id NOT IN (v_match.team_a_id, v_match.team_b_id)
       OR v_match.team_b_id IS NULL THEN
        RAISE EXCEPTION 'Team % does not play in match %', NEW.winner_team_id, NEW.match_id;
    END IF;

    -- счёт карты по правилам CS2: ничьих нет, 13:0-13:11 или овертайм 16:12-16:14, 19:15-19:17 ...
    IF NEW.team_a_score = NEW.team_b_score
       OR NOT (
            (GREATEST(NEW.team_a_score, NEW.team_b_score) = 13
                AND LEAST(NEW.team_a_score, NEW.team_b_score) BETWEEN 0 AND 11)
         OR (GREATEST(NEW.team_a_score, NEW.team_b_score) >= 16
                AND (GREATEST(NEW.team_a_score, NEW.team_b_score) - 13) % 3 = 0
                AND LEAST(NEW.team_a_score, NEW.team_b_score)
                    BETWEEN GREATEST(NEW.team_a_score, NEW.team_b_score) - 4
                        AND GREATEST(NEW.team_a_score, NEW.team_b_score) - 2)
       ) THEN
        RAISE EXCEPTION 'Счёт %:% невозможен в CS2: до 13 (проигравший 0-11) или овертайм 16:12-16:14, 19:15-19:17 и т. д.',
            NEW.team_a_score, NEW.team_b_score;
    END IF;

    -- у победителя счёт должен быть больше
    IF (NEW.winner_team_id = v_match.team_a_id AND NEW.team_a_score <= NEW.team_b_score)
       OR (NEW.winner_team_id = v_match.team_b_id AND NEW.team_b_score <= NEW.team_a_score) THEN
        RAISE EXCEPTION 'Score %:% does not match winner %',
            NEW.team_a_score, NEW.team_b_score, NEW.winner_team_id;
    END IF;

    -- результат вводится только в запущенном турнире (FR-16)
    SELECT t.status
    INTO v_status
    FROM tournament t
    WHERE t.tournament_id = v_match.tournament_id;

    IF v_status <> 'active' THEN
        RAISE EXCEPTION 'Tournament % is not active', v_match.tournament_id;
    END IF;

    RETURN NEW;
END;
$$;

DROP TRIGGER IF EXISTS before_insert_match_result ON match_result;

CREATE TRIGGER before_insert_match_result
BEFORE INSERT ON match_result
FOR EACH ROW
EXECUTE FUNCTION trg_validate_match_result();
