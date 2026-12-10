package com.phishguard.ui.model

import androidx.compose.runtime.staticCompositionLocalOf

/** Shows a short message at the bottom (snackbar), optionally with an Undo button. */
typealias Notify = (message: String, undo: (() -> Unit)?) -> Unit

/** True in the Windows preview: every screen then shows a "simulated" banner. */
val LocalPreviewMode = staticCompositionLocalOf { false }
