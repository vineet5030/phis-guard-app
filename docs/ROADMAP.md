# Roadmap

## v0.1 (this version)
- On-device engine for calls, SMS, email notifications and chat links, with reasons and timing
- Call screening that rejects high-risk calls; warnings for SMS/email/links; OTP-during-call guard
- UI in small component files; Windows 11 preview; demo data; engine tests incl. 5 ms check

## v0.3
- **Saved on the device**: settings, blocked/trusted numbers, Wrong-verdict answers and the
  activity log survive restarts (Android: app-private SharedPreferences; Windows preview:
  `%APPDATA%\PhishGuard\data.properties`). Log retention: don't save / 7 / 30 days / until deleted.
- Export (only after a consent tick, to the clipboard) and Delete all data, both in Privacy & Data.
- Link details keep the link exactly as written (http stays http), show the domain and say a domain is not proof.
- QR codes read from a picture (photo picker, no camera permission), with a UPI "scan to pay" warning.
- Rule-set version + date in Protection Status; Google Play SMS rules explained (docs/ANDROID_PLAY_POLICY.md).

## v0.5 (this version): on-device AI text model
- Trained AI model for SMS / WhatsApp / email text (ml/train_text_model.py, ml/MODEL_CARD.md):
  logistic regression on hashed word and character n-grams, 4,239 training messages; held-out 1,054 (grouped split):
  accuracy 97.9%, precision 96.0%, recall 87.7%, false positive rate 0.5%. Runs offline on the phone
  as one vote next to the rules (alone it can warn, not block). Calls are not AI-scored yet.
- Phase 3 measured on a real phone (vivo, Android 16): 100,000-number spam list, average full call
  check 0.56 ms (99% within 1.0 ms).
- Report spam on call / SMS log entries (your own spam list, kept on the phone).

## v0.4: phase 2 + 3, call screening core and speed
- Call check order: block list → saved contact → trusted → **local spam list** → risk score;
  any error allows the call. Numbers normalised with libphonenumber; contacts kept in memory.
- **Local spam list** in SQLite on the phone (`community`, `score_cache`, `pending_lookup`,
  each keyed by the normalised number), preloaded into a sorted in-memory index with a
  Bloom filter: the call path never touches the database. Unknown callers are queued for an
  online lookup later (phase 6).
- **Call check speed** (Settings): calls checked, spam blocked, average / slowest decision
  time, list size, a speed test (10,000 lookups + 1,000 full call checks on 100,000 numbers)
  and Add / Remove 100,000 made-up test numbers to measure a full-size list on the phone.
- Benchmark test: `SpeedBenchmarkTest` prints the same timings on the PC.

## Next
1. Verify everything on a real Android phone (call screening role, SMS, notifications).
2. **Learn the weights** (`ml/`): train on public SMS/phishing datasets, export numbers into
   `ScamLexicon` / analyzers.
3. **More Indian languages** in `ScamLexicon` and `Strings` (Marathi, Bengali, Tamil, Telugu…).
4. **Default SMS app mode** so scam texts can be moved to a spam folder, not just flagged.

## Later
- **Gmail sign-in** for full header checks (SPF/DKIM/DMARC) on every email.
- **Local VPN DNS filter** to block phishing sites in any app/browser.
- **Go reputation backend**: shared, anonymous "reported as spam" counts across users.
