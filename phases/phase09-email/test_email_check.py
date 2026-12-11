import email
import email.policy
import os
import unittest

import email_check as E

HERE = os.path.dirname(os.path.abspath(__file__))


def load(name):
    with open(os.path.join(HERE, "samples", name), "rb") as f:
        return email.message_from_binary_file(f, policy=email.policy.default)


class EmailCheckTest(unittest.TestCase):
    def test_phishing_sample_warns(self):
        r = E.check_message(load("phishing.eml"))
        self.assertIn(r["verdict"], ("WARN", "BLOCK"))
        self.assertTrue(any("DMARC" in x or "SPF" in x for x in r["reasons"]))
        self.assertEqual(1, len(r["attachments"]))

    def test_legit_sample_is_ok(self):
        self.assertEqual("OK", E.check_message(load("legit.eml"))["verdict"])

    def test_ai_model_matches_app_weights(self):
        if E.MODEL is None:
            self.skipTest("numpy/sklearn not installed")
        self.assertGreater(E.ai_probability("Your account will be blocked. Update KYC now at http://x.in"), 0.5)
        self.assertLess(E.ai_probability("Hi, are we still meeting at 4 for the project?"), 0.5)


if __name__ == "__main__":
    unittest.main()
