package com.sovit.pixsweep.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val BrandPurple = Color(0xFF6C4BD8)
val BrandPink = Color(0xFFFF5C8A)
val BrandGreen = Color(0xFF00E5A0)
val BgDark = Color(0xFF0E0B1A)
val SurfaceDark = Color(0xFF1A1430)
val CardDark = Color(0xFF241B3F)
val TextPrimary = Color(0xFFF3F0FF)
val TextSecondary = Color(0xFFB7AED6)

private val DarkScheme = darkColorScheme(
    primary = BrandPurple,
    secondary = BrandPink,
    tertiary = BrandGreen,
    background = BgDark,
    surface = SurfaceDark,
    surfaceVariant = CardDark,
    onBackground = TextPrimary,
    onSurface = TextPrimary,
    onSurfaceVariant = TextSecondary
)

@Composable
fun PixSweepTheme(content: @Composable () -> Unit) {
    // Always-dark brand look; large readable type via MaterialTheme defaults.
    MaterialTheme(colorScheme = DarkScheme, content = content)
}
