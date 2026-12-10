package com.phishguard.ui.navigation

import androidx.compose.runtime.Composable

/**
 * Android's back gesture / back button. On a phone, going "back" from Logs,
 * Shield or Settings returns to Home instead of closing the app.
 * The Windows preview has no back button, so it does nothing there.
 */
@Composable
expect fun SystemBack(enabled: Boolean, onBack: () -> Unit)
