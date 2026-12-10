package com.phishguard.ui.components.verdict

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import com.phishguard.features.links.BrandRegistry
import com.phishguard.features.links.UrlAnalyzer
import com.phishguard.ui.theme.PgColors
import com.phishguard.ui.theme.PgType

/**
 * For every link in a message: the link exactly as written (scheme kept, never
 * rewritten to https), its domain, and warnings for unencrypted, shortened and
 * look-alike links. PhishGuard never opens a link, so the final destination
 * behind a short link or redirect is shown as "not checked" rather than guessed.
 */
@Suppress("DEPRECATION") // LocalClipboardManager: simple and works on Android + desktop
@Composable
fun LinkDetails(text: String, modifier: Modifier = Modifier) {
    val urls = UrlAnalyzer.extractUrls(text)
    if (urls.isEmpty()) return
    val clipboard = LocalClipboardManager.current
    Column(modifier.fillMaxWidth()) {
        Text("Links in this message", style = PgType.Subtitle)
        urls.take(5).forEach { url ->
            val host = UrlAnalyzer.hostOf(url)
            val domain = BrandRegistry.registrableDomain(host)
            val brand = BrandRegistry.brandIn(host)
            val lookalike = brand != null && !BrandRegistry.isOfficial(brand, host)
            val short = UrlAnalyzer.isShortener(host)
            val scheme = UrlAnalyzer.schemeOf(url)
            val warn = lookalike || short || scheme == "http"
            Column(
                Modifier.padding(top = 8.dp).fillMaxWidth().clip(RoundedCornerShape(12.dp))
                    .background(PgColors.Background.copy(alpha = 0.6f)).padding(10.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Domain: $domain", style = PgType.Subtitle.copy(color = if (warn) PgColors.Warn else PgColors.TextPrimary))
                        Text("Exact link (as written):", style = PgType.Caption, modifier = Modifier.padding(top = 4.dp))
                        // Full text, no ellipsis: the scheme and path must stay visible.
                        Text(url, style = PgType.Body, maxLines = 4)
                    }
                    TextButton(onClick = { clipboard.setText(AnnotatedString(url)) }) { Text("Copy", color = PgColors.Cyan) }
                }
                Text("Connection: ${connectionLabel(scheme)}", style = PgType.Caption.copy(color = if (scheme == "http") PgColors.Warn else PgColors.TextMuted))
                Text(
                    if (short) "Final destination: hidden behind a short link (not checked)"
                    else "Final destination: not checked (redirects are not followed)",
                    style = PgType.Caption,
                )
                Text(
                    "Why not checked: following a link contacts the scammer's server, which can tell them your phone is active. PhishGuard never does that.",
                    style = PgType.Caption,
                )
                if (lookalike) Text("⚠ Uses the name ${brand!!.uppercase()} but is not their official site.", style = PgType.Body.copy(color = PgColors.Warn))
                if (short) Text("⚠ Shortened link: the real destination is hidden. PhishGuard doesn't open links, so it can't see where this one leads.", style = PgType.Body.copy(color = PgColors.Warn))
                if (host.contains("xn--")) Text("⚠ Uses look-alike international letters.", style = PgType.Body.copy(color = PgColors.Warn))
                if (scheme == "http") Text("⚠ Not encrypted (http). Real banks and shops use https.", style = PgType.Body.copy(color = PgColors.Warn))
            }
        }
        Text(
            "A domain name alone doesn't prove a site is genuine, and https only means the connection is encrypted, not that the site is safe. " +
                "Don't open a link to check it: copy it and ask someone you trust, or type the official address yourself.",
            style = PgType.Caption,
            modifier = Modifier.padding(top = 6.dp),
        )
    }
}

private fun connectionLabel(scheme: String?): String = when (scheme) {
    "https" -> "https (encrypted, which is not proof of safety)"
    "http" -> "http (NOT encrypted)"
    null -> "no http/https written; a browser would pick one"
    else -> "$scheme"
}
