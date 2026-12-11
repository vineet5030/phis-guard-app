import os
import tempfile

os.environ["PHISHGUARD_DB"] = os.path.join(tempfile.mkdtemp(), "test.db")
for k in ("NUMVERIFY_KEY", "VERIPHONE_KEY", "GOOGLE_SAFE_BROWSING_KEY", "VIRUSTOTAL_KEY"):
    os.environ[k] = ""     # tests never call real APIs

from fastapi.testclient import TestClient  # noqa: E402

from app.main import app, vote  # noqa: E402

c = TestClient(app)


def test_health():
    r = c.get("/health").json()
    assert r["status"] == "ok"


def test_number_check_and_cache():
    r = c.post("/check/number", json={"number": "+91 98765 43210"}).json()
    assert r["decision"] == "allow" and r["cached"] is False
    assert "9876543210" not in str(r)                 # never echoes the raw number
    assert c.post("/check/number", json={"number": "09876543210"}).json()["cached"] is True


def test_140_series_warns():
    r = c.post("/check/number", json={"number": "1400000001"}).json()
    assert r["score"] >= 0.5


def test_reports_raise_the_community_score_and_sync():
    for _ in range(3):
        c.post("/report", json={"number": "+919000000031", "kind": "spam", "channel": "call", "scam_type": "fake_kyc", "region": "Indore"})
    r = c.post("/check/number", json={"number": "+919000000031"}).json()
    assert r["decision"] in ("warn", "reject") and "community" in r["sources"]
    items = c.get("/sync").json()["items"]
    assert any(i["score"] >= 0.95 for i in items)
    assert all("9000000031" not in str(i) for i in items)
    assert c.get("/stats").json()["by_region"]["Indore"] == 3


def test_not_spam_cancels():
    c.post("/report", json={"number": "+919000000077", "kind": "spam"})
    c.post("/report", json={"number": "+919000000077", "kind": "not_spam"})
    assert c.post("/report", json={"number": "+919000000077", "kind": "not_spam"}).json()["community"]["score"] == 0.0


def test_link_rules_without_keys():
    bad = c.post("/check/link", json={"url": "http://sbi-kyc-update.xyz/login"}).json()
    good = c.post("/check/link", json={"url": "https://www.google.com"}).json()
    assert bad["score"] > good["score"] and bad["decision"] in ("warn", "reject")


def test_bad_input():
    assert c.post("/check/number", json={"number": "hello"}).status_code == 400
    assert c.post("/report", json={"kind": "maybe"}).status_code == 422


def test_vote_confidence():
    assert vote([])["score"] is None
    one = vote([{"source": "phonenumbers", "score": 0.9, "reason": "x"}])
    assert one["confidence"] <= 0.4
