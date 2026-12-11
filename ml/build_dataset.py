"""
Phase 4: PhishGuard dataset builder. One command:

    python ml/build_dataset.py

reads every allowed source, cleans it, and writes to ml/out/:
    messages_train.csv, messages_test.csv   (message dataset, schema in data/pack/training_schema.md)
    numbers_train.csv,  numbers_test.csv    (call-number dataset, one row per number)
    split.json                              (which group went to train / test: saved BEFORE any modelling)
    data_report.md, data_report.json        (class balance, counts per source, what was removed)

Sources (never Truecaller, never scraped data):
  messages
    - public_dataset : data/sms_spam_collection.tsv (SMS Spam Collection, UCI, public)
                       + any CSV you drop into raw/messages/ with columns text,label (see README)
    - pack_sample    : data/pack/sample_messages.csv (competition pack)
    - synthetic      : data/india_messages.tsv (hand-written Indian examples, clearly tagged)
  numbers
    - consented_log  : CSV files you drop into raw/call_logs/ (consented, see README); raw numbers are
                       hashed on load and never written anywhere
    - known_series   : rules for known number series (TRAI 140 telemarketing, foreign VoIP ...) used
                       only to tag the synthetic generator's prefixes, never as a label on real logs
    - synthetic      : generated behaviour rows, source=synthetic
  The pack's demo_numbers.csv is kept apart as a demo check list (numbers_demo.csv), not for training.

Privacy: numbers become number_hash = first 16 hex of SHA-256(salt + normalised number). The salt is
read from the PHISHGUARD_SALT environment variable or ml/.salt (created on first run, git-ignored).
Phone numbers inside message texts are masked (every digit of a 7+ digit run becomes 0; the text
model maps digits to 0 anyway, so features don't change). A final check fails the build if any output
still contains a 10+ digit run.

Only the Python standard library is needed. If the `phonenumbers` package is installed it is used
for country code and line type; otherwise simple rules are used.
"""
import csv
import glob
import hashlib
import json
import os
import random
import re
import secrets
import sys
import unicodedata
from collections import Counter, defaultdict
from datetime import datetime

HERE = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.join(HERE, "out")
SEED = 42
TEST_SHARE = 0.20

try:
    import phonenumbers
    from phonenumbers import PhoneNumberType
except ImportError:      # optional
    phonenumbers = None

# ---------------------------------------------------------------- helpers

URL_RE = re.compile(r"(https?://[^\s]+|www\.[^\s]+|\b[a-z0-9-]+\.(?:com|in|co|org|net|xyz|top|info|online|ly|me|link|example)\b[^\s]*)", re.I)
LONG_DIGITS = re.compile(r"(?:\+?\d[\d\s-]{5,}\d)")
HINGLISH = {"aap", "aapka", "aapke", "aapne", "hai", "hain", "karein", "karo", "kal", "kya", "nahi", "mein", "ke", "ki", "ka",
            "liye", "jeeta", "bhejein", "theek", "baje", "milte", "turant", "bhai", "beta", "ho", "gaya", "raha", "hum", "tum",
            "kab", "kaise", "abhi", "jaldi", "paisa", "paise", "lakh", "inaam", "khata", "band", "jayega", "warna"}


def salt() -> str:
    env = os.environ.get("PHISHGUARD_SALT")
    if env:
        return env
    path = os.path.join(HERE, ".salt")
    if not os.path.exists(path):
        with open(path, "w") as f:
            f.write(secrets.token_hex(16))
    return open(path).read().strip()


def normalise_number(raw: str) -> str:
    """Same idea as the app's phoneKey: Indian numbers → 10 digits, others → country code + number."""
    digits = re.sub(r"\D", "", raw or "")
    if phonenumbers is not None:
        try:
            n = phonenumbers.parse(raw if raw.strip().startswith("+") else raw, "IN")
            nsn = phonenumbers.national_significant_number(n)
            return nsn if n.country_code == 91 else f"{n.country_code}{nsn}"
        except Exception:
            pass
    if len(digits) == 12 and digits.startswith("91"):
        return digits[2:]
    if len(digits) == 11 and digits.startswith("0"):
        return digits[1:]
    return digits


def number_hash(key: str, s: str) -> str:
    return hashlib.sha256((s + key).encode()).hexdigest()[:16]


