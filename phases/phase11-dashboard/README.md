# Phase 11: React dashboard (Vite + Firestore + Leaflet/OpenStreetMap)

```
cd phase11-dashboard
npm install
npm run dev            (opens http://localhost:5173)
```
Without a Firebase config it runs in **demo mode** (yellow "DEMO DATA" label) so it always works on a
projector. To go live, copy `.env.example` to `.env.local`, paste the Firebase Web app config, and run again.

Shows: live counters (calls checked, spam blocked, phishing caught, average decision time), reports per
day, scam-type / language / channel breakdowns, recent reports with masked prefixes, and a city-level
map. "Add 5 demo reports" writes sample reports (to Firestore when live), so you can show a report
appearing within seconds.

Deploy: `npm run build`, then from `phase07-firebase`: `firebase deploy --only hosting`.
