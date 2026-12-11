# PhishGuard AI: presentation and study guide

Read this the night before. It explains what the app does, how each part works, where the
code is, the honest numbers, and answers to the questions judges usually ask.

---

## 1. The one-minute pitch

> Scam calls and phishing messages cause huge losses to people in India every year. PhishGuard AI is an
> Android app that checks every incoming call, SMS, WhatsApp notification and email **on the
> phone itself, with no internet, in under 10 milliseconds**, before the call even rings.
> It combines your own block list and contacts, a local spam list, and **two trained AI models**:
> one for phone numbers and one for message text in English, Hindi and Hinglish. It tells you
> *why* something is risky in plain words. Your contacts and messages never leave the phone.

Three things to stress:
1. **Fast and offline**: average call decision 0.56 ms on a real phone with a 100,000-number list.
2. **Real AI, honestly measured**: trained in Python, tested only on data it never saw.
3. **Privacy by design**: no Truecaller, no scraped data, nothing uploaded (India's DPDP Act).

---

## 2. How it works (architecture)

```
             ┌──────────────────────── Android phone (all offline) ────────────────────────┐
 Incoming    │  CallScreeningService ──► Call pipeline (CallPipeline.kt)                     │
 call  ─────►│     1 Block list ─► REJECT                                                    │
             │     2 Saved contact ─► ALLOW                                                  │
             │     3 "Not spam" list ─► ALLOW                                                │
             │     4 Local spam list (SQLite → in-memory index + Bloom filter) ─► its score  │
             │     5 AI number model (Random Forest) + safety rules ─► score                 │
             │        ≥ 85% reject (Auto-Drop) · 50–85% warn · < 50% allow                   │
             │     any error ─► ALLOW (a bug must never block a real call)                   │
 SMS  ──────►│  SmsReceiver ──────────┐                                                      │
 WhatsApp /  │  NotificationListener ─┼─► rules (ScamLexicon, UrlAnalyzer) + AI text model   │
 Gmail notif │                        │    ─► warning notification with the reason          │
 Link / QR ─►│  Quick Scan ───────────┘                                                      │
             │  Logs, stats, Demo mode, Settings (Compose UI)                                │
             └───────────────────────────────────────────────────────────────────────────────┘
 PC (Python): ml/build_dataset.py ─► ml/out/*.csv ─► train_text_model.py / train_number_model.py
              ─► generated Kotlin weight files compiled into the app
```

**Tech:** Kotlin Multiplatform + Compose Multiplatform (one codebase: the Android app and a
Windows preview), SQLite, Python + scikit-learn + XGBoost for training.

**Why the AI runs on the phone:** no network delay, works in villages with weak signal, and no
private data is sent anywhere. The trained models are exported as numbers (weights / decision
trees) inside the app, so no ML library is needed on the phone.

---

## 3. What each phase built

| Phase | What it does | Proof |
|---|---|---|
| 1 UI | Home, Logs, Shield, Settings screens, dark neon design | Screenshots, runs on phone |
| 2 Call screening | Android's call-screening role; block list → contacts → allow; fail-open | Real calls on the phone: contact 0.7–1.2 ms, unknown 2–6 ms |
| 3 Local store + speed | SQLite spam list loaded into a sorted array + Bloom filter; stats screen; benchmark | 100,000 numbers: average call check **0.56 ms**, worst 1.1 ms on the phone |
| 4 Dataset builder | One command builds train/test CSVs, masks and hashes numbers, removes duplicates, 80/20 split by sender before training | `python ml/build_dataset.py`; 7 tests |
| 5 AI number model | Random Forest vs XGBoost, cross-validation, thresholds from the precision-recall curve, exported as trees, call stage 4 | ~0.005–0.01 ms per call; report in `ml/NUMBER_MODEL_REPORT.md` |
| 8 Message protection | SMS receiver, WhatsApp/Gmail notification reader (text only), AI text model + rules in English/Hindi/Hinglish | All 13 pack samples right; held-out test below |
| 10 Demo mode | Settings › Demo mode runs the 12 demo numbers and 13 sample messages, showing stage, decision, score, reason, time | `DemoRunTest` |
| 15 Release | Signed release APK + SHA-256 (`scripts/make_release.bat`) | `release/PhishGuard-AI.apk.sha256.txt` |

Not built (say so if asked): the online backend (phase 6), Firebase community sync and the
dashboard (7, 11), Gmail API sign-in (9), multi-phone multi-hour test (12), Rust/C++ engines (13),
MuRIL/IndicBERT (14). The app is designed so these plug in later; everything shown works offline today.

---

## 4. The code you should be able to point to

All app code is in `composeApp/src/`. `commonMain` is shared; `androidMain` is phone-only.

| File | What to say about it |
|---|---|
| `androidMain/.../features/calls/PhishCallScreeningService.kt` | Android calls this for every incoming call **before it rings**. It runs the pipeline and tells Android: reject, or let it ring (with a warning notification). |
| `commonMain/.../features/calls/CallPipeline.kt` | The 5-stage decision in order, timed in microseconds. Wrapped in try/catch: any error allows the call. |
| `commonMain/.../features/numbers/NumberIndex.kt` | Local spam list in memory: numbers packed into 64-bit codes in one sorted array (binary search) plus a Bloom filter that answers "definitely not on the list" almost instantly. |
| `androidMain/.../features/numbers/SqliteNumberStore.kt` | The SQLite database that saves the list; loaded into memory at start-up. |
| `commonMain/.../features/calls/NumberModel.kt` | The AI number model: walks 40 decision trees and averages them. Also explains the score by testing which feature pushed it up. |
| `commonMain/.../features/scoring/TextModel.kt` | The AI text model: turns a message into word and character patterns, hashes them, and applies the trained logistic-regression weights. |
| `commonMain/.../features/scoring/ScamLexicon.kt` | Scam phrases in English, Hinglish and Hindi with weights (KYC, digital arrest, lottery, fees, OTP...). |
| `commonMain/.../features/links/UrlAnalyzer.kt` | Link checks: fake bank look-alike domains, http links, shorteners, IP addresses. |
| `commonMain/.../features/sms/SmsAnalyzer.kt` | Combines rule signals + AI vote into one score for a message. |
| `androidMain/.../features/sms/SmsReceiver.kt` | Receives each SMS as it arrives and shows a warning if risky. |
| `androidMain/.../features/email/MailNotificationListener.kt` | Reads only the text of WhatsApp / Gmail notifications (no account access) and warns. |
| `commonMain/.../data/demo/DemoRun.kt` | Demo mode: runs the competition's demo data through the real pipeline with separate made-up lists. |
| `ml/build_dataset.py` | Phase 4 dataset builder. |
| `ml/train_text_model.py`, `ml/train_number_model.py` | Training scripts; they write `TextModelWeights.kt` / `NumberModelWeights.kt`. |

**How a score is made (rules):** each warning sign has a weight (e.g. "Threatens arrest" 1.5).
The weights are added up with a starting value of −3 and passed through the logistic (sigmoid)
function, giving 0–100%. **The AI text model** adds its own vote (its log-odds × 1.2). On its own,
the AI can raise a warning but not block: blocking needs the rules to agree, which keeps false blocks rare.

---

## 5. The AI models in simple words

### Text model (SMS / WhatsApp / email)
- **Type:** logistic regression on hashed word pairs and 3–5 letter chunks (works for Hindi too).
- **Data:** public SMS Spam Collection (UCI) + Indian scam and normal messages written for this
  project (tagged synthetic) + the competition samples. 5,293 messages after removing 430 duplicates.
- **Test:** 1,054 messages it never saw, split by sender/template so copies of one scam can't be
  in both training and test.

| Text model alone | Accuracy | Precision | Recall (spam caught) | False alarms |
|---|---|---|---|---|
| All test messages | 97.9% | 96.0% | 87.7% | 0.5% (5 of 916) |
| Whole app check (rules + AI) | 97.4% | 97.4% | 82.6% | **0.3% (3 of 916), none blocked** |

### Number model (calls)
- **Type:** Random Forest, 40 trees; compared with XGBoost (almost the same scores; RF chosen because it
  exports as plain trees that run in microseconds with no library).
- **Features:** line type (mobile / landline / toll-free / 140 telemarketing / foreign), calls per hour,
  people called, average call length, share of night calls, share called back, spam reports.
  **Never the block list.** Unknown values are −1 and the model was trained to handle them.
- **Data:** 3,000 number profiles, **all synthetic** (no consented real call logs yet). Be upfront about this.

| Number model (test set, 600) | Accuracy | Precision | Recall | False alarms |
|---|---|---|---|---|
| Behaviour known | 99.3% | 99.2% | 99.2% | 0.5% |
| First call (line type only) | 88.2% | 94.2% | 74.9% | 3.0% |
| At the 85% reject line | 96.7% | 100% | 91.6% | **0%** |

**Thresholds:** from the precision-recall curve. Reject at 85% because there precision is 100%
on the test set (no real caller blocked); warn from 50% where recall is high but the user decides.

---

## 6. Demo script (5 minutes)

1. Open the app → **Home**: protection status, counters.
2. **Settings › Demo mode › Run demo**: "12 of 12 calls and 13 of 13 messages gave the expected result."
   Scroll: block list → REJECT, saved contact → ALLOW, community list → REJECT 95%,
   140 series → AI REJECT with reasons, normal number → ALLOW, cache miss → allowed and marked for lookup.
   Point at the **time** column: fractions of a millisecond.
3. **Quick Scan** box: paste "Your bank account will be blocked today. Update your KYC now at http://…" → Blocked with reasons.
   Paste a Hindi one → caught. Paste "Kal 5 baje milte hain" → Safe.
4. **Settings › Call check speed › Run speed test**: 100,000-number list, average well under 10 ms.
5. If a second phone is available: call from a blocked number (rejected) and from a saved contact (rings).
6. **Logs**: every decision with stage, reason and time.

Backup: screen recording of the above + the APK on a USB stick.

---

## 7. Likely judge questions

**Where did your data come from?** Public SMS Spam Collection (UCI, academic), messages we wrote
ourselves for Indian scams (clearly tagged synthetic), the competition samples. Number data is
synthetic until consented call logs exist. No Truecaller, no scraping.

**Why not use Truecaller's data?** Their terms forbid scraping, the competition brief bans it, and
it holds other people's personal data without their consent (DPDP Act).

**Is it really AI or just rules?** Both. Rules catch known patterns precisely; two trained models
(logistic regression for text, Random Forest for numbers) generalise to new wording and numbers.
Both are trained in Python and tested on held-out data. The rules weights are hand-set.

**How do you avoid blocking real calls?** Saved contacts always ring; the AI alone can't block a
message; calls are rejected only above 85%, where the test set had zero false positives; and any
error allows the call (fail-open).

**How is it so fast?** Everything is in memory: a sorted array with binary search and a Bloom filter
for the list, and the models are a few thousand numbers. No network on the call path.

**What about privacy?** All checks run on the phone. No contacts, messages or call logs are uploaded.
In the dataset, phone numbers are hashed with a secret salt and digits in texts are masked.

**Why Hindi and Hinglish?** Most Indian scam messages mix Hindi and English; the text model works
on letters including Devanagari, and the rules include Hindi and Hinglish phrases.

**What are the weaknesses?** The number model is trained on synthetic data; the Indian test set is
small (30 messages); WhatsApp is read only from notifications (we can warn, not block); the online
lookup and community sync are designed but not built yet.

**Why can't it delete scam SMS?** Only the default SMS app may delete messages on Android. We warn instead.

**How would it scale?** A backend would share reports between users (community list) and retrain
models on consented data; the phone keeps working offline either way.

---

## 8. Commands (PC)

```
python ml/build_dataset.py            # phase 4: dataset + report
python ml/train_text_model.py         # text model -> TextModelWeights.kt
python ml/train_number_model.py       # number model -> NumberModelWeights.kt + report
gradlew.bat :composeApp:desktopTest   # all tests (pipeline, models, demo, held-out message test)
gradlew.bat :composeApp:assembleDebug # debug APK
scripts\make_release.bat              # signed release APK + SHA-256
```
