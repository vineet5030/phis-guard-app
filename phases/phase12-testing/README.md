# Phase 12: tests and the multi-hour test

Already automated (run on the PC): `gradlew.bat :composeApp:desktopTest` runs 70 tests: call pipeline
(order, fail-open, number keys, timing), local list index and Bloom filter, speed benchmark (100,000
numbers), both AI models (parity with Python, speed), demo run (12/12 calls, 13/13 messages), and the
held-out message test. Python: `python -m unittest ml/test_build_dataset.py`, backend `python -m pytest`,
email `python -m unittest test_email_check.py`.

For the real-phone run: `TEST_PLAN.md` (what to do every 20–30 minutes and the break-it tests),
`results_template.csv` (fill one row per check), `python summarise.py results.csv` (results table),
`crash_watch.bat` (saves crash logs, screening role and battery level every 10 minutes).
