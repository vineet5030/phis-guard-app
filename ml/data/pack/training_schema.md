# Training data schema

This file describes the columns and rules for the two training datasets (call numbers and messages) used to train the spam and phishing models.

## Call-number dataset (one row per number)
| Column | Type | Notes |
|---|---|---|
| number_hash | string | Hash or masked number. Never store raw numbers from other people. |
| prefix | string | Series, e.g. 140, 1800, country code |
| country_code | string | From libphonenumber |
| line_type | string | mobile, landline, voip, unknown |
| calls_per_hour | float | Behaviour signal |
| distinct_users_called | int | How many different users received calls |
| avg_call_seconds | float | Very short calls are suspicious |
| night_call_ratio | float | Share of calls between 21:00 and 07:00 |
| answered_back_ratio | float | Did users ever call back |
| report_count | int | Community reports |
| label | int | 1 = spam, 0 = not spam |
| source | string | consented_log, public_dataset, synthetic, community |

## Message dataset
channel, language (en, hi, hinglish), text, label (phishing or legit), scam_type, has_link (bool), link_domain_age_days (optional).

## Rules
- Sources: consented and masked call logs, public datasets, known scam series, synthetic (mark clearly), in-app community reports. Never Truecaller or scraped data.
- Split 80% train, 20% test. Report accuracy, precision, recall and false-positive rate on the test set only.
- Models: Random Forest or XGBoost for numbers (fast on phone), TF-IDF + logistic regression or a small multilingual transformer for messages. Export to TFLite or compile rules into Java for the 10 ms path.
