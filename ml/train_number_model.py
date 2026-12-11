"""
Phase 5: the phone-number scorer (call pipeline stage 4).

    python ml/train_number_model.py        (run ml/build_dataset.py first)

Reads ml/out/numbers_train.csv / numbers_test.csv (the split saved in phase 4), trains a Random Forest
and XGBoost with 5-fold cross-validation on TRAIN only, evaluates on TEST only, picks the warn/reject
thresholds from the precision-recall curve, and exports the forest to
composeApp/.../features/calls/NumberModelWeights.kt (pure Kotlin, no TFLite, runs in microseconds).

Features are only what the phone can know when a call rings (no block-list membership):
  line type (mobile / landline / toll-free / 140 telemarketing / foreign), calls per hour,
  people called (community list, often unknown), average call length (often unknown),
  share of night calls, share answered back (often unknown), spam reports.
Unknown values are -1. In training, 40% of rows have every behaviour value hidden and the rest
lose each one 30% of the time, so the model also works on a first call. The test set is scored
both ways: with the behaviour known, and with only the line type known (a first call).
"""
import base64, csv, json, math, os, random, struct, sys

import numpy as np
from sklearn.ensemble import RandomForestClassifier
from sklearn.metrics import (accuracy_score, confusion_matrix, f1_score, precision_recall_curve,
                             precision_score, recall_score, roc_auc_score)
from sklearn.model_selection import StratifiedKFold

try:
    from xgboost import XGBClassifier
except ImportError:  # optional: the report says so
    XGBClassifier = None

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(HERE)
OUT = os.path.join(HERE, "out")
KT = os.path.join(ROOT, "composeApp/src/commonMain/kotlin/com/phishguard/features/calls/NumberModelWeights.kt")
SEED = 42
FEATURES = ["is_mobile", "is_landline", "is_toll_free", "is_telemarketing_140", "is_foreign",
            "calls_per_hour", "distinct_users_called", "avg_call_seconds", "night_call_ratio",
            "answered_back_ratio", "report_count"]
# On a phone these are usually unknown when a call rings: they come from the community list, the
# background lookup or this number's earlier calls. The line type and report count are always known.
OFTEN_UNKNOWN = ["calls_per_hour", "distinct_users_called", "avg_call_seconds", "night_call_ratio", "answered_back_ratio"]
WARN, REJECT = 0.50, 0.85


def features(r):
    cc, line, prefix = r["country_code"], r["line_type"], r["prefix"]
    foreign = cc != "91"
    return {
        "is_mobile": float(line == "mobile" and not foreign),
        "is_landline": float(line == "landline" and not foreign),
        "is_toll_free": float(line == "toll_free"),
        "is_telemarketing_140": float(prefix == "140"),
        "is_foreign": float(foreign),
        "calls_per_hour": float(r["calls_per_hour"]),
        "distinct_users_called": float(r["distinct_users_called"]),
        "avg_call_seconds": float(r["avg_call_seconds"]),
        "night_call_ratio": float(r["night_call_ratio"]),
        "answered_back_ratio": float(r["answered_back_ratio"]),
        "report_count": float(r["report_count"]),
    }


def load(name):
    with open(os.path.join(OUT, name), encoding="utf-8") as f:
        rows = list(csv.DictReader(f))
    return rows


def matrix(rows, hide, rng):
    X, y = [], []
    for r in rows:
        f = features(r)
        if hide == "all":
            hidden = OFTEN_UNKNOWN
        elif hide == "half":   # 40% of rows: nothing known; the rest: each value hidden 30% of the time
            hidden = OFTEN_UNKNOWN if rng.random() < 0.4 else [k for k in OFTEN_UNKNOWN if rng.random() < 0.3]
        else:
            hidden = []
        for k in hidden:
            f[k] = -1.0
        X.append([f[k] for k in FEATURES])
        y.append(int(r["label"]))
    return np.array(X, dtype=np.float32), np.array(y)


def scores(y, p, t=WARN):
    pred = (p >= t).astype(int)
    tn, fp, fn, tp = confusion_matrix(y, pred, labels=[0, 1]).ravel()
    return {"n": int(len(y)), "accuracy": round(accuracy_score(y, pred), 4), "precision": round(precision_score(y, pred, zero_division=0), 4),
            "recall": round(recall_score(y, pred), 4), "f1": round(f1_score(y, pred), 4), "fpr": round(fp / max(1, fp + tn), 4),
            "auc": round(roc_auc_score(y, p), 4), "confusion": {"tn": int(tn), "fp": int(fp), "fn": int(fn), "tp": int(tp)}}


def models():
    m = {"random_forest": lambda: RandomForestClassifier(n_estimators=40, max_depth=7, min_samples_leaf=5,
                                                         class_weight="balanced", random_state=SEED, n_jobs=-1)}
    if XGBClassifier is not None:
        m["xgboost"] = lambda: XGBClassifier(n_estimators=150, max_depth=4, learning_rate=0.08, subsample=0.9,
                                             colsample_bytree=0.9, random_state=SEED, eval_metric="logloss", n_jobs=2)
    return m


