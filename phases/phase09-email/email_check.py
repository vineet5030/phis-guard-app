"""
Phase 9 reference: check an email for phishing (Python, read-only).

    python email_check.py samples/phishing.eml
    python email_check.py --imap imap.gmail.com you@gmail.com      (app password; read-only, last 10 mails)

What it checks, all on this computer:
  1. SPF, DKIM and DMARC results from the Authentication-Results header (added by the receiving server)
  2. Sender tricks: display name claims a brand but the address is elsewhere; Reply-To on another domain
  3. Links: extracted from text and HTML, checked with the same URL rules as the backend
  4. Attachments: SHA-256 hash only (the file is never sent anywhere); risky types flagged
  5. Text: the SAME AI text model the app ships (weights read from TextModelWeights.kt) + scam phrases
Only hashes or URLs would ever go to the backend (/check/link, /check/file); this script sends nothing.
The Android app does the same through the Gmail API with the read-only scope (gmail.readonly) or IMAP.
"""
import base64
import email
import email.policy
import hashlib
import html
import imaplib
import math
import os
import re
import struct
import sys
from urllib.parse import urlparse

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.abspath(os.path.join(HERE, "..", ".."))
sys.path.insert(0, os.path.join(ROOT, "ml"))
try:
    from train_text_model import features   # same feature hashing as the app
except Exception:                            # numpy/sklearn missing: run without the AI vote
    features = None

WEIGHTS_KT = os.path.join(ROOT, "composeApp/src/commonMain/kotlin/com/phishguard/features/scoring/TextModelWeights.kt")
BRANDS = ["sbi", "hdfc", "icici", "axis", "paytm", "phonepe", "amazon", "flipkart", "google", "microsoft", "apple", "netflix", "uidai", "income tax"]
RISKY_EXT = (".exe", ".apk", ".scr", ".js", ".vbs", ".bat", ".cmd", ".zip", ".rar", ".iso", ".html", ".htm", ".docm", ".xlsm")
PHRASES = {"verify your password": 2.0, "account is locked": 1.5, "account will be blocked": 1.5, "kyc": 1.2, "suspended": 0.8,
           "urgent": 0.7, "click here": 0.8, "within 24 hours": 1.0, "confirm your identity": 1.5, "unusual activity": 1.0,
           "lottery": 1.5, "you have won": 1.5, "refund": 0.6, "invoice attached": 0.8}


def load_text_model():
    if features is None or not os.path.exists(WEIGHTS_KT):
        return None
    chunks = re.findall(r'^\s+"([A-Za-z0-9+/=]{100,})",$', open(WEIGHTS_KT, encoding="utf-8").read(), re.M)
    blob = base64.b64decode("".join(chunks))
    count, bias, scale = struct.unpack_from("<idd", blob, 0)
    w = {}
    for k in range(count):
        i, v = struct.unpack_from("<ih", blob, 20 + 6 * k)
        w[i] = v * scale
    return bias, w


MODEL = load_text_model()


def ai_probability(text):
    if MODEL is None:
        return None
    bias, w = MODEL
    z = bias + sum(v * w.get(i, 0.0) for i, v in features(text).items())
    return 1 / (1 + math.exp(-z))


def domain_of(addr):
    m = re.search(r"@([\w.-]+)", addr or "")
    return m.group(1).lower() if m else ""


def base_domain(d):
    parts = d.split(".")
    return ".".join(parts[-3:]) if len(parts) >= 3 and parts[-2] in ("co", "gov", "ac", "org", "net") else ".".join(parts[-2:])


def url_risk(url):
    p = urlparse(url if "://" in url else "http://" + url)
    host = (p.hostname or "").lower()
    why = []
    if p.scheme == "http": why.append("not secure (http)")
    if re.fullmatch(r"[\d.]+", host): why.append("IP address instead of a name")
    if host in {"bit.ly", "tinyurl.com", "t.co", "goo.gl", "is.gd", "cutt.ly", "rb.gy"}: why.append("link shortener")
    brand = next((b for b in BRANDS if b.replace(" ", "") in host), None)
    if brand and not host.endswith((".com", ".co.in", ".gov.in", ".in")): why.append(f"'{brand}' in an unofficial domain")
    if host.count("-") >= 2: why.append("many hyphens")
    return host, why


