"""The lookup sources. Each returns {"source", "score" 0..1, "reason"} or None when it can't answer.
Every network source is skipped when its key is missing, rate-limited, or fails: the vote uses whatever answered."""
import base64
import re
import time
from collections import defaultdict, deque
from urllib.parse import urlparse

import httpx
import phonenumbers
from phonenumbers import PhoneNumberType, carrier

from . import config

_calls = defaultdict(deque)


def allowed(name: str) -> bool:
    """Simple per-minute rate limit for free tiers."""
    now = time.time()
    q = _calls[name]
    while q and now - q[0] > 60:
        q.popleft()
    if len(q) >= config.RATE_LIMITS.get(name, 30):
        return False
    q.append(now)
    return True


def normalise(raw: str):
    try:
        n = phonenumbers.parse(raw, "IN")
        if not phonenumbers.is_possible_number(n):
            return None, None
        return phonenumbers.format_number(n, phonenumbers.PhoneNumberFormat.E164), n
    except phonenumbers.NumberParseException:
        return None, None


def prefix_of(e164: str) -> str:
    if e164.startswith("+91"):
        local = e164[3:]
        for s in ("1800", "1860", "140", "160"):
            if local.startswith(s):
                return s
        return local[:2]
    return e164[:4]


# ---------------- numbers
async def community(store, h: str):
    c = store.community(h)
    if c is None:
        return None
    return {"source": "community", "score": c["score"],
            "reason": f"{c['spam_reports']} spam report(s), {c['not_spam_reports']} not-spam"}


async def phonenumbers_check(e164: str, n):
    t = phonenumbers.number_type(n)
    local = e164[3:] if e164.startswith("+91") else ""
    if local.startswith("140"):
        return {"source": "phonenumbers", "score": 0.8, "reason": "140 series is for telemarketing"}
    if not phonenumbers.is_valid_number(n):
        return {"source": "phonenumbers", "score": 0.7, "reason": "Not a valid number for its country"}
    if not e164.startswith("+91"):
        return {"source": "phonenumbers", "score": 0.55, "reason": "Foreign number"}
    if t == PhoneNumberType.VOIP:
        return {"source": "phonenumbers", "score": 0.6, "reason": "VoIP line"}
    name = carrier.name_for_number(n, "en")
    return {"source": "phonenumbers", "score": 0.2, "reason": "Valid Indian " + ("mobile" if t in (PhoneNumberType.MOBILE, PhoneNumberType.FIXED_LINE_OR_MOBILE) else "number") + (f" ({name})" if name else "")}


async def numverify(client, e164: str):
    if not config.NUMVERIFY_KEY or not allowed("numverify"):
        return None
    r = await client.get("http://apilayer.net/api/validate", params={"access_key": config.NUMVERIFY_KEY, "number": e164.lstrip("+")})
    d = r.json()
    if "valid" not in d:
        return None
    if not d["valid"]:
        return {"source": "numverify", "score": 0.7, "reason": "Numverify: number not valid"}
    return {"source": "numverify", "score": 0.3, "reason": f"Numverify: valid {d.get('line_type') or ''} line".replace("  ", " ")}


async def veriphone(client, e164: str):
    if not config.VERIPHONE_KEY or not allowed("veriphone"):
        return None
    r = await client.get("https://api.veriphone.io/v2/verify", params={"phone": e164, "key": config.VERIPHONE_KEY})
    d = r.json()
    if d.get("status") != "success":
        return None
    if not d.get("phone_valid"):
        return {"source": "veriphone", "score": 0.7, "reason": "Veriphone: number not valid"}
    return {"source": "veriphone", "score": 0.3, "reason": f"Veriphone: valid {d.get('phone_type', '')} line"}


# ---------------- links
SHORTENERS = {"bit.ly", "tinyurl.com", "t.co", "goo.gl", "is.gd", "cutt.ly", "rb.gy", "shorturl.at"}
BRANDS = ["sbi", "hdfc", "icici", "axis", "paytm", "phonepe", "amazon", "flipkart", "uidai", "aadhaar", "kyc", "upi", "npci"]


async def url_rules(url: str):
    p = urlparse(url if "://" in url else "http://" + url)
    host = (p.hostname or "").lower()
    score, why = 0.1, []
    if p.scheme == "http":
        score += 0.2; why.append("not secure (http)")
    if re.fullmatch(r"[\d.]+", host):
        score += 0.4; why.append("uses an IP address")
    if host in SHORTENERS:
        score += 0.3; why.append("link shortener hides the real site")
    brand = next((b for b in BRANDS if b in host), None)
    if brand and not host.endswith((".gov.in", ".co.in", ".com")):
        score += 0.4; why.append(f"uses '{brand}' in an unofficial domain")
    if host.count("-") >= 2:
        score += 0.15; why.append("many hyphens in the domain")
    return {"source": "url_rules", "score": min(score, 0.95), "reason": ", ".join(why) or "no warning signs in the address"}


async def safe_browsing(client, url: str):
    if not config.SAFE_BROWSING_KEY or not allowed("safe_browsing"):
        return None
    body = {"client": {"clientId": "phishguard", "clientVersion": "0.6"},
            "threatInfo": {"threatTypes": ["MALWARE", "SOCIAL_ENGINEERING", "UNWANTED_SOFTWARE"], "platformTypes": ["ANY_PLATFORM"],
                           "threatEntryTypes": ["URL"], "threatEntries": [{"url": url}]}}
    r = await client.post(f"https://safebrowsing.googleapis.com/v4/threatMatches:find?key={config.SAFE_BROWSING_KEY}", json=body)
    m = r.json().get("matches")
    return {"source": "safe_browsing", "score": 0.98 if m else 0.05,
            "reason": "Google Safe Browsing: " + (m[0]["threatType"].lower().replace("_", " ") if m else "not listed")}


async def virustotal(client, url: str):
    if not config.VIRUSTOTAL_KEY or not allowed("virustotal"):
        return None
    vid = base64.urlsafe_b64encode(url.encode()).decode().strip("=")
    r = await client.get(f"https://www.virustotal.com/api/v3/urls/{vid}", headers={"x-apikey": config.VIRUSTOTAL_KEY})
    if r.status_code != 200:
        return None
    stats = r.json()["data"]["attributes"]["last_analysis_stats"]
    bad = stats.get("malicious", 0) + stats.get("suspicious", 0)
    return {"source": "virustotal", "score": min(0.98, 0.1 + 0.2 * bad), "reason": f"VirusTotal: {bad} engines flag it"}


async def virustotal_file(client, sha256: str):
    if not config.VIRUSTOTAL_KEY or not allowed("virustotal"):
        return None
    r = await client.get(f"https://www.virustotal.com/api/v3/files/{sha256}", headers={"x-apikey": config.VIRUSTOTAL_KEY})
    if r.status_code == 404:
        return {"source": "virustotal", "score": 0.3, "reason": "VirusTotal has never seen this file"}
    if r.status_code != 200:
        return None
    stats = r.json()["data"]["attributes"]["last_analysis_stats"]
    bad = stats.get("malicious", 0) + stats.get("suspicious", 0)
    return {"source": "virustotal", "score": min(0.98, 0.1 + 0.15 * bad), "reason": f"VirusTotal: {bad} engines flag this file"}
