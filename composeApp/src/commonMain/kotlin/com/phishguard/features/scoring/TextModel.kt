package com.phishguard.features.scoring

import com.phishguard.core.Signal

import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.sqrt

/**
 * PhishGuard's AI text model: a logistic-regression classifier trained in Python
 * (ml/train_text_model.py) on 5,710 labelled messages, run here on the phone with no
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

    /** Probability (0..1) that [text] is spam or phishing. */
    fun probability(text: String): Double {
        val m = weights
        var z = m.bias
        for ((i, v) in features(text)) z += m.w[i] * v
        return 1.0 / (1.0 + exp(-z))
    }

    internal fun clean(text: String): String {
        val sb = StringBuilder(text.length)
        for (c in text) {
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
        var h = 0x811C9DC5.toInt()
        for (ch in s) {
            h = h xor ch.code
            h *= 16777619
        }
        return h
    }

    /** Bucket → feature value, exactly as in training. */
    internal fun features(text: String): Map<Int, Double> {
        val t = clean(text)
        val counts = HashMap<Int, Int>()
        fun add(f: String) {
            val i = (fnv(f).toLong() and 0xFFFFFFFFL).rem(BUCKETS).toInt()
            counts[i] = (counts[i] ?: 0) + 1
        }
        val words = if (t.isEmpty()) emptyList() else t.split(' ')
        for (w in words) add("w:$w")
        for (k in 0 until words.size - 1) add("b:${words[k]} ${words[k + 1]}")
        val p = " $t "
        for (n in 3..5) {
            for (k in 0..p.length - n) add("c:" + p.substring(k, k + n))
        }
        val vals = counts.mapValues { 1.0 + ln(it.value.toDouble()) }
        val norm = sqrt(vals.values.sumOf { it * it }).takeIf { it > 0 } ?: 1.0
        return vals.mapValues { it.value / norm }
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
