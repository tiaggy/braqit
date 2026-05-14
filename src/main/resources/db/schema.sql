-- BraqIT — Postgres schema

CREATE TABLE IF NOT EXISTS players (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    full_name   TEXT NOT NULL,
    country     TEXT,
    phone       TEXT,
    iban        TEXT,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);

ALTER TABLE players DROP COLUMN IF EXISTS fide_id;

CREATE TABLE IF NOT EXISTS users (
    id                          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    username                    TEXT NOT NULL UNIQUE,
    password_hash               TEXT NOT NULL,
    salt                        TEXT NOT NULL,
    role                        TEXT NOT NULL CHECK (role IN ('ORGANIZER', 'REFEREE', 'PLAYER', 'GUEST')),
    locale                      TEXT NOT NULL DEFAULT 'en',
    player_id                   BIGINT REFERENCES players(id) ON DELETE SET NULL,
    must_change_password        BOOLEAN NOT NULL DEFAULT FALSE,
    initial_password_plaintext  TEXT
);

CREATE TABLE IF NOT EXISTS tournaments (
    id                  BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name                TEXT NOT NULL,
    sport               TEXT NOT NULL CHECK (sport IN ('CHESS', 'FOOTBALL', 'TENNIS', 'OTHER')),
    format              TEXT NOT NULL CHECK (format IN ('SINGLE_ELIMINATION', 'ROUND_ROBIN')),
    start_date          DATE,
    end_date            DATE,
    location            TEXT,
    status              TEXT NOT NULL CHECK (status IN ('DRAFT', 'REGISTRATION', 'IN_PROGRESS', 'FINISHED')),
    organizer_user_id   BIGINT REFERENCES users(id)
);

CREATE TABLE IF NOT EXISTS registrations (
    tournament_id   BIGINT NOT NULL REFERENCES tournaments(id) ON DELETE CASCADE,
    player_id       BIGINT NOT NULL REFERENCES players(id) ON DELETE CASCADE,
    seed            INTEGER,
    PRIMARY KEY (tournament_id, player_id)
);

CREATE TABLE IF NOT EXISTS matches (
    id                  BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    tournament_id       BIGINT NOT NULL REFERENCES tournaments(id) ON DELETE CASCADE,
    round_number        INTEGER NOT NULL,
    match_order         INTEGER NOT NULL,
    player1_id          BIGINT REFERENCES players(id),
    player2_id          BIGINT REFERENCES players(id),
    winner_id           BIGINT REFERENCES players(id),
    score_text          TEXT,
    played_at           TIMESTAMPTZ,
    referee_user_id     BIGINT REFERENCES users(id),
    status              TEXT NOT NULL CHECK (status IN ('SCHEDULED', 'IN_PROGRESS', 'COMPLETED', 'BYE')),
    -- Required for ON CONFLICT in JdbcMatchRepository.insert (race-safe sibling-completion).
    UNIQUE (tournament_id, round_number, match_order)
);

CREATE TABLE IF NOT EXISTS audit_log (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    ts          TIMESTAMPTZ NOT NULL DEFAULT now(),
    user_id     BIGINT REFERENCES users(id),
    action      TEXT NOT NULL,
    entity      TEXT,
    entity_id   BIGINT,
    details     TEXT
);

CREATE TABLE IF NOT EXISTS tournament_referees (
    tournament_id  BIGINT NOT NULL REFERENCES tournaments(id) ON DELETE CASCADE,
    user_id        BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    PRIMARY KEY (tournament_id, user_id)
);

CREATE TABLE IF NOT EXISTS match_objections (
    id                      BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    match_id                BIGINT NOT NULL REFERENCES matches(id) ON DELETE CASCADE,
    player_id               BIGINT NOT NULL REFERENCES players(id) ON DELETE CASCADE,
    reason                  TEXT,
    status                  TEXT NOT NULL CHECK (status IN ('PENDING', 'ACCEPTED', 'REJECTED')),
    created_at              TIMESTAMPTZ NOT NULL DEFAULT now(),
    resolved_at             TIMESTAMPTZ,
    resolved_by_user_id     BIGINT REFERENCES users(id),
    resolution_note         TEXT,
    UNIQUE (match_id, player_id)
);

CREATE INDEX IF NOT EXISTS idx_matches_tournament ON matches(tournament_id, round_number);
CREATE INDEX IF NOT EXISTS idx_registrations_tournament ON registrations(tournament_id);
CREATE INDEX IF NOT EXISTS idx_audit_user ON audit_log(user_id);
CREATE INDEX IF NOT EXISTS idx_objections_match ON match_objections(match_id);
