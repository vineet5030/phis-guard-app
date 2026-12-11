"""
Phase 14: honest per-language evaluation of the message model.

The Indian-language sets are small (5–30 messages per language), so a single 20% test split holds only 1–4 messages
per language and its numbers mean little. This script also runs 5-fold cross-validation over the non-English
messages (each fold's messages are never seen in training; all English data is always in training) and reports
accuracy, recall and false-positive rate per language. Run after build_dataset.py.
"""
import csv, json, os
import numpy as np
from sklearn.linear_model import LogisticRegression
from sklearn.model_selection import StratifiedKFold
from train_text_model import matrix

HERE = os.path.dirname(os.path.abspath(__file__))
rows = []
for part in ("train", "test"):
    with open(os.path.join(HERE, "out", f"messages_{part}.csv"), encoding="utf-8") as f:
        rows += list(csv.DictReader(f))
texts = [r["text"] for r in rows]
y = np.array([1 if r["label"] == "phishing" else 0 for r in rows])
lang = np.array([r["language"] for r in rows])
X = matrix(texts)
other = np.where(lang != "en")[0]
en = np.where(lang == "en")[0]
pred = np.zeros(len(rows))
strata = np.array([f"{lang[i]}{y[i]}" for i in other])
strata = np.array([s if (strata == s).sum() >= 5 else str(y[i]) for s, i in zip(strata, other)])
for tr, te in StratifiedKFold(5, shuffle=True, random_state=42).split(other, strata):
    train_idx = np.concatenate([en, other[tr]])
    m = LogisticRegression(C=20.0, max_iter=2000, class_weight="balanced", solver="liblinear").fit(X[train_idx], y[train_idx])
    pred[other[te]] = m.predict_proba(X[other[te]])[:, 1]
out = {}
for lg in sorted(set(lang[other])):
    idx = other[lang[other] == lg]
    p = pred[idx] >= 0.5; t = y[idx] == 1
    tp, fn, fp, tn = int((p & t).sum()), int((~p & t).sum()), int((p & ~t).sum()), int((~p & ~t).sum())
    out[lg] = {"messages": len(idx), "accuracy": round((tp + tn) / len(idx), 3), "recall": round(tp / max(1, tp + fn), 3),
               "false_positive_rate": round(fp / max(1, fp + tn), 3), "tp": tp, "fn": fn, "fp": fp, "tn": tn}
with open(os.path.join(HERE, "language_report.json"), "w") as f:
    json.dump(out, f, indent=1)
for k, v in out.items():
    print(k, v)
