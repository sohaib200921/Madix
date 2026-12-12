<?php
declare(strict_types=1);

/** Thin PDO wrapper for the SQLite database. Column names are never user input. */
final class Db
{
    public const SCHEMA_VERSION = 2;
    private static ?PDO $pdo = null;

    public static function path(): string
    {
        return App::storage('db/app.sqlite');
    }

    public static function pdo(): PDO
    {
        if (self::$pdo === null) {
            $pdo = new PDO('sqlite:' . self::path(), null, null, [
                PDO::ATTR_ERRMODE            => PDO::ERRMODE_EXCEPTION,
                PDO::ATTR_DEFAULT_FETCH_MODE => PDO::FETCH_ASSOC,
                PDO::ATTR_TIMEOUT            => 10,
            ]);
            $pdo->exec('PRAGMA journal_mode = WAL');
            $pdo->exec('PRAGMA foreign_keys = ON');
            $pdo->exec('PRAGMA busy_timeout = 8000');
            $pdo->exec('PRAGMA synchronous = NORMAL');
            self::$pdo = $pdo;
            self::migrate();
        }
        return self::$pdo;
    }

    public static function migrate(): void
    {
        $pdo = self::$pdo;
        $has = $pdo->query("SELECT name FROM sqlite_master WHERE type='table' AND name='meta'")->fetchColumn();
        $version = 0;
        if ($has) {
            $version = (int) ($pdo->query("SELECT value FROM meta WHERE key='schema_version'")->fetchColumn() ?: 0);
        }
        if ($version >= self::SCHEMA_VERSION) {
            return;
        }
        $pdo->exec('BEGIN IMMEDIATE');
        try {
            if ($version < 1) {
                $pdo->exec((string) file_get_contents(APP_ROOT . '/app/schema.sql'));
            }
            if ($version < 2) {
                // café addresses: a subdomain of the platform's domains or the café's own domain (see Domains)
                $pdo->exec("CREATE TABLE IF NOT EXISTS domains (
                    id         INTEGER PRIMARY KEY AUTOINCREMENT,
                    cafe_id    INTEGER NOT NULL UNIQUE REFERENCES cafes(id) ON DELETE CASCADE,
                    host       TEXT NOT NULL UNIQUE COLLATE NOCASE,
                    kind       TEXT NOT NULL DEFAULT 'custom',
                    www        INTEGER NOT NULL DEFAULT 0,
                    state      TEXT NOT NULL DEFAULT 'pending',
                    stage      TEXT NOT NULL DEFAULT 'dns',
                    message    TEXT NOT NULL DEFAULT '',
                    tries      INTEGER NOT NULL DEFAULT 0,
                    next_at    TEXT,
                    checked_at TEXT,
                    active_at  TEXT,
                    manual     INTEGER NOT NULL DEFAULT 0,
                    created_at TEXT NOT NULL,
                    updated_at TEXT NOT NULL
                )");
                $pdo->exec('CREATE INDEX IF NOT EXISTS domains_next ON domains(next_at)');
                // the earlier single "custom domain" field becomes an address waiting for its check
                $now = date('Y-m-d H:i:s');
                $ins = $pdo->prepare("INSERT OR IGNORE INTO domains(cafe_id, host, kind, www, state, stage, next_at, created_at, updated_at)
                                      VALUES(?, ?, 'custom', 0, 'pending', 'dns', ?, ?, ?)");
                foreach ($pdo->query("SELECT id, custom_domain FROM cafes WHERE custom_domain IS NOT NULL AND custom_domain <> ''")->fetchAll() as $c) {
                    $ins->execute([(int) $c['id'], strtolower((string) $c['custom_domain']), $now, $now, $now]);
                }
                $pdo->exec('UPDATE cafes SET custom_domain = NULL');
            }
            $st = $pdo->prepare("INSERT INTO meta(key, value) VALUES('schema_version', ?)
                                 ON CONFLICT(key) DO UPDATE SET value = excluded.value");
            $st->execute([(string) self::SCHEMA_VERSION]);
            $pdo->exec('COMMIT');
        } catch (Throwable $e) {
            $pdo->exec('ROLLBACK');
            throw $e;
        }
    }

    public static function run(string $sql, array $params = []): PDOStatement
    {
        $st = self::pdo()->prepare($sql);
        $st->execute($params);
        return $st;
    }

    public static function all(string $sql, array $params = []): array
    {
        return self::run($sql, $params)->fetchAll();
    }

    public static function one(string $sql, array $params = []): ?array
    {
        $row = self::run($sql, $params)->fetch();
        return $row === false ? null : $row;
    }

    public static function val(string $sql, array $params = [])
    {
        $v = self::run($sql, $params)->fetchColumn();
        return $v === false ? null : $v;
    }

    public static function exec(string $sql, array $params = []): int
    {
        return self::run($sql, $params)->rowCount();
    }

    public static function insert(string $table, array $row): int
    {
        $cols = array_keys($row);
        $sql = 'INSERT INTO ' . $table . ' (' . implode(', ', $cols) . ') VALUES ('
             . implode(', ', array_fill(0, count($cols), '?')) . ')';
        self::run($sql, array_values($row));
        return (int) self::pdo()->lastInsertId();
    }

    public static function update(string $table, array $row, string $where, array $params = []): int
    {
        if (!$row) {
            return 0;
        }
        $set = implode(', ', array_map(static fn ($c) => $c . ' = ?', array_keys($row)));
        return self::exec('UPDATE ' . $table . ' SET ' . $set . ' WHERE ' . $where,
            array_merge(array_values($row), $params));
    }

    /** Runs $fn inside a transaction (nested calls join the outer one). */
    public static function tx(callable $fn)
    {
        $pdo = self::pdo();
        if ($pdo->inTransaction()) {
            return $fn();
        }
        $pdo->exec('BEGIN IMMEDIATE');
        try {
            $r = $fn();
            $pdo->exec('COMMIT');
            return $r;
        } catch (Throwable $e) {
            if ($pdo->inTransaction()) {
                $pdo->exec('ROLLBACK');
            }
            throw $e;
        }
    }

    public static function meta(string $key, $default = null)
    {
        $v = self::val('SELECT value FROM meta WHERE key = ?', [$key]);
        return $v === null ? $default : $v;
    }

    public static function setMeta(string $key, string $value): void
    {
        self::exec('INSERT INTO meta(key, value) VALUES(?, ?) ON CONFLICT(key) DO UPDATE SET value = excluded.value',
            [$key, $value]);
    }

    /** Consistent snapshot of the database into $target (used by backups). */
    public static function snapshot(string $target): void
    {
        if (is_file($target)) {
            unlink($target);
        }
        self::pdo()->exec('VACUUM INTO ' . self::pdo()->quote($target));
    }
}
