package com.phishguard

import com.phishguard.core.RiskTier
import com.phishguard.features.scoring.PhishGuardEngine
import com.phishguard.features.sms.SmsInfo
import java.io.File
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * Phase 8: the whole SMS check (rules + AI text model) on the phase 4 held-out test set
 * (ml/out/messages_test.csv, never used for training). Prints accuracy, precision, recall and
 * false-positive rate, and fails if false alarms go above 2% or recall drops below 70%.
 */
class MessageEvalTest {

    private fun parseCsv(text: String): List<List<String>> {
        val rows = ArrayList<List<String>>(); var row = ArrayList<String>(); val sb = StringBuilder(); var q = false; var i = 0
        while (i < text.length) {
            val c = text[i]
            if (q) {
                if (c == '"') { if (i + 1 < text.length && text[i + 1] == '"') { sb.append('"'); i++ } else q = false } else sb.append(c)
            } else when (c) {
                '"' -> q = true
                ',' -> { row.add(sb.toString()); sb.clear() }
                '\n' -> { row.add(sb.toString()); sb.clear(); rows.add(row); row = ArrayList() }
                '\r' -> {}
                else -> sb.append(c)
            }
            i++
        }
        if (sb.isNotEmpty() || row.isNotEmpty()) { row.add(sb.toString()); rows.add(row) }
        return rows
    }

    @Test fun heldOutTestSet() {
        val file = listOf(File("../ml/out/messages_test.csv"), File("ml/out/messages_test.csv")).firstOrNull { it.exists() }
        if (file == null) { println("messages_test.csv not found: run python ml/build_dataset.py"); return }
        val rows = parseCsv(file.readText())
        val h = rows[0]; val ti = h.indexOf("text"); val li = h.indexOf("label")
        var tp = 0; var fp = 0; var tn = 0; var fn = 0; var blockedNormal = 0
        for (r in rows.drop(1)) {
            if (r.size < h.size) continue
            val v = PhishGuardEngine.checkSms(SmsInfo("+919800000000", r[ti]))
            val flagged = v.tier != RiskTier.ALLOW
            val spam = r[li] == "phishing"
            when {
                spam && flagged -> tp++
                spam -> fn++
                flagged -> { fp++; if (v.tier == RiskTier.BLOCK) blockedNormal++ }
                else -> tn++
            }
        }
        val n = tp + fp + tn + fn
        val precision = tp.toDouble() / (tp + fp); val recall = tp.toDouble() / (tp + fn); val fpr = fp.toDouble() / (fp + tn)
        println("Message check on $n held-out messages: accuracy ${pct((tp + tn).toDouble() / n)}, precision ${pct(precision)}, " +
            "recall ${pct(recall)}, false alarms ${pct(fpr)} ($fp of ${fp + tn}, $blockedNormal blocked)")
        assertTrue(fpr < 0.02, "false-positive rate $fpr")
        assertTrue(recall > 0.70, "recall $recall")
    }

    private fun pct(x: Double) = "${(x * 1000).toInt() / 10.0}%"
}
