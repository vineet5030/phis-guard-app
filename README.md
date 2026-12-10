# PhishGuard

An Android app that catches scam **calls, SMS, emails and links** right on the phone,
inspired by Airtel's network spam shield. The same UI also opens as a phone-sized
window on **Windows 11** so you can look at it without a phone.

- Every decision runs **on the device**, with no internet, in **well under 5 ms**
  (typically 0.05–0.5 ms). A test checks this.
- Explains *why* something is risky (e.g. "Link pretends to be SBI but isn't their site").
- English, Hinglish and Hindi scam phrases built in.

➡ **First time? Read [docs/SETUP_WINDOWS.md](docs/SETUP_WINDOWS.md)**: what to install
and how to get the APK onto your phone.

## Where things are

```
composeApp/src/
├── commonMain/kotlin/com/phishguard/      ← shared by phone + Windows
│   ├── core/            Models.kt (Verdict, Signal…), Platform.kt
│   ├── features/
│   │   ├── calls/       CallAnalyzer: spoofed IDs, 140-series, one-ring scams, block list
│   │   ├── sms/         SmsAnalyzer: scam text, fake senders, OTP-during-call guard
│   │   ├── email/       EmailAnalyzer: SPF/DKIM/DMARC, fake brand senders, bad attachments
│   │   ├── links/       UrlAnalyzer + BrandRegistry: fake bank sites, short links, punycode
│   │   ├── scoring/     PhishGuardEngine (entry point), ScoringEngine, Thresholds,
│   │   │                TextNormalizer (look-alike letters), ScamLexicon (phrases)
│   │   ├── blocklist/   numbers/domains you block or trust
│   │   ├── threatlog/   the Activity history
│   │   └── settings/    on/off switches
│   ├── ui/                                   ← one small file per piece, grouped by screen
│   │   ├── theme/       Colors, Type, Dimens, PhishGuardTheme (Material 3 dark)
│   │   ├── strings/     Strings.kt (every word on screen, ready to translate)
│   │   ├── model/       ProtectionUnit, UnitCatalog (the unit cards), LogFilter
│   │   ├── navigation/  Tab (bottom tabs), SystemBack (Android back gesture)
│   │   ├── components/
│   │   │   ├── common/    GlassCard, NeonPill, GlowIcon, NeonSwitch, DotLine, SectionHeader…
│   │   │   ├── topbar/    AppTopBar, BrandLogo, LiveDot
│   │   │   ├── bottombar/ PgBottomBar (Material 3 navigation bar)
│   │   │   ├── home/      HeroStatusCard, RadarSweep, HomeUnitCard
│   │   │   ├── shield/    DefenseRing, DefenseSummaryCard, QuickScanCard, UnitTile
│   │   │   ├── logs/      LogSearchField, LogFilterChips, LogSummaryStrip, LogRow, LogStyle
│   │   │   ├── settings/  ProfileCard, SettingsGroup, SettingsRow
│   │   │   └── verdict/   VerdictPanel, ScoreMeter, ReasonList, EventDetailSheet
│   │   ├── screens/     home/, logs/, shield/, settings/  (one screen each)
│   │   └── App.kt       puts it all together
│   ├── data/demo/       DemoData: sample scams for the preview
│   └── data/storage/    LocalData + Codec: saves settings, lists, feedback and the log on the device
├── androidMain/         phone-only: MainActivity, call screening service,
│                        SMS receiver, mail/chat notification listener, alerts
├── desktopMain/         main.kt: the Windows 11 preview window (saves to %APPDATA%\PhishGuard)
├── commonTest/          EngineTest (scam/safe examples + 5 ms speed test), LocalDataTest, TestCenterSamplesTest
└── desktopTest/         ScreenshotTest (every screen → build/screenshots/*.png), StorageAndQrTest
docs/                    setup, architecture & languages, roadmap, ANDROID_PLAY_POLICY.md
ml/                      (next) Python training of the scoring weights
backend/                 (later) Go reputation service shared by all users
```

## Customizing the UI

| Want to change… | Edit |
|---|---|
| Colours | `ui/theme/Colors.kt` |
| Text sizes | `ui/theme/Type.kt` |
| Spacing, corner roundness | `ui/theme/Dimens.kt` |
| Any wording (or translate to Hindi) | `ui/strings/Strings.kt` |
| How a card/pill/icon looks everywhere | `ui/components/common/GlassCard.kt`, `NeonPill.kt`, `GlowIcon.kt` |
| Tabs at the bottom | `ui/navigation/Tab.kt` |
| Protection unit cards (names, colours, stats) | `ui/model/UnitCatalog.kt` |
| Log badges ("URL BLOCKED"…) | `ui/components/logs/LogStyle.kt` |
| How strict detection is | `features/scoring/Thresholds.kt` |
| Add a scam phrase | `features/scoring/ScamLexicon.kt` |
| Add a bank/brand to protect | `features/links/BrandRegistry.kt` |
