package com.phishguard.core

/**
 * The one key a phone number is stored and compared under, so "+91 98765 43210",
 * "098765 43210" and "9876543210" are the same number.
 *  - Indian numbers: the 10-digit national number ("9876543210")
 *  - Other countries: country code + national number ("23276123456")
 *  - Sender names like "VM-HDFCBK": digits only (usually empty)
 * Android and the Windows preview use Google's libphonenumber (offline); see [simplePhoneKey] for the fallback.
 */
expect fun phoneKey(raw: String): String

/** Loads libphonenumber's metadata once at start-up, so the first call isn't slowed down. */
expect fun initPhoneNumbers()

/** Fallback used when libphonenumber can't parse the text. Same rules as v0.1. */
fun simplePhoneKey(raw: String): String {
    val digits = raw.filter { it.isDigit() }
    return when {
        digits.length == 12 && digits.startsWith("91") -> digits.substring(2)
        digits.length == 11 && digits.startsWith("0") -> digits.substring(1)
        digits.length == 14 && digits.startsWith("0091") -> digits.substring(4)
        else -> digits
    }
}
