# Phase 5: AI number model results

Made by `python ml/train_number_model.py` from the phase 4 split (`ml/out/numbers_train.csv`, `numbers_test.csv`).

**Data:** 2400 training and 600 test number profiles. Synthetic share: 100%. **All rows are synthetic** (generated, labelled `source=synthetic`), because no consented real call logs exist yet. These numbers show the method works; they are not a measure of real-world accuracy.

**Without synthetic data:** no non-synthetic rows yet: a model cannot be trained without synthetic data. Add consented call logs to ml/raw/call_logs/ and rerun.

## Cross-validation on the training set (5 folds, mean ± std)

Training rows have some behaviour values hidden on purpose (to copy a first call), so these scores sit between the two test cases below.

| Model | Accuracy | Precision | Recall | F1 | False alarms | AUC |
|---|---|---|---|---|---|---|
| random_forest | 0.938 ± 0.003 | 0.953 ± 0.013 | 0.888 ± 0.013 | 0.919 ± 0.004 | 0.029 ± 0.008 | 0.974 ± 0.002 |
| xgboost | 0.940 ± 0.003 | 0.964 ± 0.011 | 0.883 ± 0.010 | 0.921 ± 0.004 | 0.022 ± 0.007 | 0.979 ± 0.002 |

## Held-out test set (never used in training), threshold 50%

| Model / case | Accuracy | Precision | Recall | F1 | False alarms | AUC | TN / FP / FN / TP |
|---|---|---|---|---|---|---|---|
| random_forest, behaviour known | 99.3% | 99.2% | 99.2% | 0.992 | 0.5% | 0.999 | 359 / 2 / 2 / 237 |
| random_forest, first call (line type only) | 88.2% | 94.2% | 74.9% | 0.835 | 3.0% | 0.913 | 350 / 11 / 60 / 179 |
| xgboost, behaviour known | 99.5% | 99.6% | 99.2% | 0.994 | 0.3% | 1.000 | 360 / 1 / 2 / 237 |
| xgboost, first call (line type only) | 88.0% | 94.7% | 74.1% | 0.831 | 2.8% | 0.914 | 351 / 10 / 62 / 177 |

## Thresholds from the precision-recall curve (Random Forest, test set)

| Threshold | Precision | Recall |
|---|---|---|
| 30% | 94.1% | 99.6% |
| 40% | 97.1% | 99.2% |
| 50% | 99.2% | 99.2% |
| 60% | 99.6% | 97.5% |
| 70% | 99.6% | 96.2% |
| 80% | 100.0% | 95.0% |
| 85% | 100.0% | 91.6% |
| 90% | 100.0% | 86.2% |
| 95% | 100.0% | 79.5% |

At the **85% reject line**: random_forest | 96.7% | 100.0% | 91.6% | 0.956 | 0.0% | 0.999 | 361 / 0 / 20 / 219 |

**Choice:** warn at 50%, reject at 85%. Reject only where precision is highest, so a real caller is almost never blocked; warn from 50% where recall is high but the user still decides.

**Model exported:** random_forest. Exported as plain decision trees that the app walks in microseconds with no ML library. Its test scores are compared with XGBoost above.

**Features** (only what a phone knows when a call rings; the block list is never a feature): is_mobile, is_landline, is_toll_free, is_telemarketing_140, is_foreign, calls_per_hour, distinct_users_called, avg_call_seconds, night_call_ratio, answered_back_ratio, report_count.

**Speed:** the app walks the 40 trees in about 0.005–0.01 ms per call (NumberModelTest), far under the 5 ms target.
