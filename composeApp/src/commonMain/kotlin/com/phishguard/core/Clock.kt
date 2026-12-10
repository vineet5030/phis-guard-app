package com.phishguard.core

/** Current time in ms since 1970. */
expect fun nowMillis(): Long

/** Day number in the device's time zone, so entries can be grouped by day. */
expect fun localEpochDay(millis: Long): Long

/** "10 Dec 2026, 14:05" in the device's time zone. */
expect fun dateTimeLabel(millis: Long): String
