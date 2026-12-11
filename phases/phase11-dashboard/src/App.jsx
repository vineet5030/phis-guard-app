import React, { useEffect, useState } from "react";
import { CircleMarker, MapContainer, TileLayer, Tooltip } from "react-leaflet";
import { CITIES, live, subscribe, writeDemoReports } from "./data.js";

const LABELS = { fake_kyc: "Fake KYC", upi_fraud: "UPI fraud", digital_arrest: "Digital arrest", fake_courier: "Fake courier",
  prize_scam: "Prize / lottery", job_scam: "Job scam", loan_scam: "Loan scam", electricity: "Electricity bill", unknown: "Other",
  en: "English", hi: "Hindi", hinglish: "Hinglish", other: "Other" };
const label = (k) => LABELS[k] || k;
const fmt = (n) => Number(n || 0).toLocaleString("en-IN");

function Counter({ title, value, color }) {
  return <div className="card counter" style={{ borderColor: color }}><div className="value" style={{ color }}>{value}</div><div className="title">{title}</div></div>;
}

function Bars({ title, data, color }) {
  const rows = Object.entries(data || {}).sort((a, b) => b[1] - a[1]).slice(0, 8);
  const max = Math.max(1, ...rows.map((r) => r[1]));
  return (
    <div className="card"><h2>{title}</h2>
      {rows.length === 0 && <p className="muted">No reports yet</p>}
      {rows.map(([k, v]) => (
        <div className="bar-row" key={k}><span className="bar-label">{label(k)}</span>
          <span className="bar-track"><span className="bar" style={{ width: `${(v / max) * 100}%`, background: color }} /></span>
          <span className="bar-value">{fmt(v)}</span></div>))}
    </div>
  );
}

function Trend({ byDay }) {
  const days = Object.keys(byDay || {}).sort().slice(-14);
  const vals = days.map((d) => byDay[d]);
  const max = Math.max(1, ...vals);
  const W = 520, H = 160, step = days.length > 1 ? W / (days.length - 1) : W;
  const pts = vals.map((v, i) => `${i * step},${H - (v / max) * (H - 10)}`).join(" ");
  return (
    <div className="card"><h2>Reports per day</h2>
      <svg viewBox={`-30 -10 ${W + 60} ${H + 40}`} className="trend" role="img" aria-label="Reports per day">
        <polyline points={pts} fill="none" stroke="#22D3EE" strokeWidth="3" />
        {vals.map((v, i) => <g key={i}><circle cx={i * step} cy={H - (v / max) * (H - 10)} r="4" fill="#22D3EE" />
          <text x={i * step} y={H + 22} textAnchor="middle" className="axis">{days[i].slice(5)}</text></g>)}
      </svg>
    </div>
  );
}

function ScamMap({ byRegion }) {
  const max = Math.max(1, ...Object.values(byRegion || {}));
  return (
    <div className="card map-card"><h2>Where scams are reported (city level only)</h2>
      <MapContainer center={[22.5, 79]} zoom={5} className="map" scrollWheelZoom={false}>
        <TileLayer attribution='&copy; OpenStreetMap contributors' url="https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png" />
        {Object.entries(byRegion || {}).filter(([c]) => CITIES[c]).map(([c, n]) => (
          <CircleMarker key={c} center={CITIES[c]} radius={8 + 22 * (n / max)} pathOptions={{ color: "#F87171", fillOpacity: 0.45 }}>
            <Tooltip>{c}: {fmt(n)} reports</Tooltip>
          </CircleMarker>))}
      </MapContainer>
    </div>
  );
}

export default function App() {
  const [s, setS] = useState(null);
  const [busy, setBusy] = useState(false);
  useEffect(() => subscribe(setS), []);
  if (!s) return <div className="page"><p>Loading…</p></div>;
  const t = s.totals;
  return (
    <div className="page">
      <header>
        <h1>PhishGuard AI <span className="muted">· live scam dashboard</span></h1>
        <div className="mode">{live ? <span className="live">● Live (Firestore)</span> : <span className="demo">DEMO DATA: not connected to Firebase</span>}</div>
        <button disabled={busy} onClick={async () => { setBusy(true); await writeDemoReports(); setBusy(false); }}>
          {busy ? "Adding…" : "Add 5 demo reports"}</button>
      </header>
      <section className="counters">
        <Counter title="Calls checked" value={fmt(s.devices.calls_checked)} color="#22D3EE" />
        <Counter title="Spam calls blocked" value={fmt(s.devices.spam_blocked)} color="#F87171" />
        <Counter title="Phishing messages caught" value={fmt(s.devices.phishing_caught)} color="#FBBF24" />
        <Counter title="Average decision time" value={`${Number(s.devices.avg_ms || 0).toFixed(2)} ms`} color="#34D399" />
      </section>
      <section className="grid">
        <Trend byDay={t.by_day} />
        <ScamMap byRegion={t.by_region} />
        <Bars title="Scam types" data={t.by_type} color="#FB923C" />
        <Bars title="Languages" data={t.by_language} color="#A78BFA" />
        <Bars title="Channels" data={t.by_channel} color="#60A5FA" />
        <div className="card"><h2>Recent reports</h2>
          <ul className="feed">{s.recent.slice(0, 10).map((r, i) => (
            <li key={i}><b>{label(r.scam_type)}</b> · {r.channel} · {label(r.language)} · {r.region || "region not shared"}
              <span className="muted"> · {r.prefix}</span></li>))}</ul>
        </div>
      </section>
      <footer className="muted">Numbers are shown only as masked prefixes (e.g. 140XXXX). Locations are city or district, shared with consent.
        Total reports: {fmt(t.total)}</footer>
    </div>
  );
}