def number_info(raw: str) -> dict:
    """prefix, country_code, line_type for one number (keeps no raw digits beyond the series)."""
    key = normalise_number(raw)
    cc, line = "91", "unknown"
    if phonenumbers is not None:
        try:
            n = phonenumbers.parse(raw, "IN")
            cc = str(n.country_code)
            t = phonenumbers.number_type(n)
            line = {PhoneNumberType.MOBILE: "mobile", PhoneNumberType.FIXED_LINE: "landline",
                    PhoneNumberType.FIXED_LINE_OR_MOBILE: "mobile", PhoneNumberType.VOIP: "voip",
                    PhoneNumberType.TOLL_FREE: "toll_free"}.get(t, "unknown")
        except Exception:
            pass
    elif raw.strip().startswith("+") and not raw.strip().startswith("+91"):
        cc = re.sub(r"\D", "", raw)[:2]
    elif len(key) == 10 and key[0] in "6789":
        line = "mobile"   # Indian mobile series; same answer as phonenumbers, so output matches on every PC
    if cc == "91":
        for series in ("1800", "1860", "140", "160"):
            if key.startswith(series):
                return {"key": key, "prefix": series, "country_code": cc, "line_type": "telemarketing" if series in ("140",) else line}
        prefix = key[:2] if len(key) == 10 and key[0] in "6789" else key[:3]
    else:
        prefix = "+" + cc
    return {"key": key, "prefix": prefix, "country_code": cc, "line_type": line}


def mask_numbers_in_text(text: str) -> str:
    return LONG_DIGITS.sub(lambda m: re.sub(r"\d", "0", m.group(0)) if sum(c.isdigit() for c in m.group(0)) >= 7 else m.group(0), text)


SCRIPTS = [("\u0980", "\u09ff", "bn"), ("\u0b80", "\u0bff", "ta"), ("\u0c00", "\u0c7f", "te"), ("\u0a80", "\u0aff", "gu")]
MARATHI = ("आहे", "तुम्ही", "तुमचे", "तुमचा", "तुमची", "करा", "पाठवा", "उद्या", "आई", "मी ")


def language_of(text: str) -> str:
    for lo, hi, code in SCRIPTS:
        if any(lo <= c <= hi for c in text):
            return code
    if any("ऀ" <= c <= "ॿ" for c in text):
        return "mr" if any(w in text for w in MARATHI) else "hi"
    words = set(re.findall(r"[a-z]+", text.lower()))
    return "hinglish" if len(words & HINGLISH) >= 2 else "en"


def template_key(text: str) -> str:
    """Grouping key: lower-case, digits → 0, punctuation → space. Variants of one scam template
    (same words, different numbers or amounts) share a key and so land in the same split."""
    out = []
    for c in text.lower():
        if c.isdigit():
            out.append("0")
        elif unicodedata.category(c)[0] in "LM":
            out.append(c)
        else:
            out.append(" ")
    return " ".join("".join(out).split())


SCAM_TYPES = [
    ("digital_arrest", r"digital arrest|cyber (police|cell)|cbi|arrest|warrant|giraftari|गिरफ्तार"),
    ("fake_kyc", r"\bkyc\b|pan card|aadhaar|aadhar|आधार"),
    ("upi_fraud", r"\bupi\b|upi pin|scan this qr|cashback"),
    ("fake_courier", r"courier|parcel|fedex|india post|customs|package"),
    ("electricity", r"electricity|bijli|बिजली|power will be cut|disconnect"),
    ("prize_scam", r"lottery|lucky draw|won|winner|prize|inaam|jeet|congratulations|claim"),
    ("job_scam", r"work from home|part time|job|earn .{0,20}(daily|per day)|daily income|selected"),
    ("loan_scam", r"loan|cibil"),
    ("credential_phishing", r"password|verify your|login|account (is )?(locked|suspended)|net ?banking"),
    ("investment_scam", r"invest|crypto|guaranteed returns|trading"),
]
LEGIT_TYPES = [
    ("otp", r"\botp\b|verification code|one time password"),
    ("transaction", r"debited|credited|spent|paid|a/c|account statement|statement|bill amount|premium"),
    ("order_update", r"order|shipped|delivered|delivery|pickup|track"),
]


