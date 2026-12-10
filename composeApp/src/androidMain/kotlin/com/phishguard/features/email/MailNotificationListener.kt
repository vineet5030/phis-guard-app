package com.phishguard.features.email

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.phishguard.core.Alerts
import com.phishguard.core.AndroidClock
import com.phishguard.core.Channel
import com.phishguard.core.RiskTier
import com.phishguard.features.links.UrlAnalyzer
import com.phishguard.features.scoring.PhishGuardEngine
import com.phishguard.features.settings.ProtectionSettings
import com.phishguard.features.threatlog.ThreatLog

/**
 * Reads new-mail notifications (sender name, subject, preview) from mail apps,
 * and links inside chat-app notifications. Android gives apps no other way to
 * see Gmail or WhatsApp content without the user signing in to those services.
 */
class MailNotificationListener : NotificationListenerService() {

    private val mailApps = setOf(
        "com.google.android.gm",
        "com.microsoft.office.outlook",
        "com.yahoo.mobile.client.android.mail",
        "ch.protonmail.android",
        "com.samsung.android.email.provider",
    )

    private val chatApps = setOf(
        "com.whatsapp",
        "com.whatsapp.w4b",
        "org.telegram.messenger",
        "com.instagram.android",
    )

    /** Mail apps re-post the same notification; remember what we've already checked. */
    private val seen = LinkedHashSet<Int>()

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        val pkg = sbn.packageName
        if (pkg !in mailApps && pkg !in chatApps) return
        val n = sbn.notification
        if (n.flags and Notification.FLAG_GROUP_SUMMARY != 0) return

        val extras = n.extras
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
        val big = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString() ?: text
        if (title.isEmpty() && text.isEmpty()) return

        val fingerprint = (pkg + title + big).hashCode()
        if (!seen.add(fingerprint)) return
        if (seen.size > 200) seen.remove(seen.first())

        val settings = ProtectionSettings.current
        if (pkg in mailApps && settings.emailProtection) {
            val verdict = PhishGuardEngine.checkEmail(EmailInfo(fromName = title, fromAddress = "", subject = text, body = big))
            ThreatLog.record(Channel.EMAIL, title, text, verdict, AndroidClock.label())
            Alerts.forVerdict(this, verdict, title)
        } else if (pkg in chatApps && settings.linkProtection) {
            for (url in UrlAnalyzer.extractUrls(big)) {
                val verdict = PhishGuardEngine.checkLink(url)
                if (verdict.tier == RiskTier.ALLOW) continue
                ThreatLog.record(Channel.LINK, "$title (chat)", url, verdict, AndroidClock.label())
                Alerts.forVerdict(this, verdict, url)
            }
        }
    }
}
