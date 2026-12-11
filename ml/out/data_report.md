# PhishGuard data report

Built by `python ml/build_dataset.py`. Split 80/20 **by group before any modelling** (messages: sender or
scam template, so variants of one template never sit on both sides; numbers: number hash). Saved in `split.json`.

## Messages: 5368 (train 4298, test 1070)
Train labels: {'legit': 3706, 'phishing': 592} · Test labels: {'legit': 923, 'phishing': 147} · Groups in both train and test: 0

| Source / label | Count |
|---|---|
| pack_sample/legit | 4 |
| pack_sample/phishing | 8 |
| public_dataset/legit | 4517 |
| public_dataset/phishing | 627 |
| synthetic/legit | 108 |
| synthetic/phishing | 104 |

| Language / label | Count |
|---|---|
| bn/legit | 5 |
| bn/phishing | 5 |
| en/legit | 4582 |
| en/phishing | 685 |
| gu/legit | 4 |
| gu/phishing | 4 |
| hi/legit | 12 |
| hi/phishing | 14 |
| hinglish/legit | 13 |
| hinglish/phishing | 17 |
| mr/legit | 4 |
| mr/phishing | 5 |
| ta/legit | 5 |
| ta/phishing | 5 |
| te/legit | 4 |
| te/phishing | 4 |

| Channel | Count |
|---|---|
| email | 2 |
| sms | 5362 |
| whatsapp | 4 |

| Scam type (phishing only) | Count |
|---|---|
| credential_phishing | 9 |
| digital_arrest | 8 |
| electricity | 7 |
| fake_courier | 6 |
| fake_kyc | 17 |
| investment_scam | 1 |
| job_scam | 8 |
| loan_scam | 7 |
| prize_scam | 169 |
| spam_generic | 499 |
| upi_fraud | 8 |

## Call numbers: 3000 (train 2400, test 600)
Train labels: {'0': 1446, '1': 954} · Test labels: {'1': 239, '0': 361} · Numbers in both: 0

| Source / label | Count |
|---|---|
| synthetic/0 | 1807 |
| synthetic/1 | 1193 |

No consented call logs yet: the number rows are **synthetic** (tagged `source=synthetic`, hashes start
with `syn-`). Put consented logs in `ml/raw/call_logs/` to add real rows.

## Removed or skipped
{"messages_duplicate_dropped": 431}

## Privacy
passed: no 10+ digit runs in any output file. Numbers are stored only as salted SHA-256 hashes; digits of phone numbers inside
message texts are masked to 0.