def scam_type(text: str, label: str) -> str:
    t = text.lower()
    for name, pat in (SCAM_TYPES if label == "phishing" else LEGIT_TYPES):
        if re.search(pat, t):
            return name
    return "spam_generic" if label == "phishing" else "personal_or_other"


def link_domain(text: str) -> str:
    m = URL_RE.search(text)
    if not m:
        return ""
    u = re.sub(r"^https?://", "", m.group(0).lower())
    return u.split("/")[0].strip(".,)")


# ---------------------------------------------------------------- message loaders

def msg_row(text, label, source, channel="sms", language=None, stype=None, sender=""):
    text = mask_numbers_in_text(text.strip())
    dom = link_domain(text)
    return {
        "channel": channel, "language": language or language_of(text), "text": text, "label": label,
        "scam_type": stype or scam_type(text, label), "has_link": bool(dom), "link_domain": dom,
        "link_domain_age_days": "", "source": source,
        "group": sender or template_key(text),
    }


def load_tsv(path, source, label_map):
    rows = []
    with open(path, encoding="utf-8") as f:
        for line in f:
            lab, _, text = line.rstrip("\n").partition("\t")
            if lab in label_map and text.strip():
                rows.append(msg_row(text, label_map[lab], source))
    return rows


def load_messages(issues):
    rows = []
    rows += load_tsv(os.path.join(HERE, "data", "sms_spam_collection.tsv"), "public_dataset", {"spam": "phishing", "ham": "legit"})
    rows += load_tsv(os.path.join(HERE, "data", "india_messages.tsv"), "synthetic", {"spam": "phishing", "ham": "legit"})
    rows += load_tsv(os.path.join(HERE, "data", "indic_messages.tsv"), "synthetic", {"spam": "phishing", "ham": "legit"})
    with open(os.path.join(HERE, "data", "pack", "sample_messages.csv"), encoding="utf-8") as f:
        for r in csv.DictReader(f):
            rows.append(msg_row(r["text"], r["label"], "pack_sample", r["channel"], r["language"], r["scam_type"]))
    # extra public datasets the user downloads (see README): CSV with text,label (+ channel, language, scam_type)
    for path in sorted(glob.glob(os.path.join(HERE, "raw", "messages", "*.csv"))):
        with open(path, encoding="utf-8", errors="replace") as f:
            for r in csv.DictReader(f):
                lab = (r.get("label") or "").strip().lower()
                lab = {"spam": "phishing", "smishing": "phishing", "phishing": "phishing", "1": "phishing",
                       "ham": "legit", "legit": "legit", "legitimate": "legit", "0": "legit"}.get(lab)
                if not lab or not (r.get("text") or "").strip():
                    issues["messages_bad_label_or_empty"] += 1
                    continue
                rows.append(msg_row(r["text"], lab, "public_dataset", r.get("channel") or "sms", r.get("language") or None, r.get("scam_type") or None))
    return rows


def clean_messages(rows, issues):
    """Label check, exact-duplicate removal, and conflicting labels (same text marked both ways) dropped."""
    labels_by_text = defaultdict(set)
    for r in rows:
        if r["label"] not in ("phishing", "legit"):
            issues["messages_bad_label_or_empty"] += 1
            continue
        labels_by_text[" ".join(r["text"].lower().split())].add(r["label"])
    seen, out = set(), []
    for r in rows:
        if r["label"] not in ("phishing", "legit"):
            continue
        k = " ".join(r["text"].lower().split())
        if len(labels_by_text[k]) > 1:
            issues["messages_conflicting_label_dropped"] += 1
            continue
        if k in seen:
            issues["messages_duplicate_dropped"] += 1
            continue
        seen.add(k)
        out.append(r)
    return out


# ---------------------------------------------------------------- number loaders

