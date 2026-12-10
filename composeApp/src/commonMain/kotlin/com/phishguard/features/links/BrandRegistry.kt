package com.phishguard.features.links

/**
 * Brands scammers love to copy, with the only domains they really use.
 * A link or email that names a brand but is NOT on one of its domains is a red flag.
 * Add a brand: one line, key in lower case plus its real domains.
 */
object BrandRegistry {

    val officialDomains: Map<String, Set<String>> = mapOf(
        "sbi" to setOf("sbi.co.in", "onlinesbi.sbi", "bank.sbi", "sbicard.com", "sbi.bank.in"),
        "hdfc" to setOf("hdfcbank.com", "hdfc.com", "hdfcbank.bank.in"),
        "icici" to setOf("icicibank.com", "icici.bank.in"),
        "axis" to setOf("axisbank.com", "axis.bank.in"),
        "kotak" to setOf("kotak.com", "kotak.bank.in"),
        "paytm" to setOf("paytm.com", "paytmbank.com"),
        "phonepe" to setOf("phonepe.com"),
        "amazon" to setOf("amazon.in", "amazon.com", "amazon.co.in"),
        "flipkart" to setOf("flipkart.com"),
        "airtel" to setOf("airtel.in", "airtel.com"),
        "jio" to setOf("jio.com"),
        "google" to setOf("google.com", "google.co.in", "googleusercontent.com", "goo.gl"),
        "apple" to setOf("apple.com", "icloud.com"),
        "microsoft" to setOf("microsoft.com", "live.com", "outlook.com", "office.com"),
        "netflix" to setOf("netflix.com"),
        "paypal" to setOf("paypal.com"),
        "irctc" to setOf("irctc.co.in"),
        "uidai" to setOf("uidai.gov.in"),
        "incometax" to setOf("incometax.gov.in"),
        "npci" to setOf("npci.org.in"),
        "whatsapp" to setOf("whatsapp.com"),
    )

    /** Second-level labels that belong to the suffix, e.g. "co.in", "gov.in", "bank.in". */
    private val secondLevel = setOf("co", "gov", "net", "org", "ac", "nic", "edu", "res", "gen", "firm", "ind", "bank", "fin")

    /** "login.secure.hdfcbank.com" -> "hdfcbank.com"; "x.sbi.co.in" -> "sbi.co.in". */
    fun registrableDomain(host: String): String {
        val labels = host.trimEnd('.').split('.').filter { it.isNotEmpty() }
        if (labels.size <= 2) return labels.joinToString(".")
        val tld = labels.last()
        val sld = labels[labels.size - 2]
        val keep = if (tld.length == 2 && sld in secondLevel) 3 else 2
        return labels.takeLast(keep).joinToString(".")
    }

    /** Maps digit tricks back to letters: "paypa1" -> "paypal", "amaz0n" -> "amazon". */
    fun fold(s: String): String = buildString(s.length) {
        for (c in s.lowercase()) append(
            when (c) {
                '0' -> 'o'; '1' -> 'l'; '3' -> 'e'; '4' -> 'a'; '5' -> 's'; '7' -> 't'
                else -> c
            }
        )
    }

    /** Which brand (if any) a piece of text such as a host name or sender name claims to be. */
    fun brandIn(text: String): String? {
        val folded = fold(text)
        val tokens = folded.split('.', '-', '_', ' ', '@', '/').filter { it.isNotEmpty() }
        for (brand in officialDomains.keys) {
            val hit = if (brand.length <= 3) {
                tokens.any { it == brand || it.startsWith(brand) }
            } else {
                folded.contains(brand)
            }
            if (hit) return brand
        }
        return null
    }

    fun isOfficial(brand: String, host: String): Boolean {
        val domains = officialDomains[brand] ?: return false
        val reg = registrableDomain(host)
        return domains.any { reg == it || host == it || host.endsWith(".$it") }
    }
}
