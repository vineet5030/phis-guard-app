// PhishGuard AI: Cloud Functions (phase 7). Deploy: firebase deploy --only functions,firestore
const { onDocumentCreated } = require("firebase-functions/v2/firestore");
const admin = require("firebase-admin");
const { scoreFor } = require("./score");

admin.initializeApp();
const db = admin.firestore();

// Every new report updates the per-number score and the public counters, in one transaction.
exports.aggregateReport = onDocumentCreated("reports/{id}", async (event) => {
  const r = event.data && event.data.data();
  if (!r) return;
  const day = new Date().toISOString().slice(0, 10);
  await db.runTransaction(async (tx) => {
    if (r.number_hash) {
      const ref = db.collection("shared_scores").doc(r.number_hash);
      const snap = await tx.get(ref);
      const cur = snap.exists ? snap.data() : { spam: 0, not_spam: 0 };
      const spam = cur.spam + (r.type === "spam" ? 1 : 0);
      const notSpam = cur.not_spam + (r.type === "not_spam" ? 1 : 0);
      tx.set(ref, { spam, not_spam: notSpam, score: scoreFor(spam, notSpam), prefix: r.prefix || "",
                    updated_at: admin.firestore.FieldValue.serverTimestamp() });
    }
    const inc = admin.firestore.FieldValue.increment(1);
    const stats = { total: inc, [`by_type.${r.scam_type || "unknown"}`]: inc, [`by_language.${r.language || "other"}`]: inc,
                    [`by_channel.${r.channel}`]: inc, [`by_day.${day}`]: inc };
    if (r.region) stats[`by_region.${r.region.replace(/[.\/]/g, " ")}`] = inc;
    tx.set(db.collection("public_stats").doc("totals"), stats, { merge: true });
    // recent feed for the dashboard: no number, only the masked prefix
    tx.set(db.collection("public_stats").doc("recent"), {
      items: admin.firestore.FieldValue.arrayUnion({ at: Date.now(), type: r.type, channel: r.channel,
        scam_type: r.scam_type || "unknown", language: r.language || "other", region: r.region || "", prefix: (r.prefix || "") + "XXXX" }),
    }, { merge: true });
  });
});
