INSERT INTO players (full_name, fide_id, country, phone, iban) VALUES
  ('Magnus Carlsen',         '1503014',  'NO', '+47 900 11 111', 'NO9386011117947'),
  ('Hikaru Nakamura',        '2016192',  'US', '+1 555 0102',    'US12345678901234'),
  ('Fabiano Caruana',        '2020009',  'US', '+1 555 0103',    'US12345678901235'),
  ('Ding Liren',             '8603677',  'CN', '+86 10 0105',    'CN12345678901237'),
  ('Anish Giri',             '24116068', 'NL', '+31 20 0106',    'NL91ABNA0417164300'),
  ('Wesley So',              '5202213',  'US', '+1 555 0107',    'US12345678901238'),
  ('Levon Aronian',          '13300971', 'US', '+1 555 0108',    'US12345678901239'),
  ('Alireza Firouzja',       '12573981', 'FR', '+33 1 0109',     'FR1420041010050500013M02606'),
  ('Maxime Vachier-Lagrave', '623539',   'FR', '+33 1 0110',     'FR1420041010050500013M02607'),
  ('Richard Rapport',        '738590',   'HU', '+36 1 0111',     'HU42117730161111101800000000'),
  ('Jan-Krzysztof Duda',     '1170546',  'PL', '+48 22 0112',    'PL61109010140000071219812874'),
  ('Vincent Keymer',         '12940690', 'DE', '+49 30 0113',    'DE89370400440532013000'),
  ('Nodirbek Abdusattorov',  '14204118', 'UZ', '+998 71 0114',   'UZ12345678901240');

INSERT INTO tournaments (name, sport, format, start_date, end_date, location, status, organizer_user_id) VALUES
  ('Bratislava Spring Open 2026', 'CHESS', 'SINGLE_ELIMINATION', '2026-05-01', '2026-05-08', 'Bratislava, FIIT STU', 'REGISTRATION', NULL),
  ('STU League Round-Robin',      'CHESS', 'ROUND_ROBIN',        '2026-05-15', '2026-05-22', 'Bratislava, FIIT STU', 'DRAFT', NULL);

INSERT INTO registrations (tournament_id, player_id, seed) VALUES
  (1, 1, 1),(1, 2, 2),(1, 3, 3),(1, 4, 4),(1, 5, 5),(1, 6, 6),(1, 7, 7),(1, 8, 8);

INSERT INTO registrations (tournament_id, player_id, seed) VALUES
  (2, 1, 1),(2, 2, 2),(2, 3, 3),(2, 4, 4),(2, 5, 5),(2, 6, 6);
