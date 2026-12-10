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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.phishguard.features.links.BrandRegistry
import com.phishguard.features.links.UrlAnalyzer
import com.phishguard.ui.theme.PgColors
import com.phishguard.ui.theme.PgType

/**
 * For every link in a message: the real site it points to, warnings for
 * shortened and look-alike links, and a Copy button. PhishGuard never opens
 * the link itself, so redirects behind short links are not followed.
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
            val site = BrandRegistry.registrableDomain(host)
            val brand = BrandRegistry.brandIn(host)
            val lookalike = brand != null && !BrandRegistry.isOfficial(brand, host)
            val short = UrlAnalyzer.isShortener(host)
            Column(
                Modifier.padding(top = 8.dp).fillMaxWidth().clip(RoundedCornerShape(12.dp))
                    .background(PgColors.Background.copy(alpha = 0.6f)).padding(10.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Real site: $site", style = PgType.Subtitle.copy(color = if (lookalike || short) PgColors.Warn else PgColors.TextPrimary))
                        Text(url, style = PgType.Caption, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    TextButton(onClick = { clipboard.setText(AnnotatedString(url)) }) { Text("Copy", color = PgColors.Cyan) }
                }
                if (lookalike) Text("⚠ Uses the name ${brand!!.uppercase()} but is not their official site.", style = PgType.Body.copy(color = PgColors.Warn))
                if (short) Text("⚠ Shortened link: the real destination is hidden. PhishGuard doesn't open links, so it can't see where this one leads.", style = PgType.Body.copy(color = PgColors.Warn))
                if (host.contains("xn--")) Text("⚠ Uses look-alike international letters.", style = PgType.Body.copy(color = PgColors.Warn))
            }
        }
        Text("Don't open a link to check it. Copy it and ask someone you trust, or type the official address yourself.", style = PgType.Caption, modifier = Modifier.padding(top = 6.dp))
    }
}
