# What is not finished (be honest if asked)

| Item | Status |
|---|---|
| Language rule | The phone app is Kotlin; a Java version is being made from `JAVA_CONVERSION_PROMPT.md`. Backend/ML are Python, dashboard React, Firebase JS. |
| Number model data | Trained on synthetic number profiles only; needs consented real call logs. |
| Backend in the app | The FastAPI backend works and is tested, but the Android app does not call it yet. |
| Firebase sync | Rules, function and dashboard are ready; not deployed; app side not wired (see `ANDROID_SYNC.md`). |
| Email | Gmail/WhatsApp notifications are checked in the app; full Gmail API sign-in exists only as the Python reference (phase 9). |
| Onboarding (phase 10) | Permissions are requested from Settings; no guided 3-minute setup flow yet. |
| Multi-phone multi-hour test (phase 12) | Plan, templates and scripts ready; not run on 3–4 phones yet. |
| Phase 13 (Rust/C++) | Not started: only if organizers approve. |
| Phase 14 (MuRIL/IndicBERT, voice warnings, FCM alerts) | Not started; the current text model already handles Hindi/Hinglish script. |
| Signed release | Script ready (`scripts\make_release.bat`); the phone still has the debug build so its logs are kept. |
