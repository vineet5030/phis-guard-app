# ml/: training the scoring weights (next step)

Language: **Python** (runs on your PC, not on the phone).

Plan:
1. Datasets: UCI SMS Spam Collection, Mendeley SMS Phishing dataset, PhishTank/OpenPhish URL lists,
   SpamAssassin email corpus (all public).
2. Turn each example into the same signals the app uses (`features/*Analyzer.kt`).
3. Fit a logistic regression. Its coefficients replace the hand-set weights, and its intercept
   replaces `Thresholds.BIAS`. The app's maths (sigmoid of the weighted sum) stays the same, so
   the 5 ms speed is unchanged.
4. Export the numbers to a small file the app reads.

Nothing here is needed to build or run the app today.
