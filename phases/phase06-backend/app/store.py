"""SQLite: community reports, per-number scores and the lookup cache. Numbers are stored only as salted hashes."""
import hashlib
import json
import sqlite3
import threading
import time

from . import config

_lock = threading.Lock()


def number_hash(normalised: str) -> str:
    return hashlib.sha256((config.SALT + normalised).encode()).hexdigest()[:32]


class Store:
    def __init__(self, path: str = None):
        self.db = sqlite3.connect(path or config.DB_PATH, check_same_thread=False)
        self.db.executescript("""
            CREATE TABLE IF NOT EXISTS reports(id INTEGER PRIMARY KEY, number_hash TEXT, prefix TEXT, kind TEXT,
                channel TEXT, scam_type TEXT, language TEXT, region TEXT, created_at REAL);
            CREATE INDEX IF NOT EXISTS reports_hash ON reports(number_hash);
            CREATE TABLE IF NOT EXISTS scores(number_hash TEXT PRIMARY KEY, prefix TEXT, score REAL, spam_reports INTEGER,
                not_spam_reports INTEGER, updated_at REAL);
            CREATE TABLE IF NOT EXISTS cache(key TEXT PRIMARY KEY, value TEXT, saved_at REAL);
        """)

    # ---- reports and community scores
    def add_report(self, number_hash: str, prefix: str, kind: str, channel: str, scam_type: str, language: str, region: str):
        with _lock:
            self.db.execute("INSERT INTO reports(number_hash,prefix,kind,channel,scam_type,language,region,created_at) VALUES(?,?,?,?,?,?,?,?)",
                            (number_hash, prefix, kind, channel, scam_type, language, region, time.time()))
            self._rescore(number_hash, prefix)
            self.db.commit()

    def _rescore(self, h: str, prefix: str):
        spam, ok = self.db.execute("SELECT SUM(kind='spam'), SUM(kind='not_spam') FROM reports WHERE number_hash=?", (h,)).fetchone()
        spam, ok = spam or 0, ok or 0
        # same curve as the app: 1 report 0.75, 2 → 0.88, 3+ → 0.95; each "not spam" cancels one
        net = spam - ok
        score = 0.0 if net <= 0 else (0.75 if net == 1 else 0.88 if net == 2 else 0.95)
        self.db.execute("INSERT OR REPLACE INTO scores VALUES(?,?,?,?,?,?)", (h, prefix, score, spam, ok, time.time()))

    def community(self, h: str):
        row = self.db.execute("SELECT score, spam_reports, not_spam_reports FROM scores WHERE number_hash=?", (h,)).fetchone()
        return None if row is None else {"score": row[0], "spam_reports": row[1], "not_spam_reports": row[2]}

    def shared_list(self, since: float = 0.0, min_score: float = 0.5):
        rows = self.db.execute("SELECT number_hash, prefix, score, spam_reports, updated_at FROM scores WHERE updated_at>? AND score>=? "
                               "ORDER BY updated_at", (since, min_score)).fetchall()
        return [{"number_hash": r[0], "prefix": r[1], "score": r[2], "reports": r[3], "updated_at": r[4]} for r in rows]

    def stats(self):
        q = self.db.execute
        return {"reports": q("SELECT COUNT(*) FROM reports").fetchone()[0],
                "numbers_scored": q("SELECT COUNT(*) FROM scores WHERE score>=0.5").fetchone()[0],
                "by_scam_type": dict(q("SELECT scam_type, COUNT(*) FROM reports GROUP BY scam_type").fetchall()),
                "by_language": dict(q("SELECT language, COUNT(*) FROM reports GROUP BY language").fetchall()),
                "by_region": dict(q("SELECT region, COUNT(*) FROM reports WHERE region!='' GROUP BY region").fetchall())}

    # ---- cache
    def cache_get(self, key: str):
        row = self.db.execute("SELECT value, saved_at FROM cache WHERE key=?", (key,)).fetchone()
        if row and time.time() - row[1] < config.CACHE_TTL_S:
            return json.loads(row[0])
        return None

    def cache_put(self, key: str, value):
        with _lock:
            self.db.execute("INSERT OR REPLACE INTO cache VALUES(?,?,?)", (key, json.dumps(value), time.time()))
            self.db.commit()