def check_message(msg):
    signals = []  # (weight, reason)
    auth = " ".join(msg.get_all("Authentication-Results", []) or []).lower()
    for mech in ("spf", "dkim", "dmarc"):
        m = re.search(mech + r"=(\w+)", auth)
        res = m.group(1) if m else "none"
        if res in ("fail", "softfail", "permerror"):
            signals.append((2.0 if mech == "dmarc" else 1.2, f"{mech.upper()} {res}: the sender may be faked"))
        elif res == "none" and mech == "dmarc":
            signals.append((0.3, "No DMARC result"))
    from_name, from_addr = email.utils.parseaddr(msg.get("From", ""))
    fdom = domain_of(from_addr)
    brand = next((b for b in BRANDS if b in from_name.lower()), None)
    if brand and brand.replace(" ", "") not in fdom:
        signals.append((2.0, f"Name says '{from_name}' but the address is {from_addr}"))
    reply = email.utils.parseaddr(msg.get("Reply-To", ""))[1]
    if reply and base_domain(domain_of(reply)) != base_domain(fdom):
        signals.append((1.2, f"Replies go to a different domain ({domain_of(reply)})"))

    text_parts, links, attachments = [], set(), []
    for part in msg.walk():
        if part.get_content_maintype() == "multipart":
            continue
        fn = part.get_filename()
        if fn:
            data = part.get_payload(decode=True) or b""
            attachments.append((fn, hashlib.sha256(data).hexdigest()))
            if fn.lower().endswith(RISKY_EXT):
                signals.append((2.0, f"Risky attachment type: {fn}"))
            continue
        ctype = part.get_content_type()
        if ctype in ("text/plain", "text/html"):
            body = part.get_content() if hasattr(part, "get_content") else part.get_payload(decode=True).decode(errors="replace")
            if ctype == "text/html":
                links.update(re.findall(r'href=["\']([^"\']+)', body, re.I))
                body = html.unescape(re.sub(r"<[^>]+>", " ", body))
            text_parts.append(body)
    text = " ".join([msg.get("Subject", "")] + text_parts)
    links.update(re.findall(r"https?://[^\s<>\"')]+", text))
    for url in sorted(links):
        if url.startswith(("http", "www")):
            host, why = url_risk(url)
            if why:
                signals.append((1.0 + 0.4 * len(why), f"Link {host}: " + ", ".join(why)))
    low = " ".join(text.lower().split())
    for ph, w in PHRASES.items():
        if ph in low:
            signals.append((w, f"Says \"{ph}\""))
    p = ai_probability(text)
    if p is not None:
        weight = max(-0.5, min(4.5, 1.2 * math.log(max(p, 1e-6) / max(1 - p, 1e-6))))
        signals.append((weight, f"AI text model: {round(p * 100)}% likely spam or scam"))
    z = -3.0 + sum(w for w, _ in signals)
    score = 1 / (1 + math.exp(-z))
    verdict = "BLOCK" if score >= 0.85 else "WARN" if score >= 0.5 else "OK"
    reasons = [r for w, r in sorted(signals, key=lambda s: -s[0]) if w > 0][:5]
    return {"verdict": verdict, "score": round(score, 3), "reasons": reasons,
            "links": sorted(links), "attachments": attachments, "from": from_addr}


def show(name, res):
    print(f"\n{name}\n  {res['verdict']} ({round(res['score'] * 100)}%) from {res['from']}")
    for r in res["reasons"]:
        print("   -", r)
    for fn, h in res["attachments"]:
        print(f"   attachment {fn} sha256 {h[:16]}…")


def main(argv):
    if len(argv) >= 3 and argv[0] == "--imap":
        import getpass
        box = imaplib.IMAP4_SSL(argv[1])
        box.login(argv[2], getpass.getpass("App password: "))
        box.select("INBOX", readonly=True)            # read-only: nothing is changed or marked read
        _, ids = box.search(None, "ALL")
        for i in ids[0].split()[-10:]:
            _, data = box.fetch(i, "(BODY.PEEK[])")
            msg = email.message_from_bytes(data[0][1], policy=email.policy.default)
            show(msg.get("Subject", "(no subject)"), check_message(msg))
        box.logout()
        return
    for path in argv or [os.path.join(HERE, "samples", f) for f in sorted(os.listdir(os.path.join(HERE, "samples")))]:
        with open(path, "rb") as f:
            show(os.path.basename(path), check_message(email.message_from_binary_file(f, policy=email.policy.default)))


if __name__ == "__main__":
    main(sys.argv[1:])
