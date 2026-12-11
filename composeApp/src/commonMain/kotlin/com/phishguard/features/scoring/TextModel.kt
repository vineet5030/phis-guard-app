package com.phishguard.features.scoring

import com.phishguard.core.Signal

import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.sqrt

/**
 * PhishGuard's AI text model: a logistic-regression classifier trained in Python
 * (ml/train_text_model.py) on 4,239 labelled messages (phase 4 split), run here on the phone with no
 * internet. Given SMS / WhatsApp / email text it returns the probability that it's spam.
 *
 * The features are the same as in training, step for step: ASCII lower-case, digits → 0,
 * everything that isn't a letter, combining mark (Hindi vowel signs) or digit → space; word 1–2 grams and character 3–5 grams
 * hashed (FNV-1a) into 2^18 buckets; 1 + ln(count); L2-normalised. A parity test checks
 * that this code gives the same probabilities as Python.
 *
 * Held-out test (20%, never seen in training): see ml/model_report.json.
 */
object TextModel {
    private const val BUCKETS = 1 shl 18

    private class Weights(val w: FloatArray, val bias: Double)

    private val weights: Weights by lazy { load() }

    /** Loads the weights once (about 2 ms); call at start-up so the first message isn't slowed. */
    fun warmUp() { weights }

    /**
     * The model's vote as one signal for [ScoringEngine], next to the rules:
     * weight = 1.2 × log-odds, kept between −0.5 and +4.5. So the AI alone can raise a
     * message to "Suspicious" but not block it; blocking needs the rules to agree.
     * A "normal" vote lowers the score only a little, and the analyzers drop it entirely
     * when a rule found a real warning sign (weight ≥ 1), so the AI can't hide a scam the
     * rules caught (for example Hindi text, which the model has seen little of).
     */
    fun signal(text: String): Signal? {
        if (text.isBlank()) return null
        val p = probability(text).coerceIn(1e-6, 1 - 1e-6)
        val weight = (1.2 * ln(p / (1 - p))).coerceIn(-0.5, 4.5)
        val pct = (p * 100).toInt()
        val reason = if (p >= 0.5) "AI text model: $pct% likely spam or scam" else "AI text model: reads like a normal message"
        return Signal("ai:text", weight, reason)
    }

    /** Probability (0..1) that [text] is spam or phishing. Uses the first [MAX_CHARS] characters. */
    fun probability(text: String): Double {
        val m = weights
        val b = buckets(text)
        b.sort()
        var dot = 0.0
        var sumSq = 0.0
        var k = 0
        while (k < b.size) {
            var j = k
            while (j < b.size && b[j] == b[k]) j++
            val v = 1.0 + ln((j - k).toDouble())
            dot += m.w[b[k]] * v
            sumSq += v * v
            k = j
        }
        val z = m.bias + if (sumSq > 0) dot / sqrt(sumSq) else 0.0
        return 1.0 / (1.0 + exp(-z))
    }

    /** Longer text adds little evidence; the cap keeps every message under a millisecond or two. */
    const val MAX_CHARS = 1000

    internal fun clean(text: String): String {
        val src = if (text.length > MAX_CHARS) text.substring(0, MAX_CHARS) else text
        val sb = StringBuilder(src.length)
        for (c in src) {
            when {
                c in 'A'..'Z' -> sb.append(c + 32)
                c in '0'..'9' -> sb.append('0')
                c.isLetter() || c.category == CharCategory.NON_SPACING_MARK ||
                    c.category == CharCategory.COMBINING_SPACING_MARK -> sb.append(c)   // Hindi vowel signs are marks
                else -> sb.append(' ')
            }
        }
        return sb.toString().split(' ').filter { it.isNotEmpty() }.joinToString(" ")
    }

    internal fun fnv(s: String): Int {
        var h = FNV_START
        for (ch in s) h = (h xor ch.code) * FNV_PRIME
        return h
    }

    private const val FNV_START = -0x7ee3623b   // 2166136261 as a signed Int
    private const val FNV_PRIME = 16777619

    private fun bucket(h: Int): Int = ((h.toLong() and 0xFFFFFFFFL) % BUCKETS).toInt()

    /**
     * Every feature's bucket (one entry per occurrence), without building strings:
     * "w:" + word, "b:" + word + " " + word, "c:" + 3–5 characters of " text ".
     */
    internal fun buckets(text: String): IntArray {
        val t = clean(text)
        val out = IntArrayList()
        fun pre(a: Char, b: Char) = (((FNV_START xor a.code) * FNV_PRIME) xor b.code) * FNV_PRIME
        // words and bigrams
        var start = 0
        var prevStart = -1
        var prevEnd = -1
        while (start < t.length) {
            var end = t.indexOf(' ', start)
            if (end < 0) end = t.length
            var h = pre('w', ':')
            for (i in start until end) h = (h xor t[i].code) * FNV_PRIME
            out.add(bucket(h))
            if (prevStart >= 0) {
                var g = pre('b', ':')
                for (i in prevStart until prevEnd) g = (g xor t[i].code) * FNV_PRIME
                g = (g xor ' '.code) * FNV_PRIME
                for (i in start until end) g = (g xor t[i].code) * FNV_PRIME
                out.add(bucket(g))
            }
            prevStart = start; prevEnd = end
            start = end + 1
        }
        // character 3-5 grams over " t "
        val len = t.length + 2
        fun at(i: Int): Char = if (i == 0 || i == len - 1) ' ' else t[i - 1]
        for (n in 3..5) {
            for (k in 0..len - n) {
                var h = pre('c', ':')
                for (i in k until k + n) h = (h xor at(i).code) * FNV_PRIME
                out.add(bucket(h))
            }
        }
        return out.toArray()
    }

    /** Bucket → feature value, as in training (used by tests). */
    internal fun features(text: String): Map<Int, Double> {
        val counts = HashMap<Int, Int>()
        for (b in buckets(text)) counts[b] = (counts[b] ?: 0) + 1
        val vals = counts.mapValues { 1.0 + ln(it.value.toDouble()) }
        val norm = sqrt(vals.values.sumOf { it * it }).takeIf { it > 0 } ?: 1.0
        return vals.mapValues { it.value / norm }
    }

    private class IntArrayList {
        private var a = IntArray(256)
        private var n = 0
        fun add(v: Int) { if (n == a.size) a = a.copyOf(n * 2); a[n++] = v }
        fun toArray(): IntArray = a.copyOf(n)
    }

    @OptIn(ExperimentalEncodingApi::class)
    private fun load(): Weights {
        val bytes = Base64.decode(TextModelWeights.chunks.joinToString(""))
        fun int(at: Int) = (bytes[at].toInt() and 0xFF) or ((bytes[at + 1].toInt() and 0xFF) shl 8) or
            ((bytes[at + 2].toInt() and 0xFF) shl 16) or ((bytes[at + 3].toInt() and 0xFF) shl 24)
        fun long(at: Int): Long = (int(at).toLong() and 0xFFFFFFFFL) or (int(at + 4).toLong() shl 32)
        fun short(at: Int): Int = ((bytes[at].toInt() and 0xFF) or ((bytes[at + 1].toInt() and 0xFF) shl 8)).toShort().toInt()
        val count = int(0)
        val bias = Double.fromBits(long(4))
        val scale = Double.fromBits(long(12))
        val w = FloatArray(BUCKETS)
        var at = 20
        repeat(count) {
            w[int(at)] = (short(at + 4) * scale).toFloat()
            at += 6
        }
        return Weights(w, bias)
    }
}
