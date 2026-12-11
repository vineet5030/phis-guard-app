# Phase 9: email scanning (reference implementation, Python)

```
cd phase09-email
python email_check.py                       (checks samples/phishing.eml and samples/legit.eml)
python email_check.py some_mail.eml
python email_check.py --imap imap.gmail.com you@gmail.com   (Gmail app password; read-only)
python -m unittest test_email_check.py
```
Checks SPF/DKIM/DMARC from the Authentication-Results header, display-name and Reply-To tricks,
every link (same URL rules as the backend), attachment SHA-256 and risky file types, and the message
text with the **same AI model the app ships** (weights read from `TextModelWeights.kt`) plus scam phrases.
Read-only: IMAP uses `readonly=True` and `BODY.PEEK`, so nothing is changed or marked read.

For the Java app: use the Gmail API with only the `gmail.readonly` scope (or IMAP), store the token in
EncryptedSharedPreferences, add a "Disconnect" button that revokes it, and port `check_message` 1:1.
Send only URLs or hashes to the backend, never the email text.

Done when: the phishing sample shows a warning and the legitimate one does not (the unit test checks this).
