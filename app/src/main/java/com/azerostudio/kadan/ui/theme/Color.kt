package com.azerostudio.kadan.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

// Ember colors for Android surfaces. Existing property names remain stable
// for call sites and any persisted settings that depend on existing identifiers.
val RoyalBlue = Color(0xFFA43612)
val RoyalBlueBright = Color(0xFFB94318)
val RoyalBlueDeep = Color(0xFF67270F)
val RoyalBluePale = Color(0xFFFFB46E)

val CyanFixedDim = Color(0xFFF47732)
val KadanBlue = Color(0xFFB94318)
val KadanFocusDarkBackground = Color(0xFF100E0D)

val LightColorScheme = lightColorScheme(
    primary = Color(0xFFA43612),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFADFCF),
    onPrimaryContainer = Color(0xFF321509),
    secondary = Color(0xFF994324),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFADFCF),
    onSecondaryContainer = Color(0xFF321509),
    tertiary = Color(0xFF914921),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFF8E4D5),
    onTertiaryContainer = Color(0xFF47220F),
    error = Color(0xFFB3261E),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFF9DEDC),
    onErrorContainer = Color(0xFF410E0B),
    background = Color(0xFFFBF5EF),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF281C16),
    onSurfaceVariant = Color(0xFF695046),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFFF9F3),
    surfaceContainer = Color(0xFFF4E6DB),
    surfaceContainerHigh = Color(0xFFFADFCF),
    surfaceContainerHighest = Color(0xFFE8D0C0),
    outline = Color(0xFF876B59),
    outlineVariant = Color(0xFFD9C5B7),
    inverseSurface = Color(0xFF332016),
    inverseOnSurface = Color(0xFFFBF5EF),
    inversePrimary = Color(0xFFFFBE95),
    scrim = Color(0xFF000000)
)

val DarkColorScheme = darkColorScheme(
    primary = Color(0xFFF47732),
    onPrimary = Color(0xFF321509),
    primaryContainer = Color(0xFF63311D),
    onPrimaryContainer = Color(0xFFFADFCF),
    secondary = Color(0xFFFFB46E),
    onSecondary = Color(0xFF321509),
    secondaryContainer = Color(0xFF3F2518),
    onSecondaryContainer = Color(0xFFFADFCF),
    tertiary = Color(0xFFFFBE95),
    onTertiary = Color(0xFF47220F),
    tertiaryContainer = Color(0xFF512E20),
    onTertiaryContainer = Color(0xFFF8E4D5),
    error = Color(0xFFF2B8B5),
    onError = Color(0xFF601410),
    errorContainer = Color(0xFF8C1D18),
    onErrorContainer = Color(0xFFF9DEDC),
    background = Color(0xFF100E0D),
    surface = Color(0xFF191614),
    onSurface = Color(0xFFFFF6EF),
    onSurfaceVariant = Color(0xFFBDB0A6),
    surfaceContainerLowest = Color(0xFF100E0D),
    surfaceContainerLow = Color(0xFF191614),
    surfaceContainer = Color(0xFF24201D),
    surfaceContainerHigh = Color(0xFF302720),
    surfaceContainerHighest = Color(0xFF453329),
    outline = Color(0xFFA38978),
    outlineVariant = Color(0xFF39312C),
    inverseSurface = Color(0xFFFBF5EF),
    inverseOnSurface = Color(0xFF281C16),
    inversePrimary = Color(0xFFA43612),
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
    background = Color(0xFFFBF5EF),
    panel = Color(0xFFFFF9F3),
    ink = Color(0xFF281C16),
    muted = Color(0xFF695046),
    divider = Color(0xFFD9C5B7),
    accent = Color(0xFFA43612),
    progressTrack = Color(0xFFE8D0C0)
)

internal val DarkDashboardColors = DashboardColors(
    background = Color(0xFF100E0D),
    panel = Color(0xFF191614),
    ink = Color(0xFFFFF6EF),
    muted = Color(0xFFBDB0A6),
    divider = Color(0xFF39312C),
    accent = Color(0xFFFFB46E),
    progressTrack = Color(0xFF39312C)
)

internal val DashboardOcean = Color(0xFFB94318)
internal val DashboardDeepOcean = Color(0xFF67270F)
internal val DashboardNav = Color(0xFF281C16)
internal val DashboardNavInk = Color(0xFF321509)
internal val DashboardIce = Color(0xFFFFF6EF)
// di atasnya ±6,8:1; ujung dalamnya DashboardDeepOcean lebih pekat lagi.
internal val DashboardOceanButton = Color(0xFFA43612)

// Decorative Ember accents for Knote cards.
// Dipilih deterministik dari #tag pertama / hash judul di NotesScreen,
// jadi knote yang sama selalu dapat warna yang sama. Dekoratif saja
// (strip gradient), tidak pernah jadi warna teks.
internal val KnoteAccents: List<Pair<Color, Color>> = listOf(
    RoyalBlueBright to RoyalBlueDeep,
    Color(0xFFF47732) to Color(0xFFA43612),
    Color(0xFFD07438) to Color(0xFF743A24),
    Color(0xFFC85C2A) to Color(0xFF793617),
    Color(0xFFFFB46E) to Color(0xFF994324),
    Color(0xFFE88955) to Color(0xFF47220F)
)

// Aksen ikon kategori bawaan (v1.9.12): satu rona per kategori, hanya
// untuk tint ikon kecil di chip — bukan warna teks. Dipilih cukup
// pekat terbaca di permukaan terang maupun navy gelap.
val CategoryAccentPR = Color(0xFFE05252)
val CategoryAccentSekolah = Color(0xFFB94318)
val CategoryAccentBisnis = Color(0xFF6C4BD8)
val CategoryAccentPlan = Color(0xFF1E8FD5)
val CategoryAccentRutinitas = Color(0xFF0E9F8A)
val CategoryAccentClient = Color(0xFF9B4DCA)
val CategoryAccentPribadi = Color(0xFFD64F8E)
val CategoryAccentKesehatan = Color(0xFF2FA84F)
val CategoryAccentIbadah = Color(0xFFB8860B)
val CategoryAccentBelanja = Color(0xFFE07B24)
val CategoryAccentLainnya = Color(0xFF876B59)
