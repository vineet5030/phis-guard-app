"""Settings from environment variables (never hard-coded keys)."""
import os


def _load_dotenv():
    path = os.path.join(os.path.dirname(os.path.dirname(__file__)), ".env")
    if os.path.exists(path):
        for line in open(path, encoding="utf-8"):
            line = line.strip()
            if line and not line.startswith("#") and "=" in line:
                k, v = line.split("=", 1)
                os.environ.setdefault(k.strip(), v.strip())


_load_dotenv()

SALT = os.environ.get("PHISHGUARD_SALT", "dev-salt-change-me")
NUMVERIFY_KEY = os.environ.get("NUMVERIFY_KEY", "")
VERIPHONE_KEY = os.environ.get("VERIPHONE_KEY", "")
SAFE_BROWSING_KEY = os.environ.get("GOOGLE_SAFE_BROWSING_KEY", "")
VIRUSTOTAL_KEY = os.environ.get("VIRUSTOTAL_KEY", "")
DB_PATH = os.environ.get("PHISHGUARD_DB", "phishguard_backend.db")

LOOKUP_TIMEOUT_S = 1.5          # the brief: answer within 1.5 s, whatever answered by then
CACHE_TTL_S = 24 * 3600         # cached results are reused for a day
# Free-tier limits (requests per minute) so we never get the key banned
RATE_LIMITS = {"numverify": 10, "veriphone": 10, "safe_browsing": 60, "virustotal": 4}
# Weighted vote: the community list counts most
WEIGHTS = {"community": 3.0, "phonenumbers": 1.0, "numverify": 1.5, "veriphone": 1.5,
           "safe_browsing": 3.0, "virustotal": 2.0, "url_rules": 1.0}
