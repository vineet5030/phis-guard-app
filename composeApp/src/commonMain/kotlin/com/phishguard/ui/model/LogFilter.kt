package com.phishguard.ui.model

import com.phishguard.core.Channel
import com.phishguard.ui.strings.Strings

/** The filter chips at the top of the Logs screen. */
enum class LogFilter(val label: String, val channel: Channel?) {
    ALL(Strings.FilterAll, null),
    CALLS(Strings.FilterCalls, Channel.CALL),
    SMS(Strings.FilterSms, Channel.SMS),
    WEB(Strings.FilterWeb, Channel.LINK),
    EMAIL(Strings.FilterEmail, Channel.EMAIL);

    companion object {
        fun of(channel: Channel): LogFilter = entries.first { it.channel == channel }
    }
}
