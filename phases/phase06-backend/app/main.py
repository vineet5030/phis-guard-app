"""
PhishGuard backend (phase 6). Run:  uvicorn app.main:app --reload --port 8000
Docs at http://localhost:8000/docs

The phone calls these AFTER a call or message, in the background. The call itself is always
decided on the phone first; the backend only improves the cached score for next time, and the
app works fully with the backend stopped.
"""
import asyncio
import hashlib
import time
from typing import Optional

import httpx
from fastapi import FastAPI, HTTPException
from fastapi.middleware.cors import CORSMiddleware
from pydantic import BaseModel, Field

from . import config, sources
from .store import Store, number_hash

app = FastAPI(title="PhishGuard AI backend", version="0.6.0")
app.add_middleware(CORSMiddleware, allow_origins=["*"], allow_methods=["GET", "POST"], allow_headers=["*"])
store = Store()
STARTED = time.time()


class NumberIn(BaseModel):
    number: str = Field(..., examples=["+919000000042"])


class LinkIn(BaseModel):
    url: str = Field(..., examples=["http://secure-kyc-update.example/login"])


class FileIn(BaseModel):
    sha256: str = Field(..., min_length=64, max_length=64)


class ReportIn(BaseModel):
    number: Optional[str] = None          # hashed here, never stored raw
    kind: str = Field("spam", pattern="^(spam|not_spam)$")
    channel: str = Field("call", pattern="^(call|sms|whatsapp|email|link)$")
    scam_type: str = "unknown"
    language: str = "en"
    region: str = ""                      # city or district only, optional, with consent


def vote(results):
    """Weighted vote of whatever answered. Confidence drops when few sources answered."""
    answered = [r for r in results if r]
    if not answered:
        return {"score": None, "confidence": 0.0, "sources": [], "reasons": ["No source answered in time"]}
    w = [config.WEIGHTS.get(r["source"], 1.0) for r in answered]
    score = sum(r["score"] * x for r, x in zip(answered, w)) / sum(w)
    confidence = min(1.0, sum(w) / 5.0)
    if len(answered) == 1:
        confidence = min(confidence, 0.4)
    tier = "reject" if score >= 0.85 else "warn" if score >= 0.5 else "allow"
    return {"score": round(score, 3), "decision": tier, "confidence": round(confidence, 2),
            "sources": [r["source"] for r in answered], "reasons": [r["reason"] for r in answered]}


async def gather_with_timeout(coros):
    """Run all lookups in parallel; after 1.5 s use whatever has answered."""
    tasks = [asyncio.ensure_future(c) for c in coros]
    done, pending = await asyncio.wait(tasks, timeout=config.LOOKUP_TIMEOUT_S)
    for t in pending:
        t.cancel()
    out = []
    for t in done:
        try:
            out.append(t.result())
        except Exception:
            out.append(None)          # a failing API never breaks the answer
    return out


@app.get("/health")
async def health():
    return {"status": "ok", "uptime_s": round(time.time() - STARTED),
            "sources": {"numverify": bool(config.NUMVERIFY_KEY), "veriphone": bool(config.VERIPHONE_KEY),
                        "safe_browsing": bool(config.SAFE_BROWSING_KEY), "virustotal": bool(config.VIRUSTOTAL_KEY)}}


@app.post("/check/number")
async def check_number(body: NumberIn):
    e164, parsed = sources.normalise(body.number)
    if not e164:
        raise HTTPException(400, "Not a phone number")
    h = number_hash(e164)
    cached = store.cache_get("n:" + h)
    if cached:
        return {**cached, "cached": True}
    async with httpx.AsyncClient(timeout=config.LOOKUP_TIMEOUT_S) as client:
        results = await gather_with_timeout([
            sources.community(store, h), sources.phonenumbers_check(e164, parsed),
            sources.numverify(client, e164), sources.veriphone(client, e164)])
    res = {"number_hash": h, "prefix": sources.prefix_of(e164), **vote(results)}
    if res["score"] is not None:
        store.cache_put("n:" + h, res)
    return {**res, "cached": False}


@app.post("/check/link")
async def check_link(body: LinkIn):
    key = "u:" + hashlib.sha256(body.url.encode()).hexdigest()
    cached = store.cache_get(key)
    if cached:
        return {**cached, "cached": True}
    async with httpx.AsyncClient(timeout=config.LOOKUP_TIMEOUT_S) as client:
        results = await gather_with_timeout([sources.url_rules(body.url), sources.safe_browsing(client, body.url),
                                             sources.virustotal(client, body.url)])
    res = vote(results)
    store.cache_put(key, res)
    return {**res, "cached": False}


@app.post("/check/file")
async def check_file(body: FileIn):
    """The phone sends only the file's SHA-256, never the file."""
    async with httpx.AsyncClient(timeout=config.LOOKUP_TIMEOUT_S) as client:
        results = await gather_with_timeout([sources.virustotal_file(client, body.sha256.lower())])
    return vote(results)


@app.post("/report")
async def report(body: ReportIn):
    h, prefix = "", ""
    if body.number:
        e164, _ = sources.normalise(body.number)
        if not e164:
            raise HTTPException(400, "Not a phone number")
        h, prefix = number_hash(e164), sources.prefix_of(e164)
    store.add_report(h, prefix, body.kind, body.channel, body.scam_type, body.language, body.region[:60])
    return {"ok": True, "number_hash": h, "community": store.community(h) if h else None}


@app.get("/sync")
async def sync(since: float = 0.0):
    """The shared spam list (hashes and scores only) changed since `since`, for the phone's local list."""
    items = store.shared_list(since)
    return {"now": time.time(), "count": len(items), "items": items}


@app.get("/stats")
async def stats():
    """Aggregated counts for the dashboard (no numbers, no message text)."""
    return store.stats()
