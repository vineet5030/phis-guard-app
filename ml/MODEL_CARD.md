# PhishGuard AI text model: model card

**What it does:** gives the probability that an SMS, WhatsApp notification or email text is
spam or a scam. It runs **on the phone, offline**, in about a millisecond, and is one vote
inside PhishGuard's score, next to the built-in rules.

## Model
- Features: text → ASCII lower-case, digits → `0`, everything except letters/digits → space.
  Word 1–2 grams and character 3–5 grams, hashed with 32-bit FNV-1a into 2^18 buckets,
  `1 + ln(count)`, L2-normalised. Works for English, Hinglish and Hindi (Devanagari) text.
- Classifier: logistic regression (scikit-learn, `C=20`, balanced class weights).
- Shipped: the 24,000 largest weights, quantised to 16-bit
  (`composeApp/.../scoring/TextModelWeights.kt`, generated). `TextModelTest` checks that the
  Kotlin code gives the same probabilities as Python (difference < 0.0001).

## Data (5,710 labelled messages)
| Source | Spam | Normal | Notes |
|---|---|---|---|
| SMS Spam Collection (Almeida & Hidalgo, public, UCI) | 747 | 4,827 | `data/sms_spam_collection.tsv` |
| Indian messages written for this project | 66 | 70 | `data/india_messages.tsv`: KYC, electricity, UPI, digital arrest, job, loan, lottery scams; bank alerts, OTPs, deliveries, family chat |

No Truecaller or scraped data. No real people's messages from this phone are used.

## Results (held-out data the model never saw)
Single 80/20 stratified split (seed 42), exactly the shipped model (after pruning and quantising):

| Test set | Messages | Accuracy | Precision | Recall | False positive rate |
|---|---|---|---|---|---|
| All | 1,142 | 98.9% | 97.5% | 95.1% | 0.4% (4 of 980) |
| SMS Spam Collection part | 1,115 | 99.3% | 99.3% | 95.3% | 0.1% (1 of 966) |
| Indian part | 27 | 85% | 80% | 92% | 21% (3 of 14) |

The Indian-part mistakes: a bank "verification code" SMS (86%), a credit-card statement (54%)
and a "mobile number updated" bank SMS (60%) flagged; a "customs, illegal items" scam missed
(31%). In the app the AI alone can't block, and these normal bank messages stay below the
warning line unless the rules also find something.

5-fold cross-validation on all data (full-precision model): accuracy 98.3% ± 0.3,
precision 96.1% ± 0.4, recall 92.0% ± 2.2, false positive rate 0.6% ± 0.1, ROC AUC 0.994.

## How it is used in the app
`weight = 1.2 × log-odds`, kept between −0.5 and +4.5, added to the rule signals in the
logistic score. So the AI alone can raise a message to *Suspicious* but cannot block it;
blocking needs the rules to agree. A "normal" vote can only lower a score a little, and is
ignored when a rule found a real warning sign, so it can't hide a scam the rules caught
(for example Hindi text with a short link). The reason line shows
"AI text model: N% likely spam or scam".

## Limits (honest)
- The Indian part is small (136 messages), so its numbers are rough; more real Indian
  examples are the main way to improve it.
- The SMS Spam Collection is from the UK (2000s); modern Indian scam wording is learnt
  mostly from the Indian set and from the rules.
- Calls are **not** scored by AI: there is no public labelled phone-number dataset. Calls
  use the block list, contacts, your spam list and rules.

Retrain: `pip install scikit-learn numpy scipy` then `python ml/train_text_model.py`.
