-- Cafe menu platform: SQLite schema (version 1)

CREATE TABLE IF NOT EXISTS meta (
    key   TEXT PRIMARY KEY,
    value TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS cafes (
    id             INTEGER PRIMARY KEY AUTOINCREMENT,
    slug           TEXT NOT NULL UNIQUE COLLATE NOCASE,
    name_ar        TEXT NOT NULL DEFAULT '',
    name_en        TEXT NOT NULL DEFAULT '',
    status         TEXT NOT NULL DEFAULT 'active',      -- active | suspended
    published      INTEGER NOT NULL DEFAULT 1,
    custom_domain  TEXT COLLATE NOCASE,
    expires_at     TEXT,                                -- YYYY-MM-DD, NULL = no end date
    settings       TEXT NOT NULL DEFAULT '{}',
    theme          TEXT NOT NULL DEFAULT '{}',
    notes          TEXT NOT NULL DEFAULT '',
    logo_media_id  INTEGER,
    cover_media_id INTEGER,
    created_at     TEXT NOT NULL,
    updated_at     TEXT NOT NULL
);
CREATE UNIQUE INDEX IF NOT EXISTS cafes_domain ON cafes(custom_domain)
    WHERE custom_domain IS NOT NULL AND custom_domain <> '';

CREATE TABLE IF NOT EXISTS users (
    id            INTEGER PRIMARY KEY AUTOINCREMENT,
    role          TEXT NOT NULL,                        -- super | owner | editor
    cafe_id       INTEGER REFERENCES cafes(id) ON DELETE CASCADE,
    name          TEXT NOT NULL DEFAULT '',
    username      TEXT NOT NULL UNIQUE COLLATE NOCASE,
    phone         TEXT NOT NULL DEFAULT '',
    password_hash TEXT NOT NULL,
    status        TEXT NOT NULL DEFAULT 'active',       -- active | disabled
    last_login_at TEXT,
    created_at    TEXT NOT NULL,
    updated_at    TEXT NOT NULL
);
CREATE INDEX IF NOT EXISTS users_cafe ON users(cafe_id);

CREATE TABLE IF NOT EXISTS media (
    id         INTEGER PRIMARY KEY AUTOINCREMENT,
    cafe_id    INTEGER NOT NULL REFERENCES cafes(id) ON DELETE CASCADE,
    kind       TEXT NOT NULL DEFAULT 'item',            -- item | logo | cover
    dir        TEXT NOT NULL,
    width      INTEGER NOT NULL DEFAULT 0,
    height     INTEGER NOT NULL DEFAULT 0,
    cutout     INTEGER NOT NULL DEFAULT 0,              -- 1 = background removed
    shape      TEXT NOT NULL DEFAULT 'square',          -- square | circle | original
    edit       TEXT NOT NULL DEFAULT '{}',
    bytes      INTEGER NOT NULL DEFAULT 0,
    ver        INTEGER NOT NULL DEFAULT 1,
    created_at TEXT NOT NULL,
    updated_at TEXT NOT NULL
);
CREATE INDEX IF NOT EXISTS media_cafe ON media(cafe_id);

CREATE TABLE IF NOT EXISTS categories (
    id         INTEGER PRIMARY KEY AUTOINCREMENT,
    cafe_id    INTEGER NOT NULL REFERENCES cafes(id) ON DELETE CASCADE,
    name_ar    TEXT NOT NULL DEFAULT '',
    name_en    TEXT NOT NULL DEFAULT '',
    desc_ar    TEXT NOT NULL DEFAULT '',
    desc_en    TEXT NOT NULL DEFAULT '',
    icon       TEXT NOT NULL DEFAULT '',
    sort       INTEGER NOT NULL DEFAULT 0,
    visible    INTEGER NOT NULL DEFAULT 1,
    created_at TEXT NOT NULL,
    updated_at TEXT NOT NULL
);
CREATE INDEX IF NOT EXISTS categories_cafe ON categories(cafe_id, sort);

CREATE TABLE IF NOT EXISTS items (
    id          INTEGER PRIMARY KEY AUTOINCREMENT,
    cafe_id     INTEGER NOT NULL REFERENCES cafes(id) ON DELETE CASCADE,
    category_id INTEGER NOT NULL REFERENCES categories(id) ON DELETE CASCADE,
    name_ar     TEXT NOT NULL DEFAULT '',
    name_en     TEXT NOT NULL DEFAULT '',
    desc_ar     TEXT NOT NULL DEFAULT '',
    desc_en     TEXT NOT NULL DEFAULT '',
    price       REAL,
    old_price   REAL,
    data        TEXT NOT NULL DEFAULT '{}',
    media_id    INTEGER REFERENCES media(id) ON DELETE SET NULL,
    sort        INTEGER NOT NULL DEFAULT 0,
    visible     INTEGER NOT NULL DEFAULT 1,
    available   INTEGER NOT NULL DEFAULT 1,
    featured    INTEGER NOT NULL DEFAULT 1,
    created_at  TEXT NOT NULL,
    updated_at  TEXT NOT NULL
);
CREATE INDEX IF NOT EXISTS items_cafe ON items(cafe_id);
CREATE INDEX IF NOT EXISTS items_category ON items(category_id, sort);

CREATE TABLE IF NOT EXISTS offers (
    id         INTEGER PRIMARY KEY AUTOINCREMENT,
    cafe_id    INTEGER NOT NULL REFERENCES cafes(id) ON DELETE CASCADE,
    text_ar    TEXT NOT NULL DEFAULT '',
    text_en    TEXT NOT NULL DEFAULT '',
    starts_at  TEXT,
    ends_at    TEXT,
    visible    INTEGER NOT NULL DEFAULT 1,
    sort       INTEGER NOT NULL DEFAULT 0,
    created_at TEXT NOT NULL,
    updated_at TEXT NOT NULL
);
CREATE INDEX IF NOT EXISTS offers_cafe ON offers(cafe_id);

CREATE TABLE IF NOT EXISTS stats_daily (
    cafe_id  INTEGER NOT NULL,
    day      TEXT NOT NULL,
    views    INTEGER NOT NULL DEFAULT 0,
    visitors INTEGER NOT NULL DEFAULT 0,
    mobile   INTEGER NOT NULL DEFAULT 0,
    qr       INTEGER NOT NULL DEFAULT 0,
    PRIMARY KEY (cafe_id, day)
) WITHOUT ROWID;

CREATE TABLE IF NOT EXISTS item_stats (
    cafe_id INTEGER NOT NULL,
    item_id INTEGER NOT NULL,
    day     TEXT NOT NULL,
    views   INTEGER NOT NULL DEFAULT 0,
    PRIMARY KEY (item_id, day)
) WITHOUT ROWID;
CREATE INDEX IF NOT EXISTS item_stats_cafe ON item_stats(cafe_id, day);

CREATE TABLE IF NOT EXISTS audit_log (
    id         INTEGER PRIMARY KEY AUTOINCREMENT,
    user_id    INTEGER,
    cafe_id    INTEGER,
    action     TEXT NOT NULL,
    detail     TEXT NOT NULL DEFAULT '',
    ip         TEXT NOT NULL DEFAULT '',
    created_at TEXT NOT NULL
);
CREATE INDEX IF NOT EXISTS audit_created ON audit_log(created_at);
CREATE INDEX IF NOT EXISTS audit_cafe ON audit_log(cafe_id, created_at);

CREATE TABLE IF NOT EXISTS login_attempts (
    id         INTEGER PRIMARY KEY AUTOINCREMENT,
    ip         TEXT NOT NULL,
    username   TEXT NOT NULL,
    ok         INTEGER NOT NULL,
    created_at TEXT NOT NULL
);
CREATE INDEX IF NOT EXISTS login_attempts_ip ON login_attempts(ip, created_at);
CREATE INDEX IF NOT EXISTS login_attempts_user ON login_attempts(username, created_at);
