package com.phishguard.features.email

import com.phishguard.core.Signal
import com.phishguard.features.links.BrandRegistry
import com.phishguard.features.links.UrlAnalyzer
import com.phishguard.features.scoring.ScamLexicon
import com.phishguard.features.scoring.TextModel
import com.phishguard.features.scoring.TextNormalizer
import kotlin.math.min

/**
 * One email. On the phone we often only get sender name, address and subject
 * (from the mail app's notification). Header fields are filled when a full
 * mailbox connection is added later; missing fields are simply skipped.
 */
data class EmailInfo(
    val fromName: String,
    val fromAddress: String,
    val subject: String,
    val body: String = "",
    val replyTo: String? = null,
    val returnPath: String? = null,
    /** Raw "Authentication-Results" header, e.g. "spf=pass dkim=fail dmarc=fail". */
    val authResults: String? = null,
    val attachments: List<String> = emptyList(),
    val htmlLength: Int = 0,
    val isKnownSender: Boolean = false,
)

object EmailAnalyzer {

    private val freeMail = listOf(
        "gmail.com", "yahoo.com", "yahoo.in", "outlook.com", "hotmail.com",
        "rediffmail.com", "proton.me", "protonmail.com", "aol.com", "icloud.com",
    )

    private val dangerousExtensions = listOf(
        ".exe", ".scr", ".bat", ".cmd", ".js", ".vbs", ".hta", ".jar", ".msi",
        ".iso", ".img", ".lnk", ".html", ".htm", ".apk",
    )

    private val officialSounding = listOf("support", "bank", "security", "helpdesk", "ceo", "account", "service")

    private fun domainOf(address: String?): String? =
        address?.substringAfterLast('@', "")?.trim()?.trimEnd('>')?.lowercase()?.takeIf { it.isNotEmpty() }

    fun analyze(info: EmailInfo): List<Signal> {
        val out = ArrayList<Signal>()
        val fromDomain = domainOf(info.fromAddress) ?: ""
        val name = TextNormalizer.normalize(info.fromName).text

        if (info.isKnownSender) out += Signal("email:known", -3.0, "You've emailed this sender before")

        info.authResults?.lowercase()?.let { auth ->
            if (auth.contains("dmarc=fail")) out += Signal("email:dmarc_fail", 3.0, "Failed DMARC check: the sender may be forged")
            if (auth.contains("spf=fail")) out += Signal("email:spf_fail", 1.5, "Sent from a server the domain doesn't allow (SPF fail)")
            else if (auth.contains("spf=softfail")) out += Signal("email:spf_soft", 0.8, "SPF check soft-failed")
            if (auth.contains("dkim=fail")) out += Signal("email:dkim_fail", 1.5, "Signature check failed (DKIM)")
        }

        val brand = BrandRegistry.brandIn(name) ?: BrandRegistry.brandIn(fromDomain)
        if (brand != null && fromDomain.isNotEmpty() && !BrandRegistry.isOfficial(brand, fromDomain)) {
            out += Signal("email:brand_mismatch", 3.0, "Says it's ${brand.uppercase()} but was sent from $fromDomain")
        }
        if (fromDomain in freeMail && (brand != null || officialSounding.any { name.contains(it) })) {
            out += Signal("email:free_mail_business", 1.5, "Business-sounding name using a free email account")
        }

        val replyDomain = domainOf(info.replyTo)
        if (replyDomain != null && fromDomain.isNotEmpty() &&
            BrandRegistry.registrableDomain(replyDomain) != BrandRegistry.registrableDomain(fromDomain)
        ) {
            out += Signal("email:reply_to_diff", 1.5, "Replies would go to a different address ($replyDomain)")
        }
        val returnDomain = domainOf(info.returnPath)
        if (returnDomain != null && fromDomain.isNotEmpty() &&
            BrandRegistry.registrableDomain(returnDomain) != BrandRegistry.registrableDomain(fromDomain)
        ) {
            out += Signal("email:return_path_diff", 0.8, "Bounce address doesn't match the sender")
        }

        val badFiles = info.attachments.filter { file -> dangerousExtensions.any { file.lowercase().endsWith(it) } }
        if (badFiles.isNotEmpty()) {
            out += Signal("email:dangerous_attachment", 3.0, "Risky attachment: ${badFiles.first()}")
        }

        val norm = TextNormalizer.normalize(info.subject + "\n" + info.body)
        if (norm.mixedScriptCount > 0) {
            out += Signal("text:lookalike", min(1.0 + 0.5 * norm.mixedScriptCount, 3.0), "Uses look-alike letters to hide words")
        }
        if (norm.zeroWidthCount > 0) {
            out += Signal("text:invisible", 1.5, "Contains invisible characters to dodge filters")
        }
        out += ScamLexicon.signals(norm.text)
        for (url in UrlAnalyzer.extractUrls(norm.text)) out += UrlAnalyzer.analyzeUrl(url)

        if (info.htmlLength > 2000 && info.body.length < 100) {
            out += Signal("email:image_only", 1.0, "Almost no text, mostly images (hides words from filters)")
        }
        TextModel.signal(norm.text)?.let { ai -> if (ai.weight >= 0 || out.none { it.weight >= 1.0 }) out += ai }
        return out
    }
}
