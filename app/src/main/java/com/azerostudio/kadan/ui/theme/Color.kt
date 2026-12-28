package com.azerostudio.kadan.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

// Ember tokens v3.2.3-snapshot.1: 90% charcoal + 10% orange.
// Dark: bg #101014, surface #19191F, elevated #23232B, accent #FF7835,
// text #F5F5F7, secondary #A1A1AA. Brown tint dibuang; orange hanya
// active/CTA/progress/highlight. Nama lama stabil untuk call site. Existing property names remain stable
// for call sites and any persisted settings that depend on existing identifiers.
object EmberTokens {
    val Background = Color(0xFF101014)
    val Surface = Color(0xFF19191F)
    val Elevated = Color(0xFF23232B)
    val Accent = Color(0xFFFF7835)
    val TextPrimary = Color(0xFFF5F5F7)
    val TextSecondary = Color(0xFFA1A1AA)
    val Border = Color(0xFF2E2E36)
}
val RoyalBlue = Color(0xFFE85D1F)
val RoyalBlueBright = Color(0xFFFF7835)
val RoyalBlueDeep = Color(0xFFB34A1B)
val RoyalBluePale = Color(0xFFFFA26B)

val CyanFixedDim = Color(0xFFFF7835)
val KadanBlue = Color(0xFFFF7835)
val KadanFocusDarkBackground = Color(0xFF101014)

val LightColorScheme = lightColorScheme(
    primary = Color(0xFFE85D1F),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFFE3D3),
    onPrimaryContainer = Color(0xFF2A1508),
    secondary = Color(0xFF5F5F68),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFFE3D3),
    onSecondaryContainer = Color(0xFF2A1508),
    tertiary = Color(0xFF5F5F68),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFEEEEF1),
    onTertiaryContainer = Color(0xFF17171C),
    error = Color(0xFFB3261E),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFF9DEDC),
    onErrorContainer = Color(0xFF410E0B),
    background = Color(0xFFF7F7F8),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF17171C),
    onSurfaceVariant = Color(0xFF5F5F68),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFFFFFF),
    surfaceContainer = Color(0xFFEEEEF1),
    surfaceContainerHigh = Color(0xFFE8E8EC),
    surfaceContainerHighest = Color(0xFFE2E2E8),
    outline = Color(0xFF8E8E96),
    outlineVariant = Color(0xFFD8D8DE),
    inverseSurface = Color(0xFF23232B),
    inverseOnSurface = Color(0xFFF7F7F8),
    inversePrimary = Color(0xFFFFC39B),
    scrim = Color(0xFF000000)
)

val DarkColorScheme = darkColorScheme(
    primary = Color(0xFFFF7835),
    onPrimary = Color(0xFF2A1508),
    primaryContainer = Color(0xFF23232B),
    onPrimaryContainer = Color(0xFFFFE3D3),
    secondary = Color(0xFFFFA26B),
    onSecondary = Color(0xFF2A1508),
    secondaryContainer = Color(0xFF23232B),
    onSecondaryContainer = Color(0xFFFFE3D3),
    tertiary = Color(0xFFFFC39B),
    onTertiary = Color(0xFF3A2415),
    tertiaryContainer = Color(0xFF2B2B33),
    onTertiaryContainer = Color(0xFFF5F5F7),
    error = Color(0xFFF2B8B5),
    onError = Color(0xFF601410),
    errorContainer = Color(0xFF8C1D18),
    onErrorContainer = Color(0xFFF9DEDC),
    background = Color(0xFF101014),
    surface = Color(0xFF19191F),
    onSurface = Color(0xFFF5F5F7),
    onSurfaceVariant = Color(0xFFA1A1AA),
    surfaceContainerLowest = Color(0xFF101014),
    surfaceContainerLow = Color(0xFF19191F),
    surfaceContainer = Color(0xFF23232B),
    surfaceContainerHigh = Color(0xFF2B2B33),
    surfaceContainerHighest = Color(0xFF34343E),
    outline = Color(0xFF9A9AA3),
    outlineVariant = Color(0xFF2E2E36),
    inverseSurface = Color(0xFFF7F7F8),
    inverseOnSurface = Color(0xFF17171C),
    inversePrimary = Color(0xFFE85D1F),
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
    background = Color(0xFFF7F7F8),
    panel = Color(0xFFFFFFFF),
    ink = Color(0xFF17171C),
    muted = Color(0xFF5F5F68),
    divider = Color(0xFFD8D8DE),
    accent = Color(0xFFE85D1F),
    progressTrack = Color(0xFFE2E2E8)
)

internal val DarkDashboardColors = DashboardColors(
    background = Color(0xFF101014),
    panel = Color(0xFF19191F),
    ink = Color(0xFFF5F5F7),
    muted = Color(0xFFA1A1AA),
    divider = Color(0xFF2E2E36),
    accent = Color(0xFFFFA26B),
    progressTrack = Color(0xFF2E2E36)
)

internal val DashboardOcean = Color(0xFFFF7835)
internal val DashboardDeepOcean = Color(0xFFB34A1B)
internal val DashboardNav = Color(0xFF17171C)
internal val DashboardNavInk = Color(0xFF2A1508)
internal val DashboardIce = Color(0xFFF5F5F7)
// di atasnya ±6,8:1; ujung dalamnya DashboardDeepOcean lebih pekat lagi.
internal val DashboardOceanButton = Color(0xFFE85D1F)

// Decorative Ember accents for Knote cards.
// Dipilih deterministik dari #tag pertama / hash judul di NotesScreen,
// jadi knote yang sama selalu dapat warna yang sama. Dekoratif saja
// (strip gradient), tidak pernah jadi warna teks.
internal val KnoteAccents: List<Pair<Color, Color>> = listOf(
    RoyalBlueBright to RoyalBlueDeep,
    Color(0xFFFF7835) to Color(0xFFE85D1F),
    Color(0xFFFF8A4C) to Color(0xFFE85D1F),
    Color(0xFFF06A2A) to Color(0xFF9A4E24),
    Color(0xFFFFA26B) to Color(0xFFFF7835),
    Color(0xFFFF9A5C) to Color(0xFFB34A1B)
)

// Aksen ikon kategori bawaan (v1.9.12): satu rona per kategori, hanya
// untuk tint ikon kecil di chip — bukan warna teks. Dipilih cukup
// pekat terbaca di permukaan terang maupun navy gelap.
val CategoryAccentPR = Color(0xFFE05252)
val CategoryAccentSekolah = Color(0xFFFF7835)
val CategoryAccentBisnis = Color(0xFF6C4BD8)
val CategoryAccentPlan = Color(0xFF1E8FD5)
val CategoryAccentRutinitas = Color(0xFF0E9F8A)
val CategoryAccentClient = Color(0xFF9B4DCA)
val CategoryAccentPribadi = Color(0xFFD64F8E)
val CategoryAccentKesehatan = Color(0xFF2FA84F)
val CategoryAccentIbadah = Color(0xFFB8860B)
val CategoryAccentBelanja = Color(0xFFE07B24)
val CategoryAccentLainnya = Color(0xFF8E8E96)
