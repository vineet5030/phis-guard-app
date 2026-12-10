package com.phishguard.data.storage

import com.phishguard.core.Channel
import com.phishguard.core.RiskTier
import com.phishguard.core.Verdict
import com.phishguard.features.feedback.UserVerdict
import com.phishguard.features.settings.LogRetention
import com.phishguard.features.settings.Settings
import com.phishguard.features.threatlog.ThreatEvent

/**
 * Plain-text format for saved data: one record per line, fields split by '|',
 * list items split by '~'. Those characters (and '%', new lines) are escaped,
 * so any SMS text round-trips exactly. Unknown or broken lines are skipped
 * instead of crashing the app.
 */
internal object Codec {

    fun esc(s: String): String = buildString(s.length) {
        for (c in s) when (c) {
            '%' -> append("%25")
            '|' -> append("%7C")
            '~' -> append("%7E")
            '\n' -> append("%0A")
            '\r' -> append("%0D")
            '=' -> append("%3D")
            else -> append(c)
        }
    }

    fun unesc(s: String): String {
        if ('%' !in s) return s
        val out = StringBuilder(s.length)
        var i = 0
        while (i < s.length) {
            val c = s[i]
            if (c == '%' && i + 2 < s.length) {
                val code = s.substring(i + 1, i + 3).toIntOrNull(16)
                if (code != null) { out.append(code.toChar()); i += 3; continue }
            }
            out.append(c); i++
        }
        return out.toString()
    }

    // ---- sets / maps ----
    fun encodeSet(set: Set<String>): String = set.joinToString("\n") { esc(it) }
    fun decodeSet(text: String?): Set<String> =
        text?.split('\n')?.filter { it.isNotEmpty() }?.map { unesc(it) }?.toSet() ?: emptySet()

    fun encodeCounts(map: Map<String, Int>): String = map.entries.joinToString("\n") { "${esc(it.key)}=${it.value}" }
    fun decodeCounts(text: String?): Map<String, Int> =
        text?.split('\n')?.mapNotNull { line ->
            val k = line.substringBefore('=', "")
            val v = line.substringAfter('=', "").toIntOrNull()
            if (k.isEmpty() || v == null) null else unesc(k) to v
        }?.toMap() ?: emptyMap()

    fun encodeFeedback(map: Map<Long, UserVerdict>): String = map.entries.joinToString("\n") { "${it.key}=${it.value.name}" }
    fun decodeFeedback(text: String?): Map<Long, UserVerdict> =
        text?.split('\n')?.mapNotNull { line ->
            val id = line.substringBefore('=', "").toLongOrNull()
            val v = UserVerdict.entries.firstOrNull { it.name == line.substringAfter('=', "") }
            if (id == null || v == null) null else id to v
        }?.toMap() ?: emptyMap()

    // ---- settings ----
    fun encodeSettings(s: Settings): String = listOf(
        "callProtection=${s.callProtection}",
        "smsProtection=${s.smsProtection}",
        "emailProtection=${s.emailProtection}",
        "linkProtection=${s.linkProtection}",
        "otpGuard=${s.otpGuard}",
        "autoRejectCalls=${s.autoRejectCalls}",
        "logRetention=${s.logRetention.name}",
        "largeText=${s.largeText}",
    ).joinToString("\n")

    fun decodeSettings(text: String?): Settings? {
        if (text.isNullOrBlank()) return null
        val m = text.split('\n').associate { it.substringBefore('=') to it.substringAfter('=', "") }
        val d = Settings()
        fun b(k: String, def: Boolean) = m[k]?.toBooleanStrictOrNull() ?: def
        return Settings(
            callProtection = b("callProtection", d.callProtection),
            smsProtection = b("smsProtection", d.smsProtection),
            emailProtection = b("emailProtection", d.emailProtection),
            linkProtection = b("linkProtection", d.linkProtection),
            otpGuard = b("otpGuard", d.otpGuard),
            autoRejectCalls = b("autoRejectCalls", d.autoRejectCalls),
            logRetention = LogRetention.entries.firstOrNull { it.name == m["logRetention"] } ?: d.logRetention,
            largeText = b("largeText", d.largeText),
        )
    }

    // ---- activity log ----
    private const val EVENT_VERSION = "e1"

    fun encodeEvent(e: ThreatEvent): String = listOf(
        EVENT_VERSION,
        e.id.toString(),
        e.channel.name,
        esc(e.source),
        esc(e.preview),
        e.verdict.score.toString(),
        e.verdict.tier.name,
        e.verdict.reasons.joinToString("~") { esc(it) },
        e.verdict.elapsedMicros.toString(),
        esc(e.timeLabel),
        e.atMillis.toString(),
        e.isDemo.toString(),
        e.verdict.channel.name,
    ).joinToString("|")

    fun decodeEvent(line: String): ThreatEvent? {
        val f = line.split('|')
        if (f.size != 13 || f[0] != EVENT_VERSION) return null
        val channel = Channel.entries.firstOrNull { it.name == f[2] } ?: return null
        val tier = RiskTier.entries.firstOrNull { it.name == f[6] } ?: return null
        val verdictChannel = Channel.entries.firstOrNull { it.name == f[12] } ?: channel
        val reasons = if (f[7].isEmpty()) emptyList() else f[7].split('~').map { unesc(it) }
        return ThreatEvent(
            id = f[1].toLongOrNull() ?: return null,
            channel = channel,
            source = unesc(f[3]),
            preview = unesc(f[4]),
            verdict = Verdict(verdictChannel, f[5].toDoubleOrNull() ?: return null, tier, reasons, f[8].toLongOrNull() ?: 0L),
            timeLabel = unesc(f[9]),
            atMillis = f[10].toLongOrNull() ?: 0L,
            isDemo = f[11].toBooleanStrictOrNull() ?: false,
        )
    }

    fun encodeLog(events: List<ThreatEvent>): String = events.joinToString("\n") { encodeEvent(it) }
    fun decodeLog(text: String?): List<ThreatEvent> =
        text?.split('\n')?.mapNotNull { if (it.isBlank()) null else decodeEvent(it) } ?: emptyList()
}
