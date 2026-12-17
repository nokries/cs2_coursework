TRUNCATE TABLE
    veto_session,
    player_stats,
    map_veto,
    game_map,
    match_result,
    match,
    tournament_registration,
    tournament_rules,
    tournament,
    team_request,
    team_affiliation,
    team,
    player,
    users
RESTART IDENTITY CASCADE;



INSERT INTO users (login, password_hash, email)
VALUES
    ('ash_igl',        '$2a$10$DMHIx2DWzUVTBP8dsSLcheXrILLLrAMM4T6wn7ADq.pHOlg5MESFa', 'ash@example.com'),
    ('fox_awp',        '$2a$10$DMHIx2DWzUVTBP8dsSLcheXrILLLrAMM4T6wn7ADq.pHOlg5MESFa', 'fox@example.com'),
    ('wolf_entry',     '$2a$10$DMHIx2DWzUVTBP8dsSLcheXrILLLrAMM4T6wn7ADq.pHOlg5MESFa', 'wolf@example.com'),
    ('raven_rifler',   '$2a$10$DMHIx2DWzUVTBP8dsSLcheXrILLLrAMM4T6wn7ADq.pHOlg5MESFa', 'raven@example.com'),
    ('owl_support',    '$2a$10$DMHIx2DWzUVTBP8dsSLcheXrILLLrAMM4T6wn7ADq.pHOlg5MESFa', 'owl@example.com'),
    ('blaze_igl',      '$2a$10$DMHIx2DWzUVTBP8dsSLcheXrILLLrAMM4T6wn7ADq.pHOlg5MESFa', 'blaze@example.com'),
    ('storm_awp',      '$2a$10$DMHIx2DWzUVTBP8dsSLcheXrILLLrAMM4T6wn7ADq.pHOlg5MESFa', 'storm@example.com'),
    ('bear_entry',     '$2a$10$DMHIx2DWzUVTBP8dsSLcheXrILLLrAMM4T6wn7ADq.pHOlg5MESFa', 'bear@example.com'),
    ('hawk_rifler',    '$2a$10$DMHIx2DWzUVTBP8dsSLcheXrILLLrAMM4T6wn7ADq.pHOlg5MESFa', 'hawk@example.com'),
    ('frog_support',   '$2a$10$DMHIx2DWzUVTBP8dsSLcheXrILLLrAMM4T6wn7ADq.pHOlg5MESFa', 'frog@example.com'),
    ('panther_igl',    '$2a$10$DMHIx2DWzUVTBP8dsSLcheXrILLLrAMM4T6wn7ADq.pHOlg5MESFa', 'panther@example.com'),
    ('lynx_awp',       '$2a$10$DMHIx2DWzUVTBP8dsSLcheXrILLLrAMM4T6wn7ADq.pHOlg5MESFa', 'lynx@example.com'),
    ('cobra_entry',    '$2a$10$DMHIx2DWzUVTBP8dsSLcheXrILLLrAMM4T6wn7ADq.pHOlg5MESFa', 'cobra@example.com'),
    ('viper_rifler',   '$2a$10$DMHIx2DWzUVTBP8dsSLcheXrILLLrAMM4T6wn7ADq.pHOlg5MESFa', 'viper@example.com'),
    ('falcon_support', '$2a$10$DMHIx2DWzUVTBP8dsSLcheXrILLLrAMM4T6wn7ADq.pHOlg5MESFa', 'falcon@example.com'),
    ('shark_igl',      '$2a$10$DMHIx2DWzUVTBP8dsSLcheXrILLLrAMM4T6wn7ADq.pHOlg5MESFa', 'shark@example.com'),
    ('orca_awp',       '$2a$10$DMHIx2DWzUVTBP8dsSLcheXrILLLrAMM4T6wn7ADq.pHOlg5MESFa', 'orca@example.com'),
    ('eel_entry',      '$2a$10$DMHIx2DWzUVTBP8dsSLcheXrILLLrAMM4T6wn7ADq.pHOlg5MESFa', 'eel@example.com'),
    ('ray_rifler',     '$2a$10$DMHIx2DWzUVTBP8dsSLcheXrILLLrAMM4T6wn7ADq.pHOlg5MESFa', 'ray@example.com'),
    ('pike_support',   '$2a$10$DMHIx2DWzUVTBP8dsSLcheXrILLLrAMM4T6wn7ADq.pHOlg5MESFa', 'pike@example.com'),
    -- пользователь-организатор: учётная запись без игрового профиля
    ('organizer',      '$2a$10$DMHIx2DWzUVTBP8dsSLcheXrILLLrAMM4T6wn7ADq.pHOlg5MESFa', 'organizer@example.com'),
    -- игроки без команды: им можно отправить приглашение, они могут подать заявку
    ('lone_wolf',      '$2a$10$DMHIx2DWzUVTBP8dsSLcheXrILLLrAMM4T6wn7ADq.pHOlg5MESFa', 'lone@example.com'),
    ('free_agent',     '$2a$10$DMHIx2DWzUVTBP8dsSLcheXrILLLrAMM4T6wn7ADq.pHOlg5MESFa', 'agent@example.com'),
    ('rookie_awp',     '$2a$10$DMHIx2DWzUVTBP8dsSLcheXrILLLrAMM4T6wn7ADq.pHOlg5MESFa', 'rookie@example.com');



