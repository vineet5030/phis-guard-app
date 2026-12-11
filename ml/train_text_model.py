"""
Trains PhishGuard's on-device text model (SMS / WhatsApp / email text → spam probability).

Features (re-implemented 1:1 in Kotlin, see TextModel.kt):
  text → ASCII lower-case, digits → '0', anything that isn't a letter, combining mark
  (Hindi vowel signs) or digit → space,
  spaces collapsed; then word 1-2 grams ("w:" / "b:") and character 3-5 grams over
  " text " are hashed with 32-bit FNV-1a into 2^18 buckets; counts → 1 + ln(count);
  the vector is L2-normalised. Model: logistic regression.

Data: SMS Spam Collection (5,574 labelled SMS, public, UCI) + ml/data/india_messages.tsv
(98 hand-written Indian scam / normal messages, labelled). 80/20 stratified split with a
fixed seed; all metrics below are on the held-out 20% only. The final exported model is
trained on the training 80% (so the reported numbers describe exactly the shipped model).

Run:  python ml/train_text_model.py   (needs scikit-learn, numpy, scipy)
Writes: ml/model_report.json and composeApp/.../features/scoring/TextModelWeights.kt
"""
import base64, json, math, os, struct, sys
import numpy as np
from scipy.sparse import csr_matrix
from sklearn.linear_model import LogisticRegression
from sklearn.model_selection import train_test_split
from sklearn.metrics import accuracy_score, precision_score, recall_score, confusion_matrix, roc_auc_score

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(HERE)
BUCKETS = 1 << 18
KEEP = 24000          # weights kept in the app (largest by magnitude)
SEED = 42


def is_letter(c):
    # letters plus combining marks (Hindi vowel signs and virama are marks, not letters)
    import unicodedata
    cat = unicodedata.category(c)
    return cat.startswith("L") or cat in ("Mn", "Mc")


def clean(text):
    out = []
    for c in text:
        if "A" <= c <= "Z":
            out.append(chr(ord(c) + 32))
        elif "0" <= c <= "9":
            out.append("0")
        elif is_letter(c):
            out.append(c)
        else:
            out.append(" ")
    return " ".join("".join(out).split())


def fnv(s):
    h = 2166136261
    for ch in s:
        h ^= ord(ch)
        h = (h * 16777619) & 0xFFFFFFFF
    return h


MAX_CHARS = 1000


def features(text):
    t = clean(text[:MAX_CHARS])
    counts = {}
    def add(f):
        i = fnv(f) % BUCKETS
        counts[i] = counts.get(i, 0) + 1
    words = t.split(" ") if t else []
    for w in words:
        add("w:" + w)
    for a, b in zip(words, words[1:]):
        add("b:" + a + " " + b)
    p = " " + t + " "
    for n in (3, 4, 5):
        for k in range(len(p) - n + 1):
            add("c:" + p[k:k + n])
    vals = {i: 1.0 + math.log(c) for i, c in counts.items()}
    norm = math.sqrt(sum(v * v for v in vals.values())) or 1.0
    return {i: v / norm for i, v in vals.items()}


def matrix(texts):
    rows, cols, data = [], [], []
    for r, t in enumerate(texts):
        for i, v in features(t).items():
            rows.append(r); cols.append(i); data.append(v)
    return csr_matrix((data, (rows, cols)), shape=(len(texts), BUCKETS))


def load(path):
    out = []
    with open(path, encoding="utf-8") as f:
        for line in f:
            label, _, text = line.rstrip("\n").partition("\t")
            if label in ("spam", "ham") and text:
                out.append((text, 1 if label == "spam" else 0))
    return out


def metrics(y, p, thr=0.5):
    pred = (p >= thr).astype(int)
    tn, fp, fn, tp = confusion_matrix(y, pred, labels=[0, 1]).ravel()
    return dict(n=int(len(y)), accuracy=round(accuracy_score(y, pred), 4), precision=round(precision_score(y, pred, zero_division=0), 4),
                recall=round(recall_score(y, pred, zero_division=0), 4), false_positive_rate=round(fp / max(fp + tn, 1), 4),
                roc_auc=round(roc_auc_score(y, p), 4) if len(set(y)) > 1 else None, tp=int(tp), fp=int(fp), tn=int(tn), fn=int(fn))


TEST_LANGS = None


def load_split():
    """The phase 4 split (ml/out/messages_train.csv / messages_test.csv), made by ml/build_dataset.py."""
    import csv
    out = {}
    for part in ("train", "test"):
        path = os.path.join(HERE, "out", f"messages_{part}.csv")
        if not os.path.exists(path):
            return None
        with open(path, encoding="utf-8") as f:
            rows = list(csv.DictReader(f))
            out[part] = [(r["text"], 1 if r["label"] == "phishing" else 0, "uci" if r["source"] == "public_dataset" else "india") for r in rows]
            out[part + "_lang"] = [r["language"] for r in rows]
    return out


