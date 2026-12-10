# backend/: shared reputation service (later)

Language: **Go** (fast at many small requests, like Airtel's decision services).

Purpose: share anonymous "reported as spam" counts for numbers and domains across all
PhishGuard users, so a new scam number is known after a few reports.

The phone will only ever *sync* this list in the background. It never waits for the
server during a call, so the 5 ms on-device decision is unaffected.
