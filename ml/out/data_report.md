# PhishGuard data report

Built by `python ml/build_dataset.py`. Split 80/20 **by group before any modelling** (messages: sender or
scam template, so variants of one template never sit on both sides; numbers: number hash). Saved in `split.json`.

## Messages: 5293 (train 4239, test 1054)
Train labels: {'legit': 3676, 'phishing': 563} · Test labels: {'legit': 916, 'phishing': 138} · Groups in both train and test: 0

| Source / label | Count |
|---|---|
| pack_sample/legit | 5 |
| pack_sample/phishing | 8 |
| public_dataset/legit | 4517 |
| public_dataset/phishing | 627 |
| synthetic/legit | 70 |
| synthetic/phishing | 66 |

| Language / label | Count |
|---|---|
| en/legit | 4579 |
| en/phishing | 685 |
| hi/legit | 4 |
| hi/phishing | 7 |
| hinglish/legit | 9 |
| hinglish/phishing | 9 |

| Channel | Count |
|---|---|
| email | 2 |
| sms | 5287 |
| whatsapp | 4 |

| Scam type (phishing only) | Count |
|---|---|
| credential_phishing | 9 |
| digital_arrest | 6 |
| electricity | 5 |
| fake_courier | 4 |
| fake_kyc | 10 |
| investment_scam | 1 |
| job_scam | 8 |
| loan_scam | 6 |
| prize_scam | 168 |
| spam_generic | 478 |
| upi_fraud | 6 |

## Call numbers: 3000 (train 2400, test 600)
Train labels: {'0': 1446, '1': 954} · Test labels: {'1': 239, '0': 361} · Numbers in both: 0

| Source / label | Count |
|---|---|
| synthetic/0 | 1807 |
| synthetic/1 | 1193 |

No consented call logs yet: the number rows are **synthetic** (tagged `source=synthetic`, hashes start
with `syn-`). Put consented logs in `ml/raw/call_logs/` to add real rows.

## Removed or skipped
{"messages_duplicate_dropped": 430}

## Privacy
passed: no 10+ digit runs in any output file. Numbers are stored only as salted SHA-256 hashes; digits of phone numbers inside
message texts are masked to 0.
