# Roadmap

## v0.1 (this version)
- On-device engine for calls, SMS, email notifications and chat links, with reasons and timing
- Call screening that rejects high-risk calls; warnings for SMS/email/links; OTP-during-call guard
- UI in small component files; Windows 11 preview; demo data; engine tests incl. 5 ms check

## v0.3 (this version)
- **Saved on the device**: settings, blocked/trusted numbers, Wrong-verdict answers and the
  activity log survive restarts (Android: app-private SharedPreferences; Windows preview:
  `%APPDATA%\PhishGuard\data.properties`). Log retention: don't save / 7 / 30 days / until deleted.
- Export (only after a consent tick, to the clipboard) and Delete all data, both in Privacy & Data.
- Link details keep the link exactly as written (http stays http), show the domain and say a domain is not proof.
- QR codes read from a picture (photo picker, no camera permission), with a UPI "scan to pay" warning.
- Rule-set version + date in Protection Status; Google Play SMS rules explained (docs/ANDROID_PLAY_POLICY.md).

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
