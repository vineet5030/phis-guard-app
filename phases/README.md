# PhishGuard AI: all 15 phases (what is where)

The Android app itself (Kotlin, being converted to Java) is in `PhishGuard-kotlin-source`.
This folder holds everything else, in allowed languages: Python, JavaScript/React, HTML/CSS.

| Phase | What | Where | Status |
|---|---|---|---|
| 1 | App structure and UI | app source (`composeApp/`) | Done in Kotlin; Java conversion via `JAVA_CONVERSION_PROMPT.md` |
| 2 | Call screening: block list → contacts, fail-open | app `features/calls/` | Done, tested with real calls |
| 3 | SQLite list + in-memory index + Bloom filter, stats, benchmark | app `features/numbers/` | Done: 0.56 ms average on the phone with 100,000 numbers |
| 4 | Dataset builder: masking, hashing, dedup, 80/20 split, report | `ml/build_dataset.py` | Done, 7 tests |
| 5 | AI number model: Random Forest vs XGBoost, thresholds, stage 4 | `ml/train_number_model.py`, `ml/NUMBER_MODEL_REPORT.md` | Done (synthetic data), in the app |
| 6 | FastAPI backend: /check/number, /check/link, /check/file, /report, /sync, /health | `phase06-backend/` | Done, 8 tests; app does not call it yet |
| 7 | Firebase: anonymous auth, schema rules, aggregation, sync design | `phase07-firebase/` | Ready to deploy; app side in `ANDROID_SYNC.md` |
| 8 | SMS + WhatsApp warnings, message AI in English/Hindi/Hinglish | app `features/sms`, `features/scoring`, `ml/train_text_model.py` | Done: 13/13 pack samples; held-out 82.6% caught, 0.3% false alarms |
| 9 | Email: SPF/DKIM/DMARC, links, attachment hashes, AI text check | `phase09-email/` (Python reference) | Done as reference, 3 tests; app reads Gmail notifications |
| 10 | Onboarding, permission health, demo mode | app Settings › Demo mode, Protection status | Demo mode done (12/12, 13/13); guided onboarding not built |
| 11 | React dashboard: counters, trends, breakdowns, map, demo button | `phase11-dashboard/` | Done; runs live (Firestore) or in labelled demo mode |
| 12 | Tests + multi-hour test plan + results table | `phase12-testing/` | 70 app tests pass; phone run plan and templates ready |
| 13 | Rust / C++ / C# upgrades | — | Not started: only if organizers approve |
| 14 | MuRIL/IndicBERT model, voice warnings, scam-wave alerts | — | Not started |
| 15 | Signed APK + SHA-256, download page, demo checklist, slides, Q&A | `phase15-release/`, `scripts/make_release.bat` | Ready; run the scripts to fill in the real hash |

Quick start on the PC:
```
cd phase06-backend   && pip install -r requirements.txt && python -m pytest -q && uvicorn app.main:app --port 8000
cd phase11-dashboard && npm install && npm run dev
cd phase09-email     && python email_check.py
```
Study guide for the presentation: `docs/PRESENTATION_GUIDE.md` in the app source folder.
