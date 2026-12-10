package com.phishguard.features.feedback

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update

/** What the user said about a verdict. */
enum class UserVerdict { ACTUALLY_SCAM, ACTUALLY_SAFE }

/**
 * "Wrong verdict?" answers, keyed by log entry id.
 * Stays on this phone only (saved by LocalData, survives a restart) and can be undone.
 * Answers don't change detection by themselves; a later training step can learn from them.
 */
object VerdictFeedback {
    private val _answers = MutableStateFlow<Map<Long, UserVerdict>>(emptyMap())
    val answers: StateFlow<Map<Long, UserVerdict>> = _answers

    fun set(eventId: Long, verdict: UserVerdict) = _answers.update { it + (eventId to verdict) }
    fun clear(eventId: Long) = _answers.update { it - eventId }
    fun clearAll() { _answers.value = emptyMap() }

    /** Puts back answers saved by an earlier run (called once at start-up). */
    fun restore(saved: Map<Long, UserVerdict>) = _answers.update { saved + it }
}