def load_call_logs(s, issues):
    """Consented call logs: CSV in raw/call_logs/ with columns
    number, user_id, start_time (ISO), duration_seconds, direction (in/out), reported (0/1), label (optional 0/1), consent (yes).
    Aggregated to one row per number; the raw number is hashed straight away."""
    calls = defaultdict(list)
    for path in sorted(glob.glob(os.path.join(HERE, "raw", "call_logs", "*.csv"))):
        with open(path, encoding="utf-8") as f:
            for r in csv.DictReader(f):
                if (r.get("consent") or "").strip().lower() not in ("yes", "y", "true", "1"):
                    issues["call_log_rows_without_consent_skipped"] += 1
                    continue
                raw = (r.get("number") or "").strip()
                info = number_info(raw)
                if len(info["key"]) < 6:
                    issues["call_log_rows_bad_number"] += 1
                    continue
                h = number_hash(info["key"], s)
                calls[h].append((info, r))
    rows = []
    for h, items in calls.items():
        info = items[0][0]
        incoming = [r for _, r in items if (r.get("direction") or "in").lower().startswith("in")]
        outgoing = [r for _, r in items if (r.get("direction") or "").lower().startswith("out")]
        times = []
        for r in incoming:
            try:
                times.append(datetime.fromisoformat(r["start_time"]))
            except Exception:
                pass
        hours = max((max(times) - min(times)).total_seconds() / 3600, 1.0) if len(times) > 1 else 1.0
        users_in = {r.get("user_id") for r in incoming}
        users_back = {r.get("user_id") for r in outgoing}
        labels = [int(r["label"]) for _, r in items if (r.get("label") or "").strip() in ("0", "1")]
        if not labels:
            issues["call_log_numbers_without_label_skipped"] += 1
            continue
        rows.append({
            "number_hash": h, "prefix": info["prefix"], "country_code": info["country_code"], "line_type": info["line_type"],
            "calls_per_hour": round(len(incoming) / hours, 3),
            "distinct_users_called": len(users_in),
            "avg_call_seconds": round(sum(float(r.get("duration_seconds") or 0) for r in incoming) / max(len(incoming), 1), 1),
            "night_call_ratio": round(sum(1 for t in times if t.hour >= 21 or t.hour < 7) / max(len(times), 1), 3),
            "answered_back_ratio": round(len(users_in & users_back) / max(len(users_in), 1), 3),
            "report_count": sum(int(r.get("reported") or 0) for _, r in items),
            "label": 1 if sum(labels) * 2 >= len(labels) else 0,
            "source": "consented_log",
        })
    return rows


# Known series (public facts): TRAI requires promotional calls from the 140 series and service /
# transactional calls from the 160 series; toll-free 1800. Foreign codes often used by scam call
# centres. Used only to choose prefixes in the synthetic generator.
KNOWN_SERIES = {
    "spam": [("140", "91", "telemarketing"), ("+92", "92", "voip"), ("+234", "234", "voip"), ("+855", "855", "voip"),
             ("70", "91", "mobile"), ("88", "91", "mobile"), ("62", "91", "mobile")],
    "ham": [("98", "91", "mobile"), ("99", "91", "mobile"), ("81", "91", "mobile"), ("160", "91", "landline"),
            ("1800", "91", "toll_free"), ("22", "91", "landline"), ("+1", "1", "mobile"), ("97", "91", "mobile")],
}


def synthetic_numbers(n, rng):
    """Behaviour rows drawn from overlapping distributions (so no single column decides the label).
    Every row is source=synthetic, number_hash = 'syn-…' (no real number behind it)."""
    rows = []
    for i in range(n):
        spam = rng.random() < 0.4
        series = KNOWN_SERIES["spam" if spam else "ham"]
        if rng.random() < 0.25:               # 25% of rows get a prefix from the other class: series alone isn't the answer
            series = KNOWN_SERIES["ham" if spam else "spam"]
        prefix, cc, line = rng.choice(series)
        if spam:
            cph = rng.lognormvariate(1.2, 0.8); users = int(rng.lognormvariate(3.0, 1.0)) + 1
            secs = rng.lognormvariate(2.6, 0.7); night = min(1, max(0, rng.gauss(0.30, 0.18)))
            back = min(1, max(0, rng.gauss(0.05, 0.08))); reports = int(rng.expovariate(1 / 4))
        else:
            cph = rng.lognormvariate(-0.8, 0.8); users = int(rng.lognormvariate(1.0, 0.9)) + 1
            secs = rng.lognormvariate(4.2, 0.8); night = min(1, max(0, rng.gauss(0.12, 0.10)))
            back = min(1, max(0, rng.gauss(0.45, 0.22))); reports = int(rng.expovariate(1 / 0.3))
        rows.append({
            "number_hash": f"syn-{i:06d}", "prefix": prefix, "country_code": cc, "line_type": line,
            "calls_per_hour": round(cph, 3), "distinct_users_called": users, "avg_call_seconds": round(secs, 1),
            "night_call_ratio": round(night, 3), "answered_back_ratio": round(back, 3), "report_count": reports,
            "label": int(spam), "source": "synthetic",
        })
    return rows


