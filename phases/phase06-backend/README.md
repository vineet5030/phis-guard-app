# Phase 6: PhishGuard backend (FastAPI, Python)

```
cd phase06-backend
pip install -r requirements.txt
copy .env.example .env        (then add any API keys you have; all are optional)
uvicorn app.main:app --port 8000
```
Open http://localhost:8000/docs to try every endpoint. Tests: `python -m pytest -q`.

| Endpoint | What it does |
|---|---|
| `GET /health` | OK + which API keys are set |
| `POST /check/number` | Community list (weight 3) + phonenumbers + Numverify + Veriphone in parallel, 1.5 s timeout, weighted vote, cached 24 h |
| `POST /check/link` | URL rules + Google Safe Browsing + VirusTotal, same vote and cache |
| `POST /check/file` | SHA-256 only (never the file) → VirusTotal |
| `POST /report` | "spam" / "not spam" report; number stored only as a salted hash; region is optional city/district |
| `GET /sync?since=` | Shared spam list changes (hashes + scores) for the phone's local list |
| `GET /stats` | Aggregated counts for the dashboard |

How the phone uses it: the call is decided on the phone first (allowed if unknown). After the call
the app sends the number to `/check/number` in the background and saves the answer in its cache,
so the next call from that number uses it. With the backend stopped, the app works the same,
just without the extra lookup. Keys live only in `.env` (git-ignored), never in code.

Free API keys: Numverify (apilayer.com), Veriphone (veriphone.io), Google Safe Browsing (Google Cloud
console), VirusTotal (virustotal.com). Respect their free limits: `config.RATE_LIMITS`.
