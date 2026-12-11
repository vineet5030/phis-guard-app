# ml/: PhishGuard training data and models (Python, runs on the PC, not on the phone)

## Phase 4: build the dataset (one command)

    python ml/build_dataset.py

Writes `ml/out/`: `messages_train.csv`, `messages_test.csv`, `numbers_train.csv`, `numbers_test.csv`,
`numbers_demo.csv`, `split.json` (the saved 80/20 split, made before any modelling) and
`data_report.md` / `.json` (class balance, counts per source, what was removed).
Columns follow `data/pack/training_schema.md`. Standard library only (`phonenumbers` is used if installed).

Check it:  `python -m unittest ml/test_build_dataset.py`

What it does: masks phone numbers inside texts, hashes call-log numbers with a salt
(`ml/.salt`, git-ignored, or the `PHISHGUARD_SALT` variable), drops duplicates and near-duplicates,
checks labels, tags every generated row `source=synthetic`, splits by sender/number group so the
same group is never on both sides, and fails if any output still holds a 10+ digit number.

Never used: Truecaller, its bots, or any scraped data.

## Adding more data (optional)

**Messages:** save a CSV with columns `text,label` (label: spam / smishing / phishing / 1 or
ham / legit / 0) into `ml/raw/messages/`, then rerun the command. Public sets worth downloading
(check each licence before use, and keep the licence file next to the CSV):

| Dataset | Where | What |
|---|---|---|
| SMS Spam Collection (already included) | UCI ML Repository | 5,574 English SMS, spam/ham |
| SMS Phishing Dataset (Mishra & Soni) | Mendeley Data | about 5,900 SMS, ham/spam/smishing |
| SpamAssassin public corpus | spamassassin.apache.org | emails, spam/ham (convert to text,label) |
| Kaggle SMS spam sets | kaggle.com, search "SMS spam" | many are copies of UCI: the builder drops duplicates |

**Call logs:** only logs whose owners agreed in writing. CSV columns
`number,user_id,start_time,duration_seconds,direction,reported,label,consent` into `ml/raw/call_logs/`.
Rows without `consent=yes` are skipped. Numbers are hashed on load and never written out.
`ml/raw/` is git-ignored, so raw files never reach GitHub.

## AI text model (v0.5)

    python ml/train_text_model.py

Trains the on-device SMS/email model and writes `TextModelWeights.kt`. See `MODEL_CARD.md`.
