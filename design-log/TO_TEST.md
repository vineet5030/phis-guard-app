# TO_TEST - Implemented, to validate

## PhishGuard v0.1 (2026-12-09)
- [ ] Gradle sync in Android Studio (AGP 8.13.0 / Kotlin 2.2.20 / Compose MP 1.9.0 / Gradle 8.14.3); fix any compile errors
- [ ] `:composeApp:desktopTest` green (EngineTest incl. <5 ms check)
- [ ] `:composeApp:run` opens Windows preview, demo data visible, all 4 tabs work
- [ ] `assembleDebug` APK installs on vineet's phone; permissions flow (call role, SMS, notification access, restricted settings)
- [ ] Real phone: unknown call screened; scam SMS warning; OTP-during-call warning
