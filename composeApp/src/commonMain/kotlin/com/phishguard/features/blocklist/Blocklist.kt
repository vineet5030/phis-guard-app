package com.phishguard.features.blocklist

import com.phishguard.features.links.BrandRegistry
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update

/**
 * Numbers and domains the user blocked or trusted, plus how often each number was reported.
 * Lookups are hash-set reads (well under a microsecond).
 * StateFlow keeps it safe when the call service and the UI touch it at the same time.
 *
 * Saved on the device by [com.phishguard.data.storage.LocalData]; kept until the user removes them.
 */
object Blocklist {

    private val _blockedNumbers = MutableStateFlow<Set<String>>(emptySet())
    private val _trustedNumbers = MutableStateFlow<Set<String>>(emptySet())
    private val _blockedDomains = MutableStateFlow<Set<String>>(emptySet())
    private val _reports = MutableStateFlow<Map<String, Int>>(emptyMap())

    val blockedNumbers: StateFlow<Set<String>> = _blockedNumbers
    val trustedNumbers: StateFlow<Set<String>> = _trustedNumbers
    val blockedDomains: StateFlow<Set<String>> = _blockedDomains
    val reports: StateFlow<Map<String, Int>> = _reports

    /** Puts back lists saved by an earlier run (called once at start-up). */
    fun restore(blocked: Set<String>, trusted: Set<String>, domains: Set<String>, reports: Map<String, Int>) {
        _blockedNumbers.update { it + blocked }
        _trustedNumbers.update { (it + trusted) - _blockedNumbers.value }
        _blockedDomains.update { it + domains }
        _reports.update { reports + it }
    }

    /** "+91 98765-43210" and "098765 43210" both become "9876543210". */
    fun normalizeNumber(raw: String): String {
        val digits = raw.filter { it.isDigit() }
        return when {
            digits.length == 12 && digits.startsWith("91") -> digits.substring(2)
            digits.length == 11 && digits.startsWith("0") -> digits.substring(1)
            else -> digits
        }
    }

    fun isBlockedNumber(raw: String) = normalizeNumber(raw) in _blockedNumbers.value
    fun isTrustedNumber(raw: String) = normalizeNumber(raw) in _trustedNumbers.value
    fun reportCount(raw: String) = _reports.value[normalizeNumber(raw)] ?: 0

    fun isBlockedDomain(host: String): Boolean {
        val set = _blockedDomains.value
        if (set.isEmpty()) return false
        return host in set || BrandRegistry.registrableDomain(host) in set
    }

    fun blockNumber(raw: String) {
        val n = normalizeNumber(raw)
        if (n.isEmpty()) return
        _trustedNumbers.update { it - n }
        _blockedNumbers.update { it + n }
    }

    /** "Not spam": the user vouches for this number. */
    fun trustNumber(raw: String) {
        val n = normalizeNumber(raw)
        if (n.isEmpty()) return
        _blockedNumbers.update { it - n }
        _trustedNumbers.update { it + n }
    }

    fun unblockNumber(raw: String) {
        val n = normalizeNumber(raw)
        _blockedNumbers.update { it - n }
    }

    /** Remove a number from the trusted list. */
    fun untrustNumber(raw: String) {
        val n = normalizeNumber(raw)
        _trustedNumbers.update { it - n }
    }

    fun blockDomain(host: String) {
        _blockedDomains.update { it + BrandRegistry.registrableDomain(host.lowercase()) }
    }

    fun report(raw: String) {
        val n = normalizeNumber(raw)
        _reports.update { it + (n to ((it[n] ?: 0) + 1)) }
    }

    /** Used by tests and the "Reset" button. */
    fun clearAll() {
        _blockedNumbers.value = emptySet()
        _trustedNumbers.value = emptySet()
        _blockedDomains.value = emptySet()
        _reports.value = emptyMap()
    }
}
