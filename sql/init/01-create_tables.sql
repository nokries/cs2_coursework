CREATE TABLE IF NOT EXISTS users (
    user_id        BIGSERIAL PRIMARY KEY,
    email          VARCHAR(128) NOT NULL UNIQUE,
    login          VARCHAR(255) NOT NULL UNIQUE,
    password_hash  VARCHAR(255) NOT NULL,
    creation_time  TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS player (
    player_id  BIGSERIAL PRIMARY KEY,
    name       VARCHAR(255) NOT NULL,
    nickname   VARCHAR(255) NOT NULL UNIQUE,
    age        INTEGER      NOT NULL,
    user_id    BIGINT       NOT NULL UNIQUE,

    CONSTRAINT fk_player_user
        FOREIGN KEY (user_id) REFERENCES users (user_id)
);

CREATE TABLE IF NOT EXISTS team (
    team_id       BIGSERIAL PRIMARY KEY,
    name          VARCHAR(128) NOT NULL UNIQUE,
    tag           VARCHAR(16)  NOT NULL UNIQUE,
    creation_time TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    is_active     BOOLEAN      NOT NULL DEFAULT TRUE
);

CREATE TABLE IF NOT EXISTS team_affiliation (
    team_affiliation_id BIGSERIAL PRIMARY KEY,
    player_id           BIGINT      NOT NULL,
    team_id             BIGINT      NOT NULL,
    role                VARCHAR(32),
    join_time           TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    leave_time          TIMESTAMPTZ,
    is_captain          BOOLEAN     NOT NULL DEFAULT FALSE,

    CONSTRAINT fk_team_affiliation_player
        FOREIGN KEY (player_id) REFERENCES player (player_id),

    CONSTRAINT fk_team_affiliation_team
        FOREIGN KEY (team_id)   REFERENCES team (team_id)
);




CREATE UNIQUE INDEX IF NOT EXISTS uq_team_affiliation_player_team_joined
    ON team_affiliation (player_id, team_id, join_time);




-- игрок может состоять только в одной активной команде (leave_time пустой);
-- этот же индекс быстро находит текущую команду игрока
CREATE UNIQUE INDEX IF NOT EXISTS uq_team_affiliation_active_player
    ON team_affiliation (player_id)
    WHERE leave_time IS NULL;




-- в команде только один действующий капитан
CREATE UNIQUE INDEX IF NOT EXISTS uq_team_affiliation_active_captain
    ON team_affiliation (team_id)
    WHERE is_captain AND leave_time IS NULL;




CREATE TABLE IF NOT EXISTS tournament (
    tournament_id BIGSERIAL PRIMARY KEY,
    name          VARCHAR(128)  NOT NULL,
    description   VARCHAR(1000),
    format        VARCHAR(64)   NOT NULL,
    status        VARCHAR(32)   NOT NULL
        CHECK (status IN ('planned', 'active', 'finished')),
    start_date    DATE          NOT NULL,
    end_date      DATE,
    creator_login VARCHAR(255)  NOT NULL,

    -- турнир создаёт пользователь (организатор), а не игровой профиль
    CONSTRAINT fk_tournament_creator
        FOREIGN KEY (creator_login) REFERENCES users (login)
);




CREATE TABLE IF NOT EXISTS tournament_rules (
    tournament_rules_id BIGSERIAL PRIMARY KEY,
    tournament_id       BIGINT        NOT NULL,
    max_teams           INTEGER       NOT NULL,
    max_players_in_team INTEGER       NOT NULL,
    min_players_in_team INTEGER       NOT NULL,
    veto_type           VARCHAR(32)   NOT NULL,
    additional_rules    VARCHAR(2000),

    CONSTRAINT fk_tournament_rules_tournament
        FOREIGN KEY (tournament_id) REFERENCES tournament (tournament_id),

    CONSTRAINT chk_tournament_rules_team_size
        CHECK (min_players_in_team > 0 AND max_players_in_team >= min_players_in_team)
);




CREATE UNIQUE INDEX IF NOT EXISTS uq_tournament_rules_tournament
    ON tournament_rules (tournament_id);




CREATE TABLE IF NOT EXISTS tournament_registration (
    tournament_registration_id BIGSERIAL PRIMARY KEY,
    application_time           TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    status                     VARCHAR(32) NOT NULL
        CHECK (status IN ('applied', 'approved', 'rejected', 'eliminated', 'champion')),
    tournament_id              BIGINT      NOT NULL,
    team_id                    BIGINT      NOT NULL,

    CONSTRAINT fk_tournament_registration_tournament
        FOREIGN KEY (tournament_id) REFERENCES tournament (tournament_id),

    CONSTRAINT fk_tournament_registration_team
        FOREIGN KEY (team_id)       REFERENCES team (team_id)
);




CREATE UNIQUE INDEX IF NOT EXISTS uq_tournament_registration_tournament_team
    ON tournament_registration (tournament_id, team_id);




CREATE TABLE IF NOT EXISTS match (
    match_id      BIGSERIAL PRIMARY KEY,
    schedule_time TIMESTAMPTZ NOT NULL,
    stage         VARCHAR(64),
    type_best_of  INTEGER     NOT NULL DEFAULT 1,
    team_a_id     BIGINT      NOT NULL,
    team_b_id     BIGINT,
    tournament_id BIGINT      NOT NULL,

    CONSTRAINT fk_match_tournament
        FOREIGN KEY (tournament_id) REFERENCES tournament (tournament_id),

    CONSTRAINT fk_match_team_a
        FOREIGN KEY (team_a_id)     REFERENCES team (team_id),

    CONSTRAINT fk_match_team_b
        FOREIGN KEY (team_b_id)     REFERENCES team (team_id),

    CONSTRAINT chk_match_teams_different
        CHECK (team_b_id IS NULL OR team_a_id <> team_b_id),

    CONSTRAINT chk_match_best_of_positive
        CHECK (type_best_of = 1)
);




CREATE TABLE IF NOT EXISTS match_result (
    match_result_id  BIGSERIAL PRIMARY KEY,
    team_a_score     INTEGER NOT NULL CHECK (team_a_score >= 0),
    team_b_score     INTEGER NOT NULL CHECK (team_b_score >= 0),
    winner_team_id   BIGINT  NOT NULL,
    duration_minutes INTEGER NOT NULL CHECK (duration_minutes > 0),
    match_id         BIGINT  NOT NULL,

    CONSTRAINT fk_match_result_match
        FOREIGN KEY (match_id)       REFERENCES match (match_id),

    CONSTRAINT fk_match_result_winner_team
        FOREIGN KEY (winner_team_id) REFERENCES team (team_id)
);




CREATE UNIQUE INDEX IF NOT EXISTS uq_match_result_match
    ON match_result (match_id);

CREATE TABLE IF NOT EXISTS game_map (
    game_map_id BIGSERIAL PRIMARY KEY,
    name        VARCHAR(16) NOT NULL UNIQUE
);




CREATE TABLE IF NOT EXISTS map_veto (
    map_veto_id  BIGSERIAL   PRIMARY KEY,
    action_type  VARCHAR(16) NOT NULL
        CHECK (action_type IN ('pick', 'ban')),
    match_id     BIGINT      NOT NULL,
    game_map_id  BIGINT      NOT NULL,
    side         VARCHAR(16) NOT NULL
        CHECK (side IN ('ct', 't')),
    order_number INTEGER     NOT NULL,
    team_id      BIGINT      NOT NULL,

    CONSTRAINT fk_map_veto_match
        FOREIGN KEY (match_id)    REFERENCES match (match_id),

    CONSTRAINT fk_map_veto_team
        FOREIGN KEY (team_id)     REFERENCES team (team_id),

    CONSTRAINT fk_map_veto_game_map
        FOREIGN KEY (game_map_id) REFERENCES game_map (game_map_id)
);




-- уникальность номера шага вето в матче; индекс начинается с match_id,
-- поэтому он же ускоряет выборку всех действий вето одного матча
CREATE UNIQUE INDEX IF NOT EXISTS uq_map_veto_match_order
    ON map_veto (match_id, order_number);




CREATE TABLE IF NOT EXISTS player_stats (
    player_stats_id    BIGSERIAL PRIMARY KEY,
    player_id          BIGINT  NOT NULL,
    wins               INTEGER NOT NULL DEFAULT 0,
    loses              INTEGER NOT NULL DEFAULT 0,
    total_games_played INTEGER NOT NULL DEFAULT 0,
    kills              INTEGER NOT NULL DEFAULT 0,
    assists            INTEGER NOT NULL DEFAULT 0,
    deaths             INTEGER NOT NULL DEFAULT 0,
    tournament_id      BIGINT  NOT NULL,

    CONSTRAINT fk_player_stats_player
        FOREIGN KEY (player_id)     REFERENCES player (player_id),

    CONSTRAINT fk_player_stats_tournament
        FOREIGN KEY (tournament_id) REFERENCES tournament (tournament_id)
);




-- одна строка статистики игрока на турнир; индекс начинается с player_id,
-- поэтому он же ускоряет выборку всей статистики игрока
CREATE UNIQUE INDEX IF NOT EXISTS uq_player_stats_player_tournament
    ON player_stats (player_id, tournament_id);




CREATE INDEX IF NOT EXISTS idx_tournament_status_start_date
    ON tournament (status, start_date);



CREATE INDEX IF NOT EXISTS idx_match_tournament
    ON match (tournament_id);



CREATE INDEX IF NOT EXISTS idx_tournament_registration_tournament_status
    ON tournament_registration (tournament_id, status);



CREATE INDEX IF NOT EXISTS idx_team_affiliation_team
    ON team_affiliation (team_id);



CREATE TABLE IF NOT EXISTS veto_session (
    veto_session_id BIGSERIAL   PRIMARY KEY,
    match_id        BIGINT      NOT NULL UNIQUE REFERENCES match(match_id) ON DELETE CASCADE,
    status          VARCHAR(32) NOT NULL,
    team_a_joined   BOOLEAN     NOT NULL DEFAULT FALSE,
    team_b_joined   BOOLEAN     NOT NULL DEFAULT FALSE,
    current_turn    VARCHAR(32),
    current_phase   VARCHAR(32),
    phase_number    INTEGER     NOT NULL DEFAULT 0,
    start_time      TIMESTAMPTZ,
    end_time        TIMESTAMPTZ,
    creation_time   TIMESTAMPTZ NOT NULL DEFAULT NOW()
);




-- Приглашения в команду (от капитана игроку) и заявки на вступление (от игрока в команду).
-- Игрок попадает в состав только после того, как вторая сторона приняла запрос.
CREATE TABLE IF NOT EXISTS team_request (
    team_request_id BIGSERIAL   PRIMARY KEY,
    kind            VARCHAR(16) NOT NULL
        CHECK (kind IN ('invitation', 'application')),
    status          VARCHAR(16) NOT NULL DEFAULT 'pending'
        CHECK (status IN ('pending', 'accepted', 'declined', 'cancelled')),
    team_id         BIGINT      NOT NULL,
    player_id       BIGINT      NOT NULL,
    role            VARCHAR(32),
    message         VARCHAR(255),
    creation_time   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    resolve_time    TIMESTAMPTZ,

    CONSTRAINT fk_team_request_team
        FOREIGN KEY (team_id)   REFERENCES team (team_id),

    CONSTRAINT fk_team_request_player
        FOREIGN KEY (player_id) REFERENCES player (player_id),

    -- обработанный запрос обязан иметь время обработки, ожидающий - нет
    CONSTRAINT chk_team_request_resolve_time
        CHECK ((status = 'pending') = (resolve_time IS NULL))
);




-- между командой и игроком одновременно может быть только один ожидающий запрос
CREATE UNIQUE INDEX IF NOT EXISTS uq_team_request_pending
    ON team_request (team_id, player_id)
    WHERE status = 'pending';




-- запросы игрока и запросы команды (вкладка «Приглашения и заявки», счётчик в меню)
CREATE INDEX IF NOT EXISTS idx_team_request_player
    ON team_request (player_id, status);

CREATE INDEX IF NOT EXISTS idx_team_request_team
    ON team_request (team_id, status);




-- Текущая команда игрока: соединение спрятано в представление,
-- поэтому в запросах приложения достаточно SELECT ... FROM player_current_team.
CREATE OR REPLACE VIEW player_current_team AS
SELECT p.player_id,
       p.nickname,
       t.team_id,
       t.name AS team_name,
       t.tag  AS team_tag,
       ta.role,
       ta.is_captain,
       ta.join_time,
       u.login
FROM player p
JOIN users u
       ON u.user_id = p.user_id
LEFT JOIN team_affiliation ta
       ON ta.player_id = p.player_id
      AND ta.leave_time IS NULL
LEFT JOIN team t
       ON t.team_id = ta.team_id;
