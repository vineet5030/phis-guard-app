package com.phishguard.ui.theme

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.phishguard.core.RiskTier

private val scheme = darkColorScheme(
    primary = PgColors.Accent,
    onPrimary = PgColors.OnAccent,
    secondary = PgColors.Cyan,
    tertiary = PgColors.Orange,
    error = PgColors.Danger,
    background = PgColors.Background,
    onBackground = PgColors.TextPrimary,
    surface = PgColors.Surface,
    onSurface = PgColors.TextPrimary,
    surfaceVariant = PgColors.SurfaceHigh,
    onSurfaceVariant = PgColors.TextSecondary,
    surfaceContainer = PgColors.Surface,
    surfaceContainerHigh = PgColors.SurfaceHigh,
    outline = PgColors.Outline,
)

/** Material 3 dark theme with PhishGuard colours. */
@Composable
fun PhishGuardTheme(largeText: Boolean = false, content: @Composable () -> Unit) {
    // "Larger text" multiplies the phone's own font size by 1.2 for every sp-sized text in the app.
    val density = LocalDensity.current
    val scaled = if (largeText) Density(density.density, density.fontScale * 1.2f) else density
    CompositionLocalProvider(LocalDensity provides scaled) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}

/** The colour that goes with each verdict. */
fun tierColor(tier: RiskTier): Color = when (tier) {
    RiskTier.ALLOW -> PgColors.Safe
    RiskTier.WARN -> PgColors.Warn
    RiskTier.BLOCK -> PgColors.Danger
}

/** Colour for a whole verdict: like [tierColor], but "low risk" allowed items get teal. */
fun verdictColor(v: com.phishguard.core.Verdict): Color =
    if (com.phishguard.ui.model.RiskWording.isLowRisk(v)) PgColors.Teal else tierColor(v.tier)