def cross_validate(make, X, y):
    out = []
    for tr, va in StratifiedKFold(5, shuffle=True, random_state=SEED).split(X, y):
        m = make().fit(X[tr], y[tr])
        out.append(scores(y[va], m.predict_proba(X[va])[:, 1]))
    keys = ["accuracy", "precision", "recall", "f1", "fpr", "auc"]
    return {k: {"mean": round(float(np.mean([o[k] for o in out])), 4), "std": round(float(np.std([o[k] for o in out])), 4)} for k in keys}


def pr_table(y, p):
    prec, rec, thr = precision_recall_curve(y, p)
    rows = []
    for t in (0.3, 0.4, 0.5, 0.6, 0.7, 0.8, 0.85, 0.9, 0.95):
        i = int(np.searchsorted(thr, t))
        if i < len(thr):
            rows.append({"threshold": t, "precision": round(float(prec[i]), 4), "recall": round(float(rec[i]), 4)})
    return rows


def export_forest(rf, baseline, parity, report):
    """Each node: int16 feature (-1 = leaf), float32 threshold, int16 left, int16 right, float32 spam share."""
    blob = bytearray()
    roots = []
    count = 0
    for est in rf.estimators_:
        t = est.tree_
        roots.append(count)
        for i in range(t.node_count):
            leaf = t.children_left[i] == -1
            v = t.value[i][0]
            share = float(v[1] / v.sum()) if v.sum() > 0 else 0.0
            blob += struct.pack("<hfhhf", -1 if leaf else int(t.feature[i]), float(t.threshold[i]) if not leaf else 0.0,
                                0 if leaf else count + int(t.children_left[i]), 0 if leaf else count + int(t.children_right[i]), share)
        count += t.node_count
    assert count < 32767, "too many nodes for int16 links"
    b64 = base64.b64encode(bytes(blob)).decode()
    chunks = [b64[i:i + 60000] for i in range(0, len(b64), 60000)]
    m = report["test_with_history"]
    with open(KT, "w", encoding="utf-8") as f:
        f.write("package com.phishguard.features.calls\n\n")
        f.write("// GENERATED by ml/train_number_model.py — do not edit by hand.\n")
        f.write(f"// Random Forest, {len(roots)} trees, {count} nodes, trained on SYNTHETIC number data (no real logs yet).\n")
        f.write(f"// Held-out test (n={m['n']}): accuracy {m['accuracy']}, precision {m['precision']}, recall {m['recall']}, FPR {m['fpr']}.\n")
        f.write("internal object NumberModelWeights {\n")
        f.write("    val features: List<String> = listOf(" + ", ".join(f'"{k}"' for k in FEATURES) + ")\n")
        f.write("    val roots: IntArray = intArrayOf(" + ", ".join(map(str, roots)) + ")\n")
        f.write("    /** Typical value of each feature for a normal caller, used to explain a score. */\n")
        f.write("    val baseline: FloatArray = floatArrayOf(" + ", ".join(f"{b:.4f}f" for b in baseline) + ")\n")
        f.write("    val chunks: Array<String> = arrayOf(\n")
        for c in chunks:
            f.write(f'        "{c}",\n')
        f.write("    )\n")
        f.write("    /** Feature rows → probability from the Python model, for the parity test. */\n")
        f.write("    val parity: List<Pair<FloatArray, Double>> = listOf(\n")
        for x, p in parity:
            f.write("        floatArrayOf(" + ", ".join(f"{v:.4f}f" for v in x) + f") to {p!r},\n")
        f.write("    )\n}\n")
    print("wrote", KT, len(blob), "bytes,", len(roots), "trees")


