package com.phishguard.core

import com.google.i18n.phonenumbers.NumberParseException
import com.google.i18n.phonenumbers.PhoneNumberUtil

private val util: PhoneNumberUtil by lazy { PhoneNumberUtil.getInstance() }

actual fun initPhoneNumbers() {
    // Parsing once forces the metadata for India (and the util itself) to load now.
    runCatching { util.parse("+919876543210", "IN") }
}

actual fun phoneKey(raw: String): String {
    val text = raw.trim()
    // libphonenumber turns letters into keypad digits (1-800-FLOWERS); sender names must not become numbers.
    if (text.isEmpty() || text.any { it.isLetter() }) return simplePhoneKey(text)
    val digits = text.count { it.isDigit() }
    if (digits < 6) return simplePhoneKey(text)   // short codes like 1909: keep as written
    return try {
        val n = util.parse(text, "IN")
        val national = util.getNationalSignificantNumber(n)
        if (n.countryCode == 91) national else "${n.countryCode}$national"
    } catch (e: NumberParseException) {
        simplePhoneKey(text)
    } catch (e: Exception) {
        simplePhoneKey(text)
    }
}