def demo_numbers(s):
    """The pack's 12 demo numbers, hashed, kept as a demo check list (not for training)."""
    rows = []
    with open(os.path.join(HERE, "data", "pack", "demo_numbers.csv"), encoding="utf-8") as f:
        for r in csv.DictReader(f):
            info = number_info(r["number"])
            # fake pack numbers: a fixed public salt keeps this file identical on every PC
            rows.append({"number_hash": number_hash(info["key"], "phishguard-demo"), "prefix": info["prefix"], "country_code": info["country_code"],
                         "line_type": info["line_type"], "label_in_demo": r["label_in_demo"], "expected_stage": r["expected_stage"],
                         "expected_decision": r["expected_decision"], "note": r["note"]})
    return rows


# ---------------------------------------------------------------- split, report, write

def split_by_group(rows, key, rng_seed=SEED):
    """80/20 split by group (sender, number or scam template), stratified by label, saved before modelling."""
    groups = defaultdict(list)
    for r in rows:
        groups[r[key]].append(r)
    by_label = defaultdict(list)
    for g, items in groups.items():
        lab = Counter(str(i["label"]) for i in items).most_common(1)[0][0]
        by_label[lab].append(g)
    rng = random.Random(rng_seed)
    test_groups = set()
    for lab, gs in sorted(by_label.items()):
        gs = sorted(gs)
        rng.shuffle(gs)
        test_groups.update(gs[: round(len(gs) * TEST_SHARE)])
    train = [r for r in rows if r[key] not in test_groups]
    test = [r for r in rows if r[key] in test_groups]
    return train, test, sorted(test_groups)


def write_csv(path, rows, cols):
    with open(path, "w", newline="", encoding="utf-8") as f:
        w = csv.DictWriter(f, fieldnames=cols, extrasaction="ignore")
        w.writeheader()
        w.writerows(rows)


HASH_COLS = {"id", "group", "number_hash"}   # hex hashes can contain digit runs by chance


def check_no_raw_numbers(paths):
    """Every column except the hash columns: no run of 10+ digits (other than masked zeros)."""
    bad = []
    for p in paths:
        with open(p, encoding="utf-8") as f:
            for i, row in enumerate(csv.DictReader(f), 2):
                for col, val in row.items():
                    if col in HASH_COLS:
                        continue
                    for m in re.finditer(r"\d{10,}", re.sub(r"[\s-]", "", val or "")):
                        if set(m.group(0)) != {"0"}:
                            bad.append(f"{os.path.basename(p)}:{i}:{col}")
    return bad


MSG_COLS = ["id", "channel", "language", "text", "label", "scam_type", "has_link", "link_domain", "link_domain_age_days", "source", "group"]
NUM_COLS = ["number_hash", "prefix", "country_code", "line_type", "calls_per_hour", "distinct_users_called", "avg_call_seconds",
            "night_call_ratio", "answered_back_ratio", "report_count", "label", "source"]


