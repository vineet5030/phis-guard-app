package com.phishguard.ui.model

/**
 * Extra advice for what a QR code contains. UPI "scan to receive money" is a
 * common scam in India: scanning a UPI QR can only ever send money.
 */
object QrAdvice {
    fun noteFor(text: String): String {
        val t = text.trim()
        if (t.startsWith("upi:", ignoreCase = true)) {
            val params = t.substringAfter('?', "").split('&').associate {
                it.substringBefore('=').lowercase() to it.substringAfter('=', "").replace("%20", " ").replace('+', ' ')
            }
            val payee = params["pn"]?.takeIf { it.isNotBlank() } ?: params["pa"] ?: "unknown"
            val amount = params["am"]?.let { " · Amount ₹$it" } ?: ""
            return "⚠ UPI payment QR: pays TO $payee$amount. Scanning a QR can only SEND your money. " +
                "You never scan or enter a PIN to receive money."
        }
        return "Read from the QR code and checked without opening it."
    }
}
