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
│   ├── ui/                                   ← one small file per piece
│   │   ├── theme/       Colors.kt, Type.kt, Dimens.kt, PhishGuardTheme.kt
│   │   ├── strings/     Strings.kt (every word on screen, ready to translate)
│   │   ├── components/  PgCard, PgButton, PgIcon, ShieldBadge, StatusHero, StatTile,
│   │   │                RiskBadge, ChannelBubble, ThreatRow, ScoreMeter, ReasonList,
│   │   │                VerdictPanel, EventDetailDialog, ProtectionToggle,
│   │   │                PermissionCard, FilterPills, SpeedCard, EmptyState, BottomBar
│   │   ├── screens/     HomeScreen, ActivityScreen, CheckScreen, SettingsScreen
│   │   ├── navigation/  Tab.kt (bottom tabs)
│   │   └── App.kt       puts it all together
│   └── data/demo/       DemoData: sample scams for the preview
├── androidMain/         phone-only: MainActivity, call screening service,
│                        SMS receiver, mail/chat notification listener, alerts
├── desktopMain/         main.kt: the Windows 11 preview window
└── commonTest/          EngineTest: scam/safe examples + the 5 ms speed test
docs/                    setup, architecture & languages, roadmap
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
| How a card/button looks everywhere | `ui/components/PgCard.kt`, `PgButton.kt` |
| Tabs at the bottom | `ui/navigation/Tab.kt` |
| How strict detection is | `features/scoring/Thresholds.kt` |
| Add a scam phrase | `features/scoring/ScamLexicon.kt` |
| Add a bank/brand to protect | `features/links/BrandRegistry.kt` |
