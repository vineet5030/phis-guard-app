// Live data from Firestore when a Firebase config is present; otherwise a clearly labelled demo mode.
import { initializeApp } from "firebase/app";
import { getAuth, signInAnonymously } from "firebase/auth";
import { addDoc, collection, doc, getFirestore, onSnapshot, serverTimestamp } from "firebase/firestore";

const cfg = {
  apiKey: import.meta.env.VITE_FB_API_KEY,
  authDomain: import.meta.env.VITE_FB_AUTH_DOMAIN,
  projectId: import.meta.env.VITE_FB_PROJECT_ID,
  appId: import.meta.env.VITE_FB_APP_ID,
};
export const live = Boolean(cfg.apiKey && cfg.projectId);

let db = null;
if (live) {
  const app = initializeApp(cfg);
  db = getFirestore(app);
  signInAnonymously(getAuth(app)).catch(() => {});
}

export const CITIES = {
  Delhi: [28.61, 77.21], Mumbai: [19.08, 72.88], Bengaluru: [12.97, 77.59], Kolkata: [22.57, 88.36],
  Chennai: [13.08, 80.27], Hyderabad: [17.39, 78.49], Pune: [18.52, 73.86], Ahmedabad: [23.02, 72.57],
  Jaipur: [26.91, 75.79], Lucknow: [26.85, 80.95], Indore: [22.72, 75.86], Bhopal: [23.26, 77.41],
  Patna: [25.59, 85.14], Jamtara: [23.96, 86.8], Nagpur: [21.15, 79.09], Surat: [21.17, 72.83],
};
const TYPES = ["fake_kyc", "upi_fraud", "digital_arrest", "fake_courier", "prize_scam", "job_scam", "loan_scam", "electricity"];
const LANGS = ["en", "hi", "hinglish"];
const CHANNELS = ["call", "sms", "whatsapp", "email", "link"];
const pick = (a) => a[Math.floor(Math.random() * a.length)];

export function sampleReport() {
  return {
    type: Math.random() < 0.9 ? "spam" : "not_spam", channel: pick(CHANNELS), scam_type: pick(TYPES),
    language: pick(LANGS), region: pick(Object.keys(CITIES)), prefix: pick(["140", "70", "88", "+92", "62"]),
  };
}

// ---------- demo mode (no Firebase): an in-memory store that behaves like the live one
const demo = { totals: { total: 0, by_type: {}, by_language: {}, by_channel: {}, by_day: {}, by_region: {} }, recent: [],
  devices: { calls_checked: 1240, spam_blocked: 87, phishing_caught: 142, avg_ms: 0.56 }, listeners: new Set() };

function addDemo(r) {
  const t = demo.totals;
  const day = new Date().toISOString().slice(0, 10);
  const inc = (m, k) => { m[k] = (m[k] || 0) + 1; };
  t.total++; inc(t.by_type, r.scam_type); inc(t.by_language, r.language); inc(t.by_channel, r.channel); inc(t.by_day, day); inc(t.by_region, r.region);
  demo.recent = [{ ...r, at: Date.now(), prefix: r.prefix + "XXXX" }, ...demo.recent].slice(0, 30);
  if (r.channel === "call") demo.devices.spam_blocked++; else demo.devices.phishing_caught++;
  demo.devices.calls_checked += 3;
  demo.listeners.forEach((f) => f(snapshot()));
}
const snapshot = () => ({ totals: structuredClone(demo.totals), recent: demo.recent, devices: { ...demo.devices, installs: 4 } });

// seven days of history so the trend chart has a shape
(function seed() {
  for (let d = 6; d >= 0; d--) {
    const day = new Date(Date.now() - d * 864e5).toISOString().slice(0, 10);
    demo.totals.by_day[day] = 20 + Math.floor(Math.random() * 25) + (6 - d) * 3;
  }
  for (let i = 0; i < 60; i++) addDemo(sampleReport());
})();

/** Calls back with {totals, recent, devices} now and on every change. Returns an unsubscribe function. */
export function subscribe(cb) {
  if (!live) {
    demo.listeners.add(cb); cb(snapshot());
    return () => demo.listeners.delete(cb);
  }
  const state = { totals: { total: 0 }, recent: [], devices: { calls_checked: 0, spam_blocked: 0, phishing_caught: 0, avg_ms: 0, installs: 0 } };
  const offs = [
    onSnapshot(doc(db, "public_stats", "totals"), (s) => { state.totals = s.data() || { total: 0 }; cb({ ...state }); }),
    onSnapshot(doc(db, "public_stats", "recent"), (s) => {
      state.recent = ((s.data() || {}).items || []).sort((a, b) => b.at - a.at).slice(0, 30); cb({ ...state });
    }),
    onSnapshot(collection(db, "device_stats"), (s) => {
      const d = { calls_checked: 0, spam_blocked: 0, phishing_caught: 0, avg_ms: 0, installs: s.size };
      let weighted = 0;
      s.forEach((x) => { const v = x.data(); d.calls_checked += v.calls_checked; d.spam_blocked += v.spam_blocked;
        d.phishing_caught += v.phishing_caught; weighted += v.avg_ms * v.calls_checked; });
      d.avg_ms = d.calls_checked ? weighted / d.calls_checked : 0;
      state.devices = d; cb({ ...state });
    }),
  ];
  return () => offs.forEach((f) => f());
}

/** The clearly labelled demo button: writes 5 sample reports (to Firestore when live). */
export async function writeDemoReports() {
  for (let i = 0; i < 5; i++) {
    const r = sampleReport();
    if (live) await addDoc(collection(db, "reports"), { ...r, timestamp: serverTimestamp() });
    else addDemo(r);
  }
}
