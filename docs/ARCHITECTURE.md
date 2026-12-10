# How PhishGuard works

## The flow (same idea as Airtel's notes, moved onto the phone)

```
Incoming call / SMS / email notification / chat link
        │
        ▼
Android hook (androidMain)                       ← Kotlin
  CallScreeningService · SMS receiver · notification listener
        │  CallInfo / SmsInfo / EmailInfo / URL
        ▼
PhishGuardEngine (commonMain, no network)         ← Kotlin, < 5 ms
  1. TextNormalizer: undo look-alike letters, invisible characters
  2. Analyzers produce Signals (each = weight + reason)
     calls · sms · email · links · blocklist
  3. ScoringEngine: score = sigmoid(BIAS + Σ weights)
        │
        ▼
Verdict: ALLOW (<0.50) · WARN (0.50–0.85) · BLOCK (≥0.85) + reasons + time taken
        │
        ▼
Action: reject call · warning notification · Activity log
        │
        ▼
Feedback: "Block sender" / "Not spam" → blocklist (later: train weights in ml/)
```

## Languages, and why

| Part | Language | Why |
|---|---|---|
| App, UI, all detection | **Kotlin** | Android's own language. Runs natively on ART; Compose Multiplatform lets the *same* UI run on Windows. A check is plain string/hash work: microseconds. |
| Training the weights (next) | **Python** | Best ML tools (scikit-learn, XGBoost). Training happens on a PC; only the learned numbers ship in the app. |
| Shared reputation server (later) | **Go** | Fast and cheap at many requests, like Airtel's decision services. Optional and never in the 5 ms path. |
| Heavy on-device ML (only if needed) | **C++ via NDK / TensorFlow Lite** | Only worth it for a neural text model. Today's engine doesn't need it. |

## The 5 ms promise: what's realistic

- ✅ **Our decision** (the engine) takes about 0.05–0.5 ms on a phone. `EngineTest` fails
  the build if any check takes 5 ms or more.
- ✅ No network in the decision path. A cloud lookup takes 50–300 ms on mobile data,
  so it can only ever be an *extra* background check.
- ⚠️ Android itself adds time we don't control (waking the service, reading contacts).
  The call still gets screened before it rings; Android allows several seconds.

## Honest limits of an app (vs Airtel's network)

| Airtel can… | An Android app can… |
|---|---|
| See call patterns across millions of users | Only see calls to *this* phone (crowd reports need the backend) |
| Block SMS in the network | **Warn** about SMS. Hiding/deleting needs PhishGuard to be the default SMS app (possible later). |
| Read full email headers | Read the mail app's notification (sender name, subject, preview). Full SPF/DKIM checks need a Gmail sign-in (later). |
| Block links at DNS for every app | Warn about links in SMS, email and chat notifications. A local VPN-based DNS filter is possible later. |
| Scan WhatsApp | Same as us: only what's in the notification. |

Calls from saved contacts are never blocked; Android doesn't even ask screening apps about most of them.
