# Phase 7: Firebase (Firestore + anonymous auth + aggregation)

What you must create in the Firebase console (free Spark plan is enough except Functions, which need
the Blaze pay-as-you-go plan; the emulator works without it):
1. A project, e.g. `phishguard-ai`. 2. Authentication → Sign-in method → **Anonymous** on.
3. Firestore database (production mode, region asia-south1). 4. An Android app `com.phishguard`
   → download `google-services.json` (keep it out of git). 5. A Web app for the dashboard → copy its config.

```
npm install -g firebase-tools
firebase login
cd phase07-firebase
firebase use --add                 (pick your project)
cd functions && npm install && cd ..
firebase emulators:start           (local test: Auth, Firestore, Functions)
firebase deploy --only firestore,functions
```

Files: `firestore.rules` (anonymous users can only create schema-checked reports and read the
aggregated list), `functions/index.js` (turns each report into a per-number score and public counters),
`functions/score.js` (same score curve as the app), `ANDROID_SYNC.md` (what the app does).
