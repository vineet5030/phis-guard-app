# PhishGuard AI: prompts for the remaining work (paste one at a time into a free AI)

Before every prompt, paste this **shared header** once:

```
Project: PhishGuard AI, an Android anti-spam/anti-phishing app for an Indian state-level competition.
Source: C:\Users\ny792\OneDrive\Documents\PhishGuard-Java-source (copy in Downloads\PhishGuard-Java-source-latest).
Language rules: Java 17 ONLY for the Android app. NO Kotlin anywhere (no .kt/.kts files, no Kotlin plugin, no Compose).
Gradle files are Groovy (settings.gradle, build.gradle). Backend/ML = Python, dashboard = React/JavaScript.
Package com.phishguard, minSdk 29, targetSdk 36, Material Components.
Hard rules from the brief: no Truecaller or scraped data; WhatsApp = notification text only, warn only;
contacts and message text never leave the phone (India DPDP Act); report accuracy/precision/recall/FPR only on a
held-out 20% test set; call decisions must stay on-device, offline, under 10 ms; any error must ALLOW the call (fail-open).
Never delete user data. Give complete files, no "..." placeholders. After changes: gradlew.bat assembleDebug and
gradlew.bat testDebugUnitTest must pass (32 tests today), then check there are still zero .kt/.kts files.
```

---

## 1. Firebase hookup (phase 7, app side)
```
Goal: connect the Java app to Firebase so "Report spam / Not spam" goes to Firestore and a background sync
updates the local community list. Server side is ready in Downloads\PhishGuard-phases\phase07-firebase
(firestore.rules, functions/index.js, ANDROID_SYNC.md: read it first and follow it exactly).
Steps: I will put google-services.json in app/ (never commit it; add to .gitignore). Add the google-services Gradle
plugin (Groovy) and firebase-auth + firebase-firestore (BoM). Sign in anonymously at start. Report = one doc in
"reports" with only: type, channel, scam_type, language, region (optional, only after a consent screen, city/district),
timestamp = serverTimestamp, number_hash (first 32 hex of SHA-256(app salt + E.164 number)), prefix.
WorkManager job every 6 h on any network: read shared_scores updated since last sync, upsert into the local SQLite
community table (SqliteNumberStore, kind COMMUNITY) by matching hashes of numbers this phone has seen.
Add the consent screen (off by default). App must work fully offline.
Verify: firebase emulators:start; report from phone A appears in shared_scores; after sync phone B's Settings >
Call check speed shows it in the community count; airplane mode still screens calls.
```

## 2. Backend hookup check (phase 6)
```
Goal: confirm the app's background lookup works with the FastAPI backend in Downloads\PhishGuard-phases\phase06-backend.
Run it on the PC: pip install -r requirements.txt; uvicorn app.main:app --host 0.0.0.0 --port 8000.
In the app, Settings > Call check speed: enter http://<PC LAN IP>:8000. Make sure network_security_config allows
cleartext only for that LAN address (or use HTTPS). Check: an unknown call is allowed immediately; after the call the app
POSTs /check/number in the background (timeout 1.5 s, never on the call path) and saves the score in the cache
(kind CACHE); the second call from that number uses LOCAL_LIST stage with that score. Stop the backend: the app still works.
Add a JUnit test with a fake HTTP client for: success saves cache, timeout saves nothing, error never throws.
```

## 3. Signed release APK + SHA-256 (phase 15)
```
Goal: a signed release APK and its published SHA-256.
Create a keystore once: keytool -genkeypair -keystore phishguard-release.jks -alias phishguard -keyalg RSA -keysize 2048
-validity 10000. Put passwords in keystore.properties (git-ignored, never committed); app/build.gradle (Groovy) reads it in
signingConfigs.release. Build: gradlew.bat assembleRelease. Copy to release\PhishGuard-AI.apk and run
certutil -hashfile release\PhishGuard-AI.apk SHA256. Put the hash into Downloads\PhishGuard-phases\phase15-release\
download-page\index.html (replace PASTE_SHA256_HERE). Back up the .jks and keystore.properties to a USB stick.
Note: the phone's debug install must be uninstalled before installing a release-signed APK (that erases its data).
Verify: apksigner verify --print-certs release\PhishGuard-AI.apk shows CN=PhishGuard AI; a clean install on another phone works.
```

## 4. Multi-phone, multi-hour test (phase 12)
```
Goal: run and record the long test. Follow Downloads\PhishGuard-phases\phase12-testing\TEST_PLAN.md exactly on 3–4
phones of different makers. Every 20–30 minutes repeat the 10 scenarios, fill results.csv (columns from
results_template.csv), run crash_watch.bat while a phone is on USB, then python summarise.py results.csv for the table.
Do the break-it tests (airplane mode, backend down, 5 calls in 2 minutes, restart, battery saver, app swiped away).
Fix every problem found and re-run the failed scenario. Done when: no missed decisions, no service deaths, no crashes.
```

## 5. Guided onboarding polish (phase 10, remaining part)
```
Goal: a first-run setup a new person finishes in under 3 minutes. Screens in order: welcome; call-screening role
(RoleManager.ROLE_CALL_SCREENING); contacts; SMS (RECEIVE_SMS); notification access (WhatsApp/Gmail notification text);
"Allow restricted settings" help for Android 13+ with a button to app info; battery optimisation off; maker-specific
autostart hints (vivo, Xiaomi, Realme, Oppo, Samsung). Each step shows a big tick when granted, can be skipped,
and is re-checked on resume. Add a permissions health card on Home that warns when something is missing.
Large text, simple words, same colours as the app theme. Verify with a friend who has never seen the app (time it).
```

## 6. Phase 14: multilingual message model (only if time allows)
```
Goal: improve Hindi/Hinglish/regional scam detection, measured honestly. Option A (light, recommended): collect more
consented or self-written Hindi/Hinglish/Marathi/Bengali/Tamil scam and normal messages (label source=synthetic when
written by us), add them to ml/data, rerun python ml/build_dataset.py and python ml/train_text_model.py, and report the
new held-out numbers per language. Option B (heavy): fine-tune MuRIL or IndicBERT on the same split in Python (Colab GPU),
convert to TFLite with dynamic-range quantisation, run it only on message arrival (never on the call path) through the
TensorFlow Lite Java API, and compare precision/recall/FPR with the current model on the SAME test set. Keep the current
model as fallback. Also: voice warnings with Android TextToSpeech (Hindi and English) and a large-text mode for elders.
Verify: the Hindi samples in data/sample_messages.csv are caught, and the report shows per-language accuracy and FPR.
```

## 7. Phase 13: Rust / C++ engine (ONLY if the organisers approve those languages)
```
Goal: optional faster native engine, switchable off. Write a C++ (NDK) or Rust (cargo-ndk + JNI) library that does
bulk number lookups and URL pattern matching behind a Java interface (NativeEngine) with the exact same results as the
Java code. Add a build flag (gradle.properties: useNative=false by default) that switches back to Java. Benchmark both
(time per lookup, memory, APK size) on the phone and keep the native one only if it is clearly faster. All 32 tests
must pass with the flag on and off. If organisers have not approved C++/Rust, do NOT add it: the source must stay Java.
```

## 8. Dashboard live (phase 11)
```
Goal: run the React dashboard in Downloads\PhishGuard-phases\phase11-dashboard live. Install Node.js LTS, then
npm install; copy .env.example to .env.local with the Firebase Web app config; npm run dev. Check a report from the
phone appears within seconds on counters, feed and map. npm run build, then from phase07-firebase:
firebase deploy --only hosting. Without config it shows labelled DEMO DATA, which is fine for a projector.
```