def main():
    split = load_split()
    if split is not None:   # phase 4 split: grouped by sender/template, duplicates removed, saved before modelling
        global TEST_LANGS
        TEST_LANGS = split["test_lang"]
        data = split["train"] + split["test"]
        texts = [d[0] for d in data]; ys = np.array([d[1] for d in data]); src = np.array([d[2] for d in data])
        tr = np.arange(len(split["train"])); te = np.arange(len(split["train"]), len(data))
        return train(texts, ys, src, tr, te, "phase 4 split (ml/out/messages_*.csv, grouped, de-duplicated)")
    uci = load(os.path.join(HERE, "data", "sms_spam_collection.tsv"))
    india = load(os.path.join(HERE, "data", "india_messages.tsv"))
    data = [(t, y, "uci") for t, y in uci] + [(t, y, "india") for t, y in india]
    texts = [d[0] for d in data]; ys = np.array([d[1] for d in data]); src = np.array([d[2] for d in data])
    strat = np.array([f"{s}{y}" for s, y in zip(src, ys)])
    idx = np.arange(len(data))
    tr, te = train_test_split(idx, test_size=0.2, random_state=SEED, stratify=strat)
    return train(texts, ys, src, tr, te, "random 80/20 split of the raw files")


def train(texts, ys, src, tr, te, split_name):
    X = matrix(texts)
    model = LogisticRegression(C=20.0, max_iter=2000, class_weight="balanced", solver="liblinear")
    model.fit(X[tr], ys[tr])

    # prune to the KEEP largest weights and quantise to int16, exactly like the app
    w = model.coef_[0].copy(); b = float(model.intercept_[0])
    order = np.argsort(-np.abs(w))[:KEEP]
    scale = float(np.abs(w[order]).max() / 32767.0)
    q = np.round(w[order] / scale).astype(np.int16)
    w_app = np.zeros(BUCKETS); w_app[order] = q * scale

    def prob(Xs):
        z = Xs @ w_app + b
        return 1 / (1 + np.exp(-z))

    p_te = prob(X[te])
    report = {
        "model": "hashed word 1-2 grams + char 3-5 grams, 2^18 buckets, logistic regression",
        "split": split_name, "train_size": int(len(tr)), "test_size": int(len(te)),
        "weights_kept": KEEP, "threshold": 0.5,
        "test_all": metrics(ys[te], p_te),
        "test_uci": metrics(ys[te][src[te] == "uci"], p_te[src[te] == "uci"]),
        "test_india": metrics(ys[te][src[te] == "india"], p_te[src[te] == "india"]),
        "test_by_language": {lg: metrics(ys[te][np.array(TEST_LANGS) == lg], p_te[np.array(TEST_LANGS) == lg])
                             for lg in sorted(set(TEST_LANGS))} if TEST_LANGS else {},
        "full_precision_model_test_all": metrics(ys[te], model.predict_proba(X[te])[:, 1]),
    }
    print(json.dumps(report, indent=2))
    with open(os.path.join(HERE, "model_report.json"), "w") as f:
        json.dump(report, f, indent=2)

    # parity samples: the Kotlin test checks it gets the same probabilities
    samples = [texts[i] for i in te[:6]] + ["Dear customer your SBI account will be blocked. Update KYC at http://sbi-kyc.in", "Hi beta, dinner ready hai"]
    parity = [(s, float(prob(matrix([s]))[0])) for s in samples]

    # export: [count:int32][bias:float64][scale:float64] then count × ([index:int32][weight:int16])
    blob = struct.pack("<idd", len(order), b, scale) + b"".join(struct.pack("<ih", int(i), int(v)) for i, v in zip(order, q))
    b64 = base64.b64encode(blob).decode()
    chunks = [b64[i:i + 60000] for i in range(0, len(b64), 60000)]
    kt = os.path.join(ROOT, "composeApp/src/commonMain/kotlin/com/phishguard/features/scoring/TextModelWeights.kt")
    with open(kt, "w") as f:
        f.write("package com.phishguard.features.scoring\n\n")
        f.write("// GENERATED by ml/train_text_model.py — do not edit by hand.\n")
        f.write(f"// Held-out test (20%, n={report['test_size']}): accuracy {report['test_all']['accuracy']}, precision {report['test_all']['precision']}, "
                f"recall {report['test_all']['recall']}, false positive rate {report['test_all']['false_positive_rate']}.\n")
        f.write("internal object TextModelWeights {\n")
        f.write("    val chunks: Array<String> = arrayOf(\n")
        for c in chunks:
            f.write(f'        "{c}",\n')
        f.write("    )\n\n")
        f.write("    /** Text → probability from the Python model, for the parity test. */\n")
        f.write("    val parity: List<Pair<String, Double>> = listOf(\n")
        for s, p in parity:
            esc = s.replace("\\", "\\\\").replace('"', '\\"').replace("$", "\\$")
            f.write(f'        "{esc}" to {p!r},\n')
        f.write("    )\n}\n")
    print("wrote", kt, len(blob), "bytes,", len(chunks), "chunks")


if __name__ == "__main__":
    main()
