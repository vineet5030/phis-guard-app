# 5 slides for the judges

**1. The problem**
- Scam calls, fake KYC/UPI SMS and "digital arrest" calls are hitting Indian phone users every day, in English, Hindi and Hinglish.
- Existing caller-ID apps need the internet, upload your contacts, and miss new scams.
- Visual: 3 real-looking scam SMS samples (from the competition pack).

**2. Our solution: PhishGuard AI**
- Checks every call before it rings, and every SMS, WhatsApp notification, email and link, on the phone.
- Clear verdict with plain reasons ("Threatens arrest", "140 telemarketing series").
- Visual: screenshot of a blocked call and a warned SMS.

**3. How it works (architecture)**
- Call pipeline: block list → contacts → local spam list → AI number model; fail-open on any error.
- Messages: rules + AI text model (English/Hindi/Hinglish). Optional backend + Firebase community list and dashboard.
- Visual: the diagram from `ARCHITECTURE_ONE_PAGE.md`.

**4. Results (honest numbers, held-out test data only)**
- Speed on a real phone: 0.56 ms average per call with a 100,000-number list (target < 10 ms).
- Messages (1,054 unseen): 97.4% accurate, 82.6% of scams caught, 0.3% false alarms, none blocked.
- Number model (600 unseen, synthetic data): 99.3% accurate with behaviour known; 0 false rejects at 85%.
- Demo data: 12/12 calls and 13/13 messages correct.

**5. Impact and privacy**
- Works offline, in villages with weak signal; simple words, large text option.
- Contacts and messages never leave the phone; numbers only as salted hashes; no Truecaller/scraped data (DPDP Act).
- Next: consented real call data, community sync across phones, regional-language model.
