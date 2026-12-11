# Phase 7 in the Android app (for the Java version)

1. Add Firebase to the app (google-services.json from the Firebase console, never committed),
   `firebase-auth` and `firebase-firestore`. Sign in with `FirebaseAuth.getInstance().signInAnonymously()`.
2. **Report spam / Not spam** buttons write one document to `reports`:
   `{type, channel, scam_type, language, region?, timestamp: FieldValue.serverTimestamp(), number_hash?, prefix?}`.
   `number_hash` = first 32 hex characters of SHA-256(shared app salt + E.164 number). Never the number.
3. **Background sync** (WorkManager, every 6 h and on Wi-Fi): read `shared_scores` where
   `updated_at > lastSync`, and upsert each into the local SQLite community table (kind COMMUNITY).
   Because the local list is keyed by number and the cloud only has hashes, keep a small local map
   hash → number for numbers this phone has seen (calls/SMS), and match on that.
4. **Consent screen** before any region is sent: off by default, "Share my city/district with reports
   (helps the scam map)". Round to district; never GPS coordinates.
5. Offline: every write is queued by Firestore and sent later; calls never wait for the network.

Done when: a report from phone A shows up on phone B's community list after a sync, and the app
works fully offline.
