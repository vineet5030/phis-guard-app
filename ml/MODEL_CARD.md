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

## Data
Phase 4 dataset (`python ml/build_dataset.py`): 5,293 messages after removing 430 duplicates.
| Source | Notes |
|---|---|
| SMS Spam Collection (Almeida & Hidalgo, public, UCI) | `data/sms_spam_collection.tsv`, tagged `public_dataset` |
| Indian messages written for this project | `data/india_messages.tsv`, tagged `synthetic`: KYC, electricity, UPI, digital arrest, job, loan, lottery scams; bank alerts, OTPs, deliveries, family chat |
| Competition pack samples | `data/pack/sample_messages.csv`, tagged `pack_sample` |

No Truecaller or scraped data. No real people's messages from this phone are used.

## Results (held-out data the model never saw)
The phase 4 split: 4,239 training and 1,054 test messages, split by sender/template group so
near-copies of one scam never sit on both sides (harder and more honest than a random split).
Exactly the shipped model (after pruning and quantising), threshold 50%:

| Test set | Messages | Accuracy | Precision | Recall | False positive rate |
|---|---|---|---|---|---|
| All | 1,054 | 97.9% | 96.0% | 87.7% | 0.5% (5 of 916) |
| SMS Spam Collection part | 1,024 | 98.6% | 98.2% | 90.2% | 0.2% (2 of 902) |
| Indian part | 30 | 73% | 79% | 69% | 21% (3 of 14) |

The Indian part is small (30 messages), so its numbers swing a lot; it is where more data helps most.

**Whole SMS check in the app** (rules + AI together, sender an unknown mobile number), same
1,054 test messages: accuracy 97.4%, precision 97.4%, recall 82.6%, false alarms 0.3% (3 of 916),
none of them blocked. `MessageEvalTest` reproduces this on the PC.
All 13 competition-pack samples give the expected result (8 warned or blocked, 5 allowed): `DemoRunTest`.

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

## Phase 14: more Indian languages (11 Dec 2026)
Added `data/indic_messages.tsv`: 76 messages written for this project (tagged `synthetic`) in Hindi,
Hinglish, Bengali, Tamil, Telugu, Gujarati and Marathi: fake KYC, UPI, lottery fee, "cyber police" arrest,
electricity cut, job fee, parcel and loan scams, plus OTPs, orders and family messages. The model reads every
Indian script (letters and vowel signs are kept), so no new code was needed; it was retrained on the phase 4 split.

Held-out test (1,070 messages): accuracy 97.9%, precision 93.7%, recall 90.5%,
false positives 1.0% (9 of 923).

Per language the test split holds only 1–4 messages, so `ml/eval_languages.py` also runs 5-fold
cross-validation over the non-English messages (each message scored by a model that never saw it):

| Language | Messages | Accuracy | Recall (scams caught) | False positives |
|---|---|---|---|---|
| Bengali | 10 | 60% | 20% | 0% |
| Gujarati | 8 | 50% | 25% | 25% |
| Hindi | 26 | 77% | 71% | 17% |
| Hinglish | 30 | 97% | 94% | 0% |
| Marathi | 9 | 44% | 20% | 25% |
| Tamil | 10 | 50% | 20% | 20% |
| Telugu | 8 | 50% | 25% | 25% |

Honest reading: Hinglish is strong and Hindi is fair. Bengali, Tamil, Telugu, Gujarati and Marathi have only
8–10 examples each, too few for the AI alone; there the app relies on its rules (links, short deadlines) and
these languages need a few hundred real, consented examples each. A large model (MuRIL/IndicBERT) would need
that data too, so it was not trained. Recall in these languages is the main thing to improve next.
