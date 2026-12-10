package com.phishguard.features.scoring

/**
 * Undoes common tricks scammers use to slip past keyword checks:
 * - invisible zero-width characters inside words ("K​YC")
 * - look-alike Cyrillic or Greek letters ("PаyPal" with a Cyrillic "а")
 * - full-width letters ("ＫＹＣ")
 *
 * Returns lower-case text with those removed or mapped back to plain letters.
 */
object TextNormalizer {

    data class Result(
        val text: String,
        /** Look-alike letters mixed into Latin text. Plain Russian or Greek text is not counted. */
        val mixedScriptCount: Int,
        val zeroWidthCount: Int,
    )

    private val zeroWidth = setOf('​', '‌', '‍', '⁠', '﻿', '­')

    private val lookAlikes: Map<Char, Char> = mapOf(
        // Cyrillic lower case
        'а' to 'a', 'е' to 'e', 'о' to 'o', 'р' to 'p', 'с' to 'c', 'у' to 'y',
        'х' to 'x', 'і' to 'i', 'ј' to 'j', 'ѕ' to 's', 'ԁ' to 'd', 'һ' to 'h',
        // Cyrillic upper case
        'А' to 'a', 'В' to 'b', 'Е' to 'e', 'К' to 'k', 'М' to 'm', 'Н' to 'h',
        'О' to 'o', 'Р' to 'p', 'С' to 'c', 'Т' to 't', 'Х' to 'x', 'І' to 'i',
        // Greek
        'Α' to 'a', 'Β' to 'b', 'Ε' to 'e', 'Ι' to 'i', 'Κ' to 'k', 'Μ' to 'm',
        'Ν' to 'n', 'Ο' to 'o', 'Ρ' to 'p', 'Τ' to 't', 'Χ' to 'x', 'ο' to 'o',
        'ν' to 'v', 'ρ' to 'p',
        // Other
        'ɡ' to 'g', 'ӏ' to 'l',
    )

    fun normalize(input: String): Result {
        val out = StringBuilder(input.length)
        var lookAlikeCount = 0
        var zeroWidthCount = 0
        var latinCount = 0
        for (ch in input) {
            when {
                ch in zeroWidth -> zeroWidthCount++
                ch in '！'..'～' -> {          // full-width ASCII
                    out.append((ch.code - 0xFEE0).toChar().lowercaseChar())
                    lookAlikeCount++
                }
                else -> {
                    val mapped = lookAlikes[ch]
                    if (mapped != null) {
                        out.append(mapped)
                        lookAlikeCount++
                    } else {
                        if (ch in 'a'..'z' || ch in 'A'..'Z') latinCount++
                        out.append(ch.lowercaseChar())
                    }
                }
            }
        }
        val mixed = if (latinCount > 0) lookAlikeCount else 0
        return Result(out.toString(), mixed, zeroWidthCount)
    }
}
