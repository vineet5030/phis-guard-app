# Project — PhishGuard

Android app that stops phishing/scam **calls, SMS, email and links**, inspired by
Airtel's network spam shield (project file "Airtel's AI-powered Spam and Fraud.md").

## Goals (from vineet, 2026-12-09)
- Folders organized by app feature; a `ui/` folder split into small unit-by-unit files for easy customization.
- First test the UI as an **APK on a real Android phone**, then preview it on **Windows 11**.
- Decisions in about **5 ms** → all scoring runs on the device, no network in the hot path.

## Stack
- Kotlin Multiplatform + Compose Multiplatform: one UI codebase → Android APK + Windows desktop window.
- Android services (Kotlin): CallScreeningService, SMS receiver, notification listener for email apps.
- Python (later, `ml/`): offline training of signal weights. Go (later, `backend/`): shared reputation service.

## Layout
- `composeApp/src/commonMain/.../core` — models (Channel, RiskTier, Signal, Verdict)
- `.../features/{calls,sms,email,links,scoring,blocklist,threatlog,settings}` — detection logic
- `.../ui/{theme,components,screens,navigation,strings}` — UI pieces
- `.../data/demo` — demo events for the preview
- `composeApp/src/androidMain` — phone-only services; `src/desktopMain` — Windows preview entry
