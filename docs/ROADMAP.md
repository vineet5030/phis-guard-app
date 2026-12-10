# Roadmap

## v0.1 (this version)
- On-device engine for calls, SMS, email notifications and chat links, with reasons and timing
- Call screening that rejects high-risk calls; warnings for SMS/email/links; OTP-during-call guard
- UI in small component files; Windows 11 preview; demo data; engine tests incl. 5 ms check

## Next
1. **Save data on the phone** (Room/SQLite): activity log, block list and settings survive restarts.
   Today they live in memory while the app process runs.
2. **Learn the weights** (`ml/`): train on public SMS/phishing datasets, export numbers into
   `ScamLexicon` / analyzers.
3. **More Indian languages** in `ScamLexicon` and `Strings` (Marathi, Bengali, Tamil, Telugu…).
4. **Default SMS app mode** so scam texts can be moved to a spam folder, not just flagged.

## Later
- **Gmail sign-in** for full header checks (SPF/DKIM/DMARC) on every email.
- **Local VPN DNS filter** to block phishing sites in any app/browser.
- **Go reputation backend**: shared, anonymous "reported as spam" counts across users.
