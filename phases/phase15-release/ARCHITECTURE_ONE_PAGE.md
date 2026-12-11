# PhishGuard AI: architecture on one page

```
 PHONE (offline, < 10 ms)                                   OPTIONAL ONLINE PARTS
 ┌────────────────────────────────────────────┐           ┌──────────────────────────────┐
 │ Call ─► CallScreeningService               │  after    │ FastAPI backend (phase 6)     │
 │   1 block list ─► reject                   │  the call │  /check/number: community +   │
 │   2 contacts ─► allow                      │ ────────► │  libphonenumber + Numverify/  │
 │   3 local spam list (SQLite→memory+Bloom)  │  (hash)   │  Veriphone, 1.5 s, weighted   │
 │   4 AI number model (Random Forest)        │ ◄──────── │  /check/link: Safe Browsing + │
 │     ≥85% reject · 50–85% warn · <50% allow │  cached   │  VirusTotal  · /report · /sync│
 │   error ─► allow                           │           └──────────────────────────────┘
 │ SMS / WhatsApp notif / Gmail notif / link  │           ┌──────────────────────────────┐
 │   rules (phrases, links, sender) +         │  reports  │ Firebase (phase 7)            │
 │   AI text model (logistic regression)      │ ────────► │  anonymous auth, schema rules │
 │   ─► warning notification + reason         │ ◄──────── │  function → shared_scores     │
 │ Logs · stats · Demo mode · settings        │  sync     └──────────────┬───────────────┘
 └────────────────────────────────────────────┘                          ▼
 PC: Python ml/ ─ build_dataset → train models → weights compiled into the app    React dashboard (phase 11)
```

**Privacy:** decisions are made on the phone. Only salted number hashes, URL/file hashes and anonymous
report fields (type, channel, scam type, language, optional city) ever leave it, and only when online
features are turned on.

**Reliability:** fail-open on every error, no network on the call path, lists in memory, models
compiled in (no download, nothing unverified loaded).
