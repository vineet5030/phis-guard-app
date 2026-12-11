package com.phishguard.features.calls

import com.phishguard.core.Channel
import com.phishguard.core.RiskTier
import com.phishguard.core.Verdict
import com.phishguard.features.scoring.Thresholds
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import kotlin.math.roundToInt

/**
 * Call pipeline stage 4: the AI number model (phase 5).
 *
 * A Random Forest trained in Python (ml/train_number_model.py) and exported as plain decision trees
 * in NumberModelWeights.kt. Scoring walks each tree from its root to a leaf and averages the leaves'
 * spam share: no ML library, no network, a few microseconds.
 *
 * It uses only what the phone can know when a call rings (never the block list):
 * line type, and, when known, call rate, people called, call length, night calls, call-backs and reports.
 * Unknown values are -1, which the model was trained to handle.
 */
object NumberModel {

    const val MOBILE = 0; const val LANDLINE = 1; const val TOLL_FREE = 2; const val TELEMARKETING = 3; const val FOREIGN = 4
    const val CALLS_PER_HOUR = 5; const val PEOPLE_CALLED = 6; const val CALL_SECONDS = 7
    const val NIGHT_SHARE = 8; const val CALLED_BACK = 9; const val REPORTS = 10
    const val SIZE = 11
    const val UNKNOWN = -1f

    private class Forest(val feature: IntArray, val threshold: FloatArray, val left: IntArray, val right: IntArray, val value: FloatArray, val roots: IntArray)

    private val forest: Forest by lazy { load() }

    /** Loads the trees early so the first call doesn't pay for it. */
    fun warmUp() { forest }

    /** The feature row for a number. Behaviour values default to unknown. */
    fun features(
        number: String,
        callsPerHour: Float = UNKNOWN,
        peopleCalled: Float = UNKNOWN,
        callSeconds: Float = UNKNOWN,
        nightShare: Float = UNKNOWN,
        calledBack: Float = UNKNOWN,
        reports: Int = 0,
    ): FloatArray {
        val x = FloatArray(SIZE)
        x[lineOf(number)] = 1f
        x[CALLS_PER_HOUR] = callsPerHour; x[PEOPLE_CALLED] = peopleCalled; x[CALL_SECONDS] = callSeconds
        x[NIGHT_SHARE] = nightShare; x[CALLED_BACK] = calledBack; x[REPORTS] = reports.toFloat()
        return x
    }

    /** Features from a ringing call: the line type, plus the call rate when it rang again within 10 minutes. */
    fun features(info: CallInfo): FloatArray =
        features(info.number, callsPerHour = if (info.callsFromNumberLast10Min > 0) (info.callsFromNumberLast10Min + 1) * 6f else UNKNOWN)

    /** Which line one-hot a number falls in. */
    fun lineOf(number: String): Int {
        val t = number.trim()
        val digits = t.filter { it.isDigit() }
        if (t.startsWith("+") && !digits.startsWith("91")) return FOREIGN
        if (t.startsWith("00") && !digits.startsWith("0091")) return FOREIGN
        val local = when {
            t.startsWith("+91") -> digits.drop(2)
            digits.length == 12 && digits.startsWith("91") -> digits.drop(2)
            digits.startsWith("0") -> digits.trimStart('0')
            else -> digits
        }
        return when {
            local.startsWith("140") -> TELEMARKETING
            local.startsWith("1800") || local.startsWith("1860") -> TOLL_FREE
            local.length == 10 && local[0] in "6789" -> MOBILE
            else -> LANDLINE
        }
    }

    /** Spam probability, 0..1. */
    fun probability(x: FloatArray): Double {
        val f = forest
        var sum = 0.0
        for (root in f.roots) {
            var i = root
            while (f.feature[i] >= 0) i = if (x[f.feature[i]] <= f.threshold[i]) f.left[i] else f.right[i]
            sum += f.value[i]
        }
        return sum / f.roots.size
    }

    /** The model's verdict with up to 2 plain-language reasons (the features that pushed the score up most). */
    fun verdict(x: FloatArray): Verdict {
        val p = probability(x)
        val tier = when { p >= Thresholds.BLOCK -> RiskTier.BLOCK; p >= Thresholds.WARN -> RiskTier.WARN; else -> RiskTier.ALLOW }
        val pct = (p * 100).roundToInt()
        val reasons = if (p < Thresholds.WARN) listOf("AI number model: $pct% likely spam, looks like a normal caller")
        else listOf("AI number model: $pct% likely spam") + explain(x, p)
        return Verdict(Channel.CALL, p, tier, reasons, 0)
    }

    /** Which features raised the score: replace each with a normal caller's value and see how far the score drops. */
    fun explain(x: FloatArray, p: Double = probability(x)): List<String> {
        val base = NumberModelWeights.baseline
        val drops = ArrayList<Pair<Int, Double>>()
        val line = (MOBILE..FOREIGN).firstOrNull { x[it] == 1f }
        if (line != null && line != MOBILE) {
            val y = x.copyOf(); for (j in MOBILE..FOREIGN) y[j] = 0f; y[MOBILE] = 1f
            drops += line to p - probability(y)
        }
        for (j in CALLS_PER_HOUR..REPORTS) {
            if (x[j] < 0f || x[j] == base[j]) continue
            val y = x.copyOf(); y[j] = base[j]
            drops += j to p - probability(y)
        }
        return drops.filter { it.second >= 0.05 }.sortedByDescending { it.second }.take(2).map { reason(it.first, x) }
    }

    private fun reason(j: Int, x: FloatArray): String = when (j) {
        TELEMARKETING -> "140 series: numbers used for telemarketing"
        FOREIGN -> "Foreign number: many scam calls come from abroad"
        TOLL_FREE -> "Toll-free style number"
        LANDLINE -> "Landline or unusual number format"
        CALLS_PER_HOUR -> "Calling very often (${fmt(x[j])} calls an hour)"
        PEOPLE_CALLED -> "Calls many different people (${x[j].roundToInt()})"
        CALL_SECONDS -> "Calls are very short (about ${x[j].roundToInt()} s)"
        NIGHT_SHARE -> "Calls at odd hours (${(x[j] * 100).roundToInt()}% at night)"
        CALLED_BACK -> "People rarely call this number back"
        REPORTS -> "Reported as spam ${x[j].roundToInt()} time" + if (x[j] >= 2f) "s" else ""
        else -> "Unusual calling pattern"
    }

    private fun fmt(v: Float) = if (v >= 10f) v.roundToInt().toString() else ((v * 10).roundToInt() / 10.0).toString()

    @OptIn(ExperimentalEncodingApi::class)
    private fun load(): Forest {
        val b = Base64.decode(NumberModelWeights.chunks.joinToString(""))
        val n = b.size / 14
        val feature = IntArray(n); val thr = FloatArray(n); val left = IntArray(n); val right = IntArray(n); val value = FloatArray(n)
        fun i16(o: Int) = ((b[o].toInt() and 0xff) or (b[o + 1].toInt() shl 8)).toShort().toInt()
        fun f32(o: Int) = Float.fromBits((b[o].toInt() and 0xff) or ((b[o + 1].toInt() and 0xff) shl 8) or
            ((b[o + 2].toInt() and 0xff) shl 16) or ((b[o + 3].toInt() and 0xff) shl 24))
        for (k in 0 until n) {
            val o = k * 14
            feature[k] = i16(o); thr[k] = f32(o + 2); left[k] = i16(o + 6); right[k] = i16(o + 8); value[k] = f32(o + 10)
        }
        return Forest(feature, thr, left, right, value, NumberModelWeights.roots)
    }
}
