package com.phishguard.ui.navigation

import androidx.compose.runtime.Composable

@Composable
actual fun SystemBack(enabled: Boolean, onBack: () -> Unit) {
    // A desktop window has no system back button.
}