def main(synthetic_count=3000):
    os.makedirs(OUT, exist_ok=True)
    issues = Counter()
    s = salt()

    messages = clean_messages(load_messages(issues), issues)
    for i, r in enumerate(messages):
        r["id"] = f"m{i:05d}"
        r["group"] = hashlib.sha256(r["group"].encode()).hexdigest()[:12]   # group key itself is hashed too
    m_train, m_test, m_test_groups = split_by_group(messages, "group")

    rng = random.Random(SEED)
    numbers = load_call_logs(s, issues) + synthetic_numbers(synthetic_count, rng)
    seen, uniq = set(), []
    for r in numbers:
        if r["number_hash"] in seen:
            issues["numbers_duplicate_dropped"] += 1
            continue
        seen.add(r["number_hash"]); uniq.append(r)
    n_train, n_test, n_test_groups = split_by_group(uniq, "number_hash")

    files = {
        "messages_train.csv": (m_train, MSG_COLS), "messages_test.csv": (m_test, MSG_COLS),
        "numbers_train.csv": (n_train, NUM_COLS), "numbers_test.csv": (n_test, NUM_COLS),
        "numbers_demo.csv": (demo_numbers(s), ["number_hash", "prefix", "country_code", "line_type", "label_in_demo",
                                               "expected_stage", "expected_decision", "note"]),
    }
    for name, (rows, cols) in files.items():
        write_csv(os.path.join(OUT, name), rows, cols)
    with open(os.path.join(OUT, "split.json"), "w") as f:
        json.dump({"seed": SEED, "test_share": TEST_SHARE, "messages_test_groups": m_test_groups,
                   "numbers_test_hashes": n_test_groups}, f, indent=1)

    bad = check_no_raw_numbers([os.path.join(OUT, n) for n in files])
    if bad:
        sys.exit(f"Raw phone numbers found in output, build stopped: {bad[:5]}")

    def counts(rows, *keys):
        return {"/".join(str(r[k]) for k in keys): c for (*_, ), c in []} or dict(Counter("/".join(str(r[k]) for k in keys) for r in rows))

    report = {
        "messages": {
            "total": len(messages), "train": len(m_train), "test": len(m_test),
            "label_train": counts(m_train, "label"), "label_test": counts(m_test, "label"),
            "by_source": counts(messages, "source", "label"), "by_language": counts(messages, "language", "label"),
            "by_channel": counts(messages, "channel"), "by_scam_type": counts([m for m in messages if m["label"] == "phishing"], "scam_type"),
            "group_overlap_train_test": len({r["group"] for r in m_train} & {r["group"] for r in m_test}),
        },
        "numbers": {
            "total": len(uniq), "train": len(n_train), "test": len(n_test),
            "label_train": counts(n_train, "label"), "label_test": counts(n_test, "label"),
            "by_source": counts(uniq, "source", "label"),
            "hash_overlap_train_test": len({r["number_hash"] for r in n_train} & {r["number_hash"] for r in n_test}),
        },
        "removed_or_skipped": dict(issues),
        "raw_number_check": "passed: no 10+ digit runs in any output file",
    }
    with open(os.path.join(OUT, "data_report.json"), "w") as f:
        json.dump(report, f, indent=2, ensure_ascii=False)
    write_report_md(report)
    print(open(os.path.join(OUT, "data_report.md"), encoding="utf-8").read())
    return report


def write_report_md(r):
    m, n = r["messages"], r["numbers"]
    def table(d):
        return "\n".join(f"| {k} | {v} |" for k, v in sorted(d.items()))
    md = f"""# PhishGuard data report

Built by `python ml/build_dataset.py`. Split 80/20 **by group before any modelling** (messages: sender or
scam template, so variants of one template never sit on both sides; numbers: number hash). Saved in `split.json`.

## Messages: {m['total']} (train {m['train']}, test {m['test']})
Train labels: {m['label_train']} · Test labels: {m['label_test']} · Groups in both train and test: {m['group_overlap_train_test']}

| Source / label | Count |
|---|---|
{table(m['by_source'])}

| Language / label | Count |
|---|---|
{table(m['by_language'])}

| Channel | Count |
|---|---|
{table(m['by_channel'])}

| Scam type (phishing only) | Count |
|---|---|
{table(m['by_scam_type'])}

## Call numbers: {n['total']} (train {n['train']}, test {n['test']})
Train labels: {n['label_train']} · Test labels: {n['label_test']} · Numbers in both: {n['hash_overlap_train_test']}

| Source / label | Count |
|---|---|
{table(n['by_source'])}

No consented call logs yet: the number rows are **synthetic** (tagged `source=synthetic`, hashes start
with `syn-`). Put consented logs in `ml/raw/call_logs/` to add real rows.

## Removed or skipped
{json.dumps(r['removed_or_skipped']) if r['removed_or_skipped'] else 'nothing'}

## Privacy
{r['raw_number_check']}. Numbers are stored only as salted SHA-256 hashes; digits of phone numbers inside
message texts are masked to 0.
"""
    with open(os.path.join(OUT, "data_report.md"), "w", encoding="utf-8") as f:
        f.write(md)


if __name__ == "__main__":
    main()
