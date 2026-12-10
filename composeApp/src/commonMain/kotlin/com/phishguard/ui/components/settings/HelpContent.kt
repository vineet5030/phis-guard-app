package com.phishguard.ui.components.settings

import androidx.compose.runtime.Composable
import com.phishguard.ui.components.common.InfoParagraph
import com.phishguard.ui.model.RiskWording

/** Text for the Help (?) sheet on Settings. */
@Composable
fun HelpContent() {
    InfoParagraph("How PhishGuard decides", "Every call, SMS, email and link gets a risk score from 0 to 100%, worked out on this phone in a few milliseconds, with no internet. ${RiskWording.legend()}.")
    InfoParagraph("Same lines for every type", "Calls, SMS, emails and links all use these same score lines. What differs is the evidence each type looks at (caller ID and country codes for calls, scam phrases and links for SMS, sender checks for email).")
    InfoParagraph("The numbers on each screen", "Checked = everything looked at. Threats caught = blocked + warned. Auto-blocked % (Shield) = blocked ÷ threats caught.")
    InfoParagraph("Low risk · allowed", "Some warning signs were found but not enough to warn you. The item is let through and you can still block it from Logs.")
    InfoParagraph("Block or trust a sender", "Open a call or SMS entry in Logs and tap Block sender or Not spam (you can Undo right after). Manage both lists under Blocking Preferences. Email and link entries don't have these buttons: mark spam emails in your mail app instead.")
    InfoParagraph("Demo data", "Load Demo Data adds 12 sample entries once (pressing it again tells you they're already there). Reset Demo Data removes only those samples.")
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
