"""Checks for the phase 4 dataset builder.  Run:  python -m unittest ml/test_build_dataset.py"""
import csv
import os
import re
import shutil
import sys
import tempfile
import unittest

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import build_dataset as B  # noqa: E402


def read(name):
    with open(os.path.join(B.OUT, name), encoding="utf-8") as f:
        return list(csv.DictReader(f))


class BuildDatasetTest(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        # a consented call log with real-looking numbers, to prove they never reach the output
        cls.raw = os.path.join(B.HERE, "raw", "call_logs")
        cls.made_raw = not os.path.exists(cls.raw)
        os.makedirs(cls.raw, exist_ok=True)
        cls.log = os.path.join(cls.raw, "_unittest_log.csv")
        with open(cls.log, "w", newline="") as f:
            w = csv.writer(f)
            w.writerow(["number", "user_id", "start_time", "duration_seconds", "direction", "reported", "label", "consent"])
            w.writerow(["+91 98765 43210", "u1", "2026-12-01T22:10:00", "12", "in", "1", "1", "yes"])
            w.writerow(["+91 98765 43210", "u2", "2026-12-01T23:30:00", "8", "in", "1", "1", "yes"])
            w.writerow(["+91 91234 56789", "u1", "2026-12-02T10:00:00", "240", "in", "0", "0", "yes"])
            w.writerow(["+91 91234 56789", "u1", "2026-12-02T11:00:00", "60", "out", "0", "0", "yes"])
            w.writerow(["+91 99999 11111", "u3", "2026-12-02T10:00:00", "30", "in", "0", "0", "no"])   # no consent
        cls.real_out = B.OUT
        B.OUT = tempfile.mkdtemp(prefix="phishguard_out_")   # never touch the real ml/out
        cls.report = B.main(synthetic_count=500)

    @classmethod
    def tearDownClass(cls):
        os.remove(cls.log)
        shutil.rmtree(B.OUT, ignore_errors=True)
        B.OUT = cls.real_out
        if cls.made_raw:
            shutil.rmtree(os.path.join(B.HERE, "raw"), ignore_errors=True)

    def test_outputs_exist(self):
        for name in ["messages_train.csv", "messages_test.csv", "numbers_train.csv", "numbers_test.csv", "split.json", "data_report.md"]:
            self.assertTrue(os.path.exists(os.path.join(B.OUT, name)), name)

    def test_no_raw_numbers_anywhere(self):
        for name in os.listdir(B.OUT):
            with open(os.path.join(B.OUT, name), encoding="utf-8") as f:
                text = f.read()
            for raw in ["9876543210", "9123456789", "9999911111"]:
                self.assertNotIn(raw, text, f"{raw} found in {name}")
        self.assertEqual([], B.check_no_raw_numbers([os.path.join(B.OUT, n) for n in os.listdir(B.OUT) if n.endswith(".csv")]))

    def test_consent_is_required_and_logs_are_aggregated(self):
        logs = [r for r in read("numbers_train.csv") + read("numbers_test.csv") if r["source"] == "consented_log"]
        self.assertEqual(2, len(logs))            # the row without consent was skipped
        spam = next(r for r in logs if r["label"] == "1")
        self.assertEqual("2", spam["distinct_users_called"])
        self.assertEqual("1.0", spam["night_call_ratio"])
        normal = next(r for r in logs if r["label"] == "0")
        self.assertEqual("1.0", normal["answered_back_ratio"])
        self.assertEqual(1, self.report["removed_or_skipped"].get("call_log_rows_without_consent_skipped"))

    def test_no_group_on_both_sides_of_the_split(self):
        tr, te = read("messages_train.csv"), read("messages_test.csv")
        self.assertFalse({r["group"] for r in tr} & {r["group"] for r in te})
        ntr, nte = read("numbers_train.csv"), read("numbers_test.csv")
        self.assertFalse({r["number_hash"] for r in ntr} & {r["number_hash"] for r in nte})
        share = len(te) / (len(tr) + len(te))
        self.assertTrue(0.15 < share < 0.25, share)

    def test_labels_valid_and_synthetic_tagged(self):
        for r in read("messages_train.csv") + read("messages_test.csv"):
            self.assertIn(r["label"], ("phishing", "legit"))
            self.assertIn(r["source"], ("public_dataset", "pack_sample", "synthetic"))
        for r in read("numbers_train.csv") + read("numbers_test.csv"):
            self.assertIn(r["label"], ("0", "1"))
            if r["number_hash"].startswith("syn-"):
                self.assertEqual("synthetic", r["source"])

    def test_no_duplicate_texts(self):
        texts = [" ".join(r["text"].lower().split()) for r in read("messages_train.csv") + read("messages_test.csv")]
        self.assertEqual(len(texts), len(set(texts)))

    def test_helpers(self):
        self.assertEqual("hi", B.language_of("आपका खाता बंद"))
        self.assertEqual("hinglish", B.language_of("Aapka parcel atka hua hai, link kholein turant"))
        self.assertEqual("en", B.language_of("Your order has shipped"))
        self.assertEqual("Call 00000 00000 now", B.mask_numbers_in_text("Call 98765 43210 now"))
        self.assertEqual("Rs 5000 only", B.mask_numbers_in_text("Rs 5000 only"))
        self.assertEqual(B.template_key("Win Rs 5000 now!"), B.template_key("WIN Rs 7000 NOW"))
        self.assertEqual("140", B.number_info("1400000001")["prefix"])
        self.assertEqual("sbi-kyc.in", B.link_domain("update at http://sbi-kyc.in/login now"))


if __name__ == "__main__":
    unittest.main()