INSERT INTO player (name, nickname, age, user_id)
VALUES
    ('Алексей Смирнов',   'Ash',     21, 1),
    ('Дмитрий Козлов',    'Fox',     19, 2),
    ('Иван Волков',       'Wolf',    22, 3),
    ('Максим Воронов',    'Raven',   20, 4),
    ('Сергей Совин',      'Owl',     23, 5),
    ('Артём Огнев',       'Blaze',   24, 6),
    ('Никита Бурин',      'Storm',   18, 7),
    ('Егор Медведев',     'Bear',    21, 8),
    ('Павел Ястребов',    'Hawk',    20, 9),
    ('Кирилл Лягушкин',   'Frog',    19, 10),
    ('Роман Пантелеев',   'Panther', 22, 11),
    ('Олег Рысев',        'Lynx',    20, 12),
    ('Владимир Кобрин',   'Cobra',   25, 13),
    ('Андрей Гадюкин',    'Viper',   18, 14),
    ('Михаил Соколов',    'Falcon',  21, 15),
    ('Георгий Акулов',    'Shark',   23, 16),
    ('Тимур Косаткин',    'Orca',    19, 17),
    ('Илья Угрев',        'Eel',     20, 18),
    ('Денис Скатов',      'Ray',     22, 19),
    ('Фёдор Щукин',       'Pike',    21, 20),
    ('Лев Одинцов',       'Lone',    22, 22),
    ('Артур Свободин',    'Agent',   24, 23),
    ('Глеб Новичков',     'Rookie',  18, 24);


INSERT INTO team (name, tag)
VALUES
    ('Blue Dragons',   'BD'),
    ('Red Phoenix',    'RP'),
    ('Black Panthers', 'BP'),
    ('Iron Sharks',    'IS');


INSERT INTO team_affiliation (player_id, team_id, is_captain, role)
VALUES
    (1, 1, TRUE,  'igl'),
    (2, 1, FALSE, 'awper'),
    (3, 1, FALSE, 'entry'),
    (4, 1, FALSE, 'rifler'),
    (5, 1, FALSE, 'support');

INSERT INTO team_affiliation (player_id, team_id, is_captain, role)
VALUES
    (6, 2, TRUE,  'igl'),
    (7, 2, FALSE, 'awper'),
    (8, 2, FALSE, 'entry'),
    (9, 2, FALSE, 'rifler'),
    (10,2, FALSE, 'support');

INSERT INTO team_affiliation (player_id, team_id, is_captain, role)
VALUES
    (11, 3, TRUE,  'igl'),
    (12, 3, FALSE, 'awper'),
    (13, 3, FALSE, 'entry'),
    (14, 3, FALSE, 'rifler'),
    (15, 3, FALSE, 'support');

INSERT INTO team_affiliation (player_id, team_id, is_captain, role)
VALUES
    (16, 4, TRUE,  'igl'),
    (17, 4, FALSE, 'awper'),
    (18, 4, FALSE, 'entry'),
    (19, 4, FALSE, 'rifler'),
    (20, 4, FALSE, 'support');

INSERT INTO game_map (name)
VALUES
    ('Mirage'),
    ('Inferno'),
    ('Nuke'),
    ('Ancient'),
    ('Anubis'),
    ('Dust2'),
    ('Train'),
    ('Vertigo'),
    ('Overpass');


INSERT INTO tournament (name, description, format, status, start_date, end_date, creator_login)
VALUES
    ('CS2 Autumn Cup', 'Онлайн-турнир по Counter-Strike 2 среди любительских команд', 'single_elimination', 'planned', CURRENT_DATE + 1, CURRENT_DATE + 1, 'organizer');

INSERT INTO tournament_rules (
    tournament_id,
    max_teams,
    max_players_in_team,
    min_players_in_team,
    veto_type,
    additional_rules
)
VALUES
    (1, 16, 7, 5, 'standard_cs2', 'Играется по стандартным правилам турниров Counter-Strike 2 (MR12), карты определяются вето.');

INSERT INTO tournament_registration (tournament_id, team_id, status)
VALUES
    (1, 1, 'approved'),
    (1, 2, 'approved');
