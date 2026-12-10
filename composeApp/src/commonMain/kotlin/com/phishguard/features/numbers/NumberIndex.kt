package com.phishguard.features.numbers

/** What the local spam list knows about a caller. */
data class NumberHit(val kind: NumberKind, val score: Double, val reports: Int)

/**
 * The local spam list in memory, built once from [NumberStore] and then only read.
 *
 * Numbers are packed into 64-bit codes and kept in one sorted array, so a lookup is a
 * binary search (about 17 steps for 100,000 numbers) with no database access and no
 * allocation. A Bloom filter in front answers "not on the list" for most callers after
 * 4 bit checks. It can say "maybe" for a number that isn't there (then the binary
 * search says no), but never "no" for a number that is.
 *
 * 100,000 numbers take about 1.5 MB (codes, scores, report counts and the filter).
 */
class NumberIndex private constructor(
    private val codes: LongArray,
    private val scores: ByteArray,
    private val reports: IntArray,
    private val kinds: ByteArray,
    private val bloom: LongArray,
) {
    val size: Int get() = codes.size
    private val bloomMask = bloom.size.toLong() * 64 - 1

    fun find(key: String): NumberHit? = codeOf(key)?.let { find(it) }

    fun find(code: Long): NumberHit? {
        if (codes.isEmpty() || !mightContain(code)) return null
        var lo = 0
        var hi = codes.size - 1
        while (lo <= hi) {
            val mid = (lo + hi) ushr 1
            val c = codes[mid]
            when {
                c < code -> lo = mid + 1
                c > code -> hi = mid - 1
                else -> return NumberHit(NumberKind.of(kinds[mid].toInt()), scores[mid] / 100.0, reports[mid])
            }
        }
        return null
    }

    private fun mightContain(code: Long): Boolean {
        val h1 = mix(code)
        val h2 = mix(code xor SALT) or 1L
        for (i in 0 until HASHES) {
            val bit = (h1 + i * h2) and bloomMask
            if (bloom[(bit ushr 6).toInt()] and (1L shl (bit and 63).toInt()) == 0L) return false
        }
        return true
    }

    companion object {
        private const val HASHES = 4
        private const val SALT = 0x5DEECE66DL

        val EMPTY = NumberIndex(LongArray(0), ByteArray(0), IntArray(0), ByteArray(0), LongArray(1))

        /**
         * Packs a normalised number ("9876543210") into one Long: the digit count in the top bits,
         * the value below, so "0123" and "123" stay different. Null for keys that aren't 1–17 digits
         * (sender names, empty), which are simply never on the list.
         */
        fun codeOf(key: String): Long? {
            val n = key.length
            if (n == 0 || n > 17) return null
            var v = 0L
            for (ch in key) {
                if (ch !in '0'..'9') return null
                v = v * 10 + (ch - '0')
            }
            return (n.toLong() shl 58) or v
        }

        /** Builds the index. If a number appears twice (say community and cached score) the higher score wins. */
        fun build(records: List<NumberRecord>): NumberIndex {
            val coded = ArrayList<Pair<Long, NumberRecord>>(records.size)
            for (r in records) codeOf(r.key)?.let { coded += it to r }
            coded.sortBy { it.first }

            val codes = LongArray(coded.size)
            val scores = ByteArray(coded.size)
            val reports = IntArray(coded.size)
            val kinds = ByteArray(coded.size)
            var n = 0
            for ((code, r) in coded) {
                val pct = (r.score.coerceIn(0.0, 1.0) * 100 + 0.5).toInt().toByte()
                if (n > 0 && codes[n - 1] == code) {
                    if (pct > scores[n - 1]) { scores[n - 1] = pct; kinds[n - 1] = r.kind.code.toByte() }
                    reports[n - 1] = maxOf(reports[n - 1], r.reports)
                    continue
                }
                codes[n] = code; scores[n] = pct; reports[n] = r.reports; kinds[n] = r.kind.code.toByte()
                n++
            }

            // about 10 bits per number → roughly 1% "maybe" answers for numbers that aren't there
            var words = 1
            while (words * 64 < n * 10) words = words shl 1
            val bloom = LongArray(words)
            val mask = words.toLong() * 64 - 1
            for (i in 0 until n) {
                val h1 = mix(codes[i])
                val h2 = mix(codes[i] xor SALT) or 1L
                for (k in 0 until HASHES) {
                    val bit = (h1 + k * h2) and mask
                    bloom[(bit ushr 6).toInt()] = bloom[(bit ushr 6).toInt()] or (1L shl (bit and 63).toInt())
                }
            }
            return NumberIndex(codes.copyOf(n), scores.copyOf(n), reports.copyOf(n), kinds.copyOf(n), bloom)
        }

        /** SplitMix64 finaliser: spreads similar numbers across the filter. */
        private fun mix(x: Long): Long {
            var z = x + -0x61c8864680b583ebL
            z = (z xor (z ushr 30)) * -0x40a7b892e31b1a47L
            z = (z xor (z ushr 27)) * -0x6b2fb644ecceee15L
            return z xor (z ushr 31)
        }
    }
}
