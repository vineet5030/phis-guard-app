package com.phishguard.ui.components.settings

import androidx.compose.runtime.Composable
import com.phishguard.ui.components.common.InfoParagraph
import com.phishguard.ui.model.RiskWording

/** Text for the Help (?) sheet on Settings. */
@Composable
fun HelpContent() {
    InfoParagraph("How PhishGuard decides", "Every call, SMS, email and link gets a risk score from 0 to 100%, worked out on this phone in a few milliseconds, with no internet. ${RiskWording.legend()}.")
    InfoParagraph("Low risk · allowed", "Some warning signs were found but not enough to warn you. The item is let through and you can still block it from Logs.")
    InfoParagraph("Block or trust a sender", "Open any entry in Logs and tap Block sender or Not spam. Manage both lists here under Blocking Preferences.")
    InfoParagraph("Check something yourself", "Shield tab → Quick Scan: paste an SMS, a link or a phone number.")
    InfoParagraph("Permissions", "Call screening, SMS and notification access are needed on an Android phone for live protection. They do nothing in the Windows preview.")
}

/** Text for the About sheet. */
@Composable
fun AboutContent(platformName: String) {
    InfoParagraph("PhishGuard AI 0.2.0", "Anti-phishing and spam protection for calls, SMS, email and links. Running on: $platformName.")
    InfoParagraph("Private by design", "All checks run on the device. Messages and numbers are never uploaded.")
    InfoParagraph("Built with", "Kotlin, Compose Multiplatform and Material 3. Detection engine: on-device scoring of scam signals (Hindi, Hinglish and English phrases, fake brand links, spoofed caller IDs).")
}
