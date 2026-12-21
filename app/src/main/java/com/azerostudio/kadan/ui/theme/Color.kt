package com.azerostudio.kadan.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

/*
 * THE ONLY file in Kadan where literal colours may appear.
 *
 * Kadan v1.2 brand — Biru Laut + Hitam Charcoal, gaya semi-tech / SaaS.
 *  - Biru Laut (Ocean Blue): deep ocean #0369A1 in light, bright ocean
 *    #38B6E8 in dark so it stays legible on charcoal.
 *  - Hitam Charcoal: dark background #0C1116, cards one layer lighter
 *    (#17222A), never pure black cards on pure black background.
 *  - Light scheme is the same brand in reverse: pale ocean-tinted
 *    surfaces (#F2F6F9) so light and dark feel like one product, not two.
 *
 * Rule (Material 3): screens must never use a hex value or
 * Color.White/Black directly. They read roles only, e.g.
 * MaterialTheme.colorScheme.primary, .surfaceContainerLow,
 * .onSurfaceVariant, .errorContainer. That is what makes light/dark
 * switching work without touching every screen.
 *
 * Dynamic colour (Material You) is OFF by default in KadanTheme for v1.2:
 * a reminder's due-time legibility and the ocean/charcoal brand matter
 * more than wallpaper matching.
 */
// Brand Accent Colors for gradients and ambient effects
val CyanFixedDim = Color(0xFF00D3FC)
val KadanBlue = Color(0xFF087FFA)
val KadanFocusDarkBackground = Color(0xFF000416)

val LightColorScheme = lightColorScheme(
    primary = Color(0xFF087FFA),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFDCE7F5),
    onPrimaryContainer = Color(0xFF001A72),
    secondary = Color(0xFF0079FC),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFD6E9FF),
    onSecondaryContainer = Color(0xFF001A72),
    tertiary = Color(0xFF00A7EC),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFD7F2FF),
    onTertiaryContainer = Color(0xFF002B55),
    error = Color(0xFFB3261E),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFF9DEDC),
    onErrorContainer = Color(0xFF410E0B),
    background = Color(0xFFF5F6FC),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF000416),
    onSurfaceVariant = Color(0xFF344E7A),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF0F4FC),
    surfaceContainer = Color(0xFFE6ECF8),
    surfaceContainerHigh = Color(0xFFDCE7F5),
    surfaceContainerHighest = Color(0xFFCFDDF2),
    outline = Color(0xFF6A7FA6),
    outlineVariant = Color(0xFFB7C8E2),
    inverseSurface = Color(0xFF102452),
    inverseOnSurface = Color(0xFFF5F6FC),
    inversePrimary = Color(0xFF81B8FF),
    scrim = Color(0xFF000000)
)

val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF00D3FC),
    onPrimary = Color(0xFF001A72),
    primaryContainer = Color(0xFF06358A),
    onPrimaryContainer = Color(0xFFDCE7F5),
    secondary = Color(0xFF3D8BFF),
    onSecondary = Color(0xFF001A72),
    secondaryContainer = Color(0xFF102A68),
    onSecondaryContainer = Color(0xFFDCE7F5),
    tertiary = Color(0xFF45CCF8),
    onTertiary = Color(0xFF04293D),
    tertiaryContainer = Color(0xFF083967),
    onTertiaryContainer = Color(0xFFD7F2FF),
    error = Color(0xFFF2B8B5),
    onError = Color(0xFF601410),
    errorContainer = Color(0xFF8C1D18),
    onErrorContainer = Color(0xFFF9DEDC),
    background = Color(0xFF000416),
    surface = Color(0xFF050D2C),
    onSurface = Color(0xFFF5F6FC),
    onSurfaceVariant = Color(0xFFB9C8E5),
    surfaceContainerLowest = Color(0xFF000416),
    surfaceContainerLow = Color(0xFF071641),
    surfaceContainer = Color(0xFF0B2056),
    surfaceContainerHigh = Color(0xFF102A68),
    surfaceContainerHighest = Color(0xFF183778),
    outline = Color(0xFF91A9D4),
    outlineVariant = Color(0xFF304879),
    inverseSurface = Color(0xFFF5F6FC),
    inverseOnSurface = Color(0xFF000416),
    inversePrimary = Color(0xFF087FFA),
    scrim = Color(0xFF000000)
)

internal data class DashboardColors(
    val background: Color,
    val panel: Color,
    val ink: Color,
    val muted: Color,
    val divider: Color,
    val accent: Color,
    val progressTrack: Color
)

internal val LightDashboardColors = DashboardColors(
    background = Color(0xFFEAF1FF),
    panel = Color(0xFFF5F6FC),
    ink = Color(0xFF000B3D),
    muted = Color(0xFF465B8A),
    divider = Color(0xFFD2DDF2),
    accent = Color(0xFF087FFA),
    progressTrack = Color(0xFFC9DCFF)
)

internal val DarkDashboardColors = DashboardColors(
    background = Color(0xFF000416),
    panel = Color(0xFF071641),
    ink = Color(0xFFF5F6FC),
    muted = Color(0xFFB9C8E5),
    divider = Color(0xFF304879),
    accent = Color(0xFF00D3FC),
    progressTrack = Color(0xFF203D82)
)

internal val DashboardOcean = Color(0xFF087FFA)
internal val DashboardDeepOcean = Color(0xFF0021FC)
internal val DashboardNav = Color(0xFF000416)
internal val DashboardNavInk = Color(0xFF001A72)
internal val DashboardIce = Color(0xFFF5F6FC)
// Ujung terang gradient tombol utama. DashboardOcean (#087FFA) vs teks ice
// cuma 3.59:1 — di bawah 4.5:1 untuk teks tombol. #0057D9 = 5.79:1,
// dan ujung dalamnya DashboardDeepOcean = 7.42:1.
internal val DashboardOceanButton = Color(0xFF0057D9)
