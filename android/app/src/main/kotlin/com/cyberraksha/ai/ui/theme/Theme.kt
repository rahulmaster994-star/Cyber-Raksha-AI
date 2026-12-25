package com.cyberraksha.ai.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val CyberRakshaDarkColorScheme = darkColorScheme(
    primary           = CyberCyan,
    onPrimary         = DarkBackground,
    primaryContainer  = CyberCyanDark,
    secondary         = CyberViolet,
    onSecondary       = TextPrimary,
    tertiary          = CyberBlue,
    background        = DarkBackground,
    onBackground      = TextPrimary,
    surface           = DarkSurface,
    onSurface         = TextPrimary,
    surfaceVariant    = DarkSurfaceVar,
    onSurfaceVariant  = TextSecondary,
    outline           = DarkOutline,
    error             = SeverityCritical,
    onError           = TextPrimary
)

private val CyberRakshaLightColorScheme = lightColorScheme(
    primary           = Color(0xFF0077A8),
    onPrimary         = Color.White,
    primaryContainer  = Color(0xFFCFFAFE),
    secondary         = Color(0xFF6D28D9),
    onSecondary       = Color.White,
    tertiary          = Color(0xFF1D4ED8),
    background        = Color(0xFFF4F6FB),
    onBackground      = Color(0xFF0F172A),
    surface           = Color.White,
    onSurface         = Color(0xFF0F172A),
    surfaceVariant    = Color(0xFFE2E8F0),
    onSurfaceVariant  = Color(0xFF334155),
    outline           = Color(0xFFCBD5E1),
    error             = Color(0xFFBE123C),
    onError           = Color.White
)

private fun scaledTypography(base: Typography, scale: Float): Typography = base.copy(
    displayLarge = base.displayLarge.copy(fontSize = base.displayLarge.fontSize * scale),
    headlineMedium = base.headlineMedium.copy(fontSize = base.headlineMedium.fontSize * scale),
    titleLarge = base.titleLarge.copy(fontSize = base.titleLarge.fontSize * scale),
    titleMedium = base.titleMedium.copy(fontSize = base.titleMedium.fontSize * scale),
    bodyLarge = base.bodyLarge.copy(fontSize = base.bodyLarge.fontSize * scale),
    bodyMedium = base.bodyMedium.copy(fontSize = base.bodyMedium.fontSize * scale),
    labelLarge = base.labelLarge.copy(fontSize = base.labelLarge.fontSize * scale),
    labelMedium = base.labelMedium.copy(fontSize = base.labelMedium.fontSize * scale)
)

@Composable
fun CyberRakshaTheme(
    darkTheme: Boolean = true,
    elderlyMode: Boolean = false,
    content: @Composable () -> Unit
) {
    val scheme = if (darkTheme) CyberRakshaDarkColorScheme else CyberRakshaLightColorScheme
    val typo = if (elderlyMode) scaledTypography(CyberRakshaTypography, 1.15f) else CyberRakshaTypography
    MaterialTheme(
        colorScheme = scheme,
        typography  = typo,
        content     = content
    )
}
