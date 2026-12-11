package com.phishguard.ui.components.settings

import androidx.compose.runtime.Composable
import com.phishguard.ui.components.common.InfoParagraph
import com.phishguard.ui.model.RiskWording
import com.phishguard.ui.model.ProtectionStatus

/** Text for the Help (?) sheet on Settings. */
@Composable
fun HelpContent() {
    InfoParagraph("How PhishGuard decides", "Every call, SMS, email and link gets a risk score from 0 to 100%, worked out on this phone in a few milliseconds, with no internet. ${RiskWording.legend()}. It uses built-in rules with weighted scoring, and for message text also a trained AI model (details in Protection Status).")
    InfoParagraph("How a call is checked", "In this order, on the phone, with no internet: 1) on your block list → rejected silently; 2) a saved contact → allowed; 3) a number you marked Not spam → allowed; 4) on the local spam list → its saved score is used; 5) anything else gets a risk score and is noted for an online lookup later. Scores: rejected at 85%+ if Auto-Drop is on, warned at 50–84%. If anything goes wrong, the call is allowed. Each call's log entry shows which check decided it and how long it took; Settings → Call check speed shows the totals.")
    InfoParagraph("Same lines for every type", "Calls, SMS, emails and links all use these same score lines. What differs is the evidence each type looks at (caller ID and country codes for calls, scam phrases and links for SMS, sender checks for email).")
    InfoParagraph("The numbers on each screen", "Checked = everything looked at. Threats caught = blocked + warned. Auto-blocked % (Shield) = blocked ÷ threats caught, rounded to one decimal (2 of 7 = 28.6%). The line under the ring shows the actual counts.")
    InfoParagraph("Status words", "Active = switched on and Android gave the access it needs. Needs access = switched on but a permission is missing. Simulated = Windows preview, nothing real is protected. Off = switched off. Settings → Protection Status lists them all.")
    InfoParagraph("Low risk · allowed", "Some warning signs were found but not enough to warn you. The item is let through and you can still block it from Logs.")
    InfoParagraph("Block or trust a sender", "Open a call or SMS entry in Logs and tap Block sender or Not spam (you can Undo right after). Manage both lists under Blocking Preferences. Email and link entries don't have these buttons: mark spam emails in your mail app instead.")
    InfoParagraph("Wrong verdict?", "Open any log entry and tap It's a scam / It's actually safe. A ✓ Saved line confirms it, and Undo removes it again. Your answer is stored on this device only and does not change the score or block anything by itself.")
    InfoParagraph("Links", "PhishGuard shows each link exactly as written (http stays http), its domain, and warnings for look-alike, shortened and unencrypted links. It never opens links, so where a short link or redirect really leads is shown as \"not checked\". A domain name alone is not proof that a site is genuine.")
    InfoParagraph("What is saved", "Settings, blocked and trusted numbers and Wrong-verdict answers are kept after you close the app. The activity log is kept for 30 days by default; change it in Privacy & Data, where you can also export (after you agree) or delete everything.")
    InfoParagraph("Demo data", "Load Demo Data adds 12 sample entries once (pressing it again tells you they're already there). Reset Demo Data removes only those samples; your scans, lists and answers stay. The Windows preview adds the samples by itself only on its very first start.")
    InfoParagraph("Check something yourself", "Shield tab → Quick Scan (at the top): paste an SMS, a link or a phone number and tap Scan now. The verdict and \"What to do\" appear right below. For QR codes, tap Choose QR image (Windows) or QR from photo / Scan with camera (Android): you see what the code contains and its risk; nothing is opened. Settings → Test Center has 6 ready-made examples.")
    InfoParagraph("Larger text", "Settings → System → Larger text makes everything in PhishGuard 20% bigger, on top of your phone's font size.")
    InfoParagraph("Permissions", "Call screening, SMS and notification access are needed on an Android phone for live protection. They do nothing in the Windows preview. Settings → Protection Status shows what is really running.")
}

/** Text for the About sheet. */
@Composable
fun AboutContent(platformName: String) {
    InfoParagraph("PhishGuard AI 0.3.0", "Anti-phishing and spam protection for calls, SMS, email and links. Running on: $platformName.")
    InfoParagraph("Private by design", "All checks run on the device. Messages and numbers are never uploaded.")
    InfoParagraph("Built with", "Kotlin, Compose Multiplatform and Material 3.")
    InfoParagraph("Rules or AI?", ProtectionStatus.DETECTION_NOTE)
}
