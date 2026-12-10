package com.phishguard.features.links

import com.phishguard.core.Signal
import com.phishguard.features.blocklist.Blocklist
import kotlin.math.ln

/**
 * Checks links without opening them. Everything here is string work on the device,
 * so it takes microseconds. Following redirects or asking an online reputation
 * service is slower and belongs in a later, optional cloud step.
 */
object UrlAnalyzer {

    private val urlRegex = Regex(
        """(?i)(?:https?://|www\.)[^\s<>"']+|\b[a-z0-9-]+(?:\.[a-z0-9-]+)*\.(?:com|in|net|org|xyz|top|info|click|link|live|online|site|shop|ly|co|me|io|app|icu|buzz|ru|cn|cfd|sbs)\b(?:/[^\s<>"']*)?"""
    )

    private val shorteners = setOf(
        "bit.ly", "tinyurl.com", "t.co", "goo.gl", "is.gd", "cutt.ly", "rb.gy",
        "shorturl.at", "ow.ly", "tiny.cc", "s.id", "t.ly", "rebrand.ly",
    )

    private val riskyTlds = setOf(
        "xyz", "top", "click", "link", "live", "online", "site", "shop", "icu",
        "buzz", "rest", "cfd", "sbs", "loan", "win", "zip", "mov",
    )

    private val ipHost = Regex("""^\d{1,3}(\.\d{1,3}){3}$""")

    /** All links found in a message, trailing punctuation removed. */
    fun extractUrls(text: String): List<String> =
        urlRegex.findAll(text)
            .map { it.value.trimEnd('.', ',', ')', '!', '?', ';', ':', '"', '\'') }
            .filter { it.contains('.') }
            .distinct()
            .toList()

    /** True for bit.ly, tinyurl.com and other link shorteners. */
    fun isShortener(host: String): Boolean =
        host in shorteners || BrandRegistry.registrableDomain(host) in shorteners

    /**
     * The scheme exactly as written: "http", "https", or null when the link has none
     * (e.g. "bit.ly/3xYz"). Never upgrades http to https.
     */
    fun schemeOf(url: String): String? {
        val s = url.trim()
        val i = s.indexOf("://")
        if (i <= 0) return null
        return s.substring(0, i).lowercase()
    }

    /** "https://user@evil.xyz:8080/a?b" -> "evil.xyz". */
    fun hostOf(url: String): String {
        var s = url.trim().lowercase()
        s = s.substringAfter("://", s)
        s = s.substringBefore('/').substringBefore('?').substringBefore('#')
        s = s.substringAfterLast('@')
        s = s.substringBefore(':')
        s = s.trimEnd('.')
        if (s.startsWith("www.")) s = s.removePrefix("www.")
        return s
    }

    fun analyzeUrl(url: String): List<Signal> {
        val out = ArrayList<Signal>()
        val lower = url.trim().lowercase()
        val host = hostOf(lower)
        if (host.isEmpty()) return out
        val reg = BrandRegistry.registrableDomain(host)
        val tld = host.substringAfterLast('.')

        if (Blocklist.isBlockedDomain(host)) {
            out += Signal("url:blocklisted", 8.0, "Link is on your block list ($reg)")
        }
        if (reg in shorteners || host in shorteners) {
            out += Signal("url:shortener", 1.5, "Shortened link hides the real site ($host)")
        }
        if (tld in riskyTlds) {
            out += Signal("url:risky_tld", 1.5, "Cheap domain ending often used by scams (.$tld)")
        }
        if (ipHost.matches(host)) {
            out += Signal("url:ip_host", 2.5, "Link uses a raw IP address instead of a name")
        }
        if (host.contains("xn--")) {
            out += Signal("url:punycode", 2.0, "Link uses disguised international letters (punycode)")
        }
        val beforeHost = lower.substringAfter("://", lower).substringBefore('/')
        if (beforeHost.contains('@')) {
            out += Signal("url:userinfo", 2.0, "Link hides its real address after an \"@\"")
        }
        val brand = BrandRegistry.brandIn(host)
        if (brand != null && !BrandRegistry.isOfficial(brand, host)) {
            out += Signal("url:brand_lookalike", 3.0, "Link pretends to be ${brand.uppercase()} but isn't their site ($reg)")
        }
        val firstLabel = host.substringBefore('.')
        // Readable names like "my-bank-login" are not random; only judge unbroken strings.
        if (firstLabel.length >= 12 && '-' !in firstLabel && entropy(firstLabel) > 3.5) {
            out += Signal("url:random_name", 1.0, "Link has a random-looking name")
        }
        if (host.count { it == '.' } >= 4) {
            out += Signal("url:deep_subdomain", 1.0, "Link has many sub-domains stacked up")
        }
        if (lower.startsWith("http://")) {
            out += Signal("url:no_https", 0.5, "Link is not secure (http)")
        }
        return out
    }

    /** Shannon entropy in bits per character. Random strings score high. */
    fun entropy(s: String): Double {
        if (s.isEmpty()) return 0.0
        val counts = HashMap<Char, Int>()
        for (c in s) counts[c] = (counts[c] ?: 0) + 1
        var h = 0.0
        for (n in counts.values) {
            val p = n.toDouble() / s.length
            h -= p * ln(p) / ln(2.0)
        }
        return h
    }
}