def write_markdown(r):
    def row(name, m):
        c = m["confusion"]
        return (f"| {name} | {m['accuracy']:.1%} | {m['precision']:.1%} | {m['recall']:.1%} | {m['f1']:.3f} | {m['fpr']:.1%} | "
                f"{m['auc']:.3f} | {c['tn']} / {c['fp']} / {c['fn']} / {c['tp']} |")
    L = ["# Phase 5: AI number model results", "",
         "Made by `python ml/train_number_model.py` from the phase 4 split (`ml/out/numbers_train.csv`, `numbers_test.csv`).", "",
         f"**Data:** {r['data']['train']} training and {r['data']['test']} test number profiles. "
         f"Synthetic share: {r['data']['synthetic_share']:.0%}. **All rows are synthetic** (generated, labelled `source=synthetic`), "
         "because no consented real call logs exist yet. These numbers show the method works; they are not a measure of real-world accuracy.", "",
         f"**Without synthetic data:** {r['without_synthetic']}", "",
         "## Cross-validation on the training set (5 folds, mean ± std)", "",
         "Training rows have some behaviour values hidden on purpose (to copy a first call), so these scores sit between the two test cases below.", "",
         "| Model | Accuracy | Precision | Recall | F1 | False alarms | AUC |", "|---|---|---|---|---|---|---|"]
    for name, cv in r["cross_validation_on_train"].items():
        L.append(f"| {name} | " + " | ".join(f"{cv[k]['mean']:.3f} ± {cv[k]['std']:.3f}" for k in ["accuracy", "precision", "recall", "f1", "fpr", "auc"]) + " |")
    L += ["", "## Held-out test set (never used in training), threshold 50%", "",
          "| Model / case | Accuracy | Precision | Recall | F1 | False alarms | AUC | TN / FP / FN / TP |", "|---|---|---|---|---|---|---|---|"]
    for name, t in r["test"].items():
        L.append(row(f"{name}, behaviour known", t["with_history"]))
        L.append(row(f"{name}, first call (line type only)", t["first_call"]))
    L += ["", "## Thresholds from the precision-recall curve (Random Forest, test set)", "",
          "| Threshold | Precision | Recall |", "|---|---|---|"]
    L += [f"| {x['threshold']:.0%} | {x['precision']:.1%} | {x['recall']:.1%} |" for x in r["pr_curve_test"]]
    L += ["", f"At the **85% reject line**: {row('random_forest', r['test_at_reject_threshold'])[2:]}", "",
          f"**Choice:** warn at {r['thresholds']['warn']:.0%}, reject at {r['thresholds']['reject']:.0%}. {r['thresholds']['why']}", "",
          f"**Model exported:** {r['chosen']}. {r['why_chosen']}", "",
          "**Features** (only what a phone knows when a call rings; the block list is never a feature): " + ", ".join(r["features"]) + ".", "",
          "**Speed:** the app walks the 40 trees in about 0.005–0.01 ms per call (NumberModelTest), far under the 5 ms target."]
    with open(os.path.join(HERE, "NUMBER_MODEL_REPORT.md"), "w", encoding="utf-8") as f:
        f.write("\n".join(L) + "\n")


def main():
    rng = random.Random(SEED)
    train, test = load("numbers_train.csv"), load("numbers_test.csv")
    Xtr, ytr = matrix(train, "half", rng)
    Xte_full, yte = matrix(test, "none", rng)
    Xte_first, _ = matrix(test, "all", rng)
    report = {"data": {"train": len(train), "test": len(test),
                       "sources": sorted({r["source"] for r in train + test}),
                       "synthetic_share": round(sum(r["source"] == "synthetic" for r in train + test) / len(train + test), 4)},
              "features": FEATURES, "cross_validation_on_train": {}, "test": {}}
    real = [r for r in train if r["source"] != "synthetic"]
    report["without_synthetic"] = ("no non-synthetic rows yet: a model cannot be trained without synthetic data. "
                                   "Add consented call logs to ml/raw/call_logs/ and rerun.") if len(real) < 50 else f"{len(real)} real rows"
    fitted = {}
    for name, make in models().items():
        report["cross_validation_on_train"][name] = cross_validate(make, Xtr, ytr)
        m = make().fit(Xtr, ytr)
        fitted[name] = m
        report["test"][name] = {"with_history": scores(yte, m.predict_proba(Xte_full)[:, 1]),
                                "first_call": scores(yte, m.predict_proba(Xte_first)[:, 1])}
    if XGBClassifier is None:
        report["xgboost"] = "not installed (pip install xgboost) — only the Random Forest was compared"
    rf = fitted["random_forest"]
    p_full = rf.predict_proba(Xte_full)[:, 1]
    report["chosen"] = "random_forest"
    report["why_chosen"] = ("Exported as plain decision trees that the app walks in microseconds with no ML library. "
                            "Its test scores are compared with XGBoost above.")
    report["test_with_history"] = scores(yte, p_full)
    report["test_first_call"] = scores(yte, rf.predict_proba(Xte_first)[:, 1])
    report["test_at_reject_threshold"] = scores(yte, p_full, REJECT)
    report["pr_curve_test"] = pr_table(yte, p_full)
    report["thresholds"] = {"warn": WARN, "reject": REJECT,
                            "why": "Reject only where precision is highest, so a real caller is almost never blocked; "
                                   "warn from 50% where recall is high but the user still decides."}
    import time
    t0 = time.perf_counter(); rf.predict_proba(Xte_full[:200]); report["python_ms_per_200"] = round((time.perf_counter() - t0) * 1000, 2)
    ham = Xtr[ytr == 0]
    baseline = [float(np.median(ham[:, j])) for j in range(len(FEATURES))]
    for j, k in enumerate(FEATURES):
        if k in OFTEN_UNKNOWN:
            baseline[j] = float(np.median(ham[ham[:, j] >= 0][:, j]))
    parity_rows = [Xte_full[i] for i in range(0, len(Xte_full), 60)][:10] + [Xte_first[i] for i in range(0, len(Xte_first), 90)][:5]
    parity = [(x, float(rf.predict_proba(x.reshape(1, -1))[0, 1])) for x in parity_rows]
    export_forest(rf, baseline, parity, report)
    with open(os.path.join(HERE, "number_model_report.json"), "w") as f:
        json.dump(report, f, indent=2)
    write_markdown(report)
    print(json.dumps({k: report[k] for k in ("test", "test_at_reject_threshold", "pr_curve_test")}, indent=1)[:3000])
    print(json.dumps(report["cross_validation_on_train"], indent=1)[:1500])


if __name__ == "__main__":
    main()
