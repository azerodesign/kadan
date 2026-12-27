package com.azerostudio.kadan.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

// Kadan Ember semantic tokens. Existing logo and mascot assets remain unchanged.
val EmberBackground = Color(0xFF100E0D)
val EmberSurface = Color(0xFF191614)
val EmberSurfaceRaised = Color(0xFF24201D)
val EmberPrimary = Color(0xFFF47732)
val EmberDeep = Color(0xFFC34B18)
val EmberAmber = Color(0xFFFFB46E)
val EmberCore = Color(0xFFFFE0B8)
val EmberText = Color(0xFFFFF6EF)
val EmberTextSecondary = Color(0xFFBDB0A6)
val EmberBorder = Color(0xFF39312C)
val EmberSuccess = Color(0xFF75C99A)

/*
 * THE ONLY file in Kadan where literal colours may appear.
 *
 * Kadan v1.6.0 brand — Royal Blue elegant + navy malam.
 * Identitas lama (biru laut terang/cyan di atas navy) digeser ke biru
 * royal yang lebih dalam dan mewah, tanpa redesign: struktur layar,
 * bentuk, dan hierarki tetap, yang berubah hanya rona aksennya.
 *  - Royal Blue: inti #1D44C8 (terang) — biru royal pekat, teks putih
 *    di atasnya ±7:1. Di tema gelap aksennya #8FA9FF (royal pucat)
 *    supaya tetap terbaca di atas navy malam #03061C.
 *  - Gradient hero/tombol: #2E56E8 -> #122E9E (royal terang ke royal
 *    dalam), teks ice #EEF2FF tetap di atas 5:1 di kedua ujung.
 *  - Permukaan terang: putih kebiruan #F4F6FD; permukaan gelap: navy
 *    berlapis (#0A1030 -> #1F3790), tidak pernah hitam pekat di atas
 *    hitam pekat.
 *
 * Nama simbol lama (DashboardOcean, CyanFixedDim, ...) dipertahankan
 * supaya file lain tidak perlu diubah; nilainya yang jadi royal.
 *
 * Rule (Material 3): screens must never use a hex value or
 * Color.White/Black directly. They read roles only, e.g.
 * MaterialTheme.colorScheme.primary, .surfaceContainerLow,
 * .onSurfaceVariant, .errorContainer. That is what makes light/dark
 * switching work without touching every screen.
 *
 * Dynamic colour (Material You) is OFF by default in KadanTheme:
 * a reminder's due-time legibility and the royal brand matter more
 * than wallpaper matching.
 */
// Brand accent colours for gradients and ambient effects (royal blue).
val RoyalBlue = Color(0xFF1D44C8)
val RoyalBlueBright = Color(0xFF2E56E8)
val RoyalBlueDeep = Color(0xFF122E9E)
val RoyalBluePale = Color(0xFF8FA9FF)

// Legacy names, royal values (kept so callers do not break).
val CyanFixedDim = Color(0xFF5B7FFF)
val KadanBlue = Color(0xFF2E56E8)
val KadanFocusDarkBackground = Color(0xFF03061C)

val LightColorScheme = lightColorScheme(
    primary = Color(0xFF1D44C8),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFDCE5FF),
    onPrimaryContainer = Color(0xFF0A1E66),
    secondary = Color(0xFF3355D8),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFDCE5FF),
    onSecondaryContainer = Color(0xFF0A1E66),
    tertiary = Color(0xFF3A5BD9),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFE1E9FF),
    onTertiaryContainer = Color(0xFF122E7A),
    error = Color(0xFFB3261E),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFF9DEDC),
    onErrorContainer = Color(0xFF410E0B),
    background = Color(0xFFF4F6FD),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF050A2E),
    onSurfaceVariant = Color(0xFF3D4E82),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFEEF2FD),
    surfaceContainer = Color(0xFFE2E9FA),
    surfaceContainerHigh = Color(0xFFDCE5FF),
    surfaceContainerHighest = Color(0xFFCBD9F8),
    outline = Color(0xFF64749F),
    outlineVariant = Color(0xFFB9C8EC),
    inverseSurface = Color(0xFF0B1B4D),
    inverseOnSurface = Color(0xFFF4F6FD),
    inversePrimary = Color(0xFFA9BEFF),
    scrim = Color(0xFF000000)
)

val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF6B86FF),
    onPrimary = Color(0xFF0A1E66),
    primaryContainer = Color(0xFF1D3FA8),
    onPrimaryContainer = Color(0xFFDCE5FF),
    secondary = Color(0xFF8FA9FF),
    onSecondary = Color(0xFF0A1E66),
    secondaryContainer = Color(0xFF16295E),
    onSecondaryContainer = Color(0xFFDCE5FF),
    tertiary = Color(0xFFA9BEFF),
    onTertiary = Color(0xFF122E7A),
    tertiaryContainer = Color(0xFF1A3480),
    onTertiaryContainer = Color(0xFFE1E9FF),
    error = Color(0xFFF2B8B5),
    onError = Color(0xFF601410),
    errorContainer = Color(0xFF8C1D18),
    onErrorContainer = Color(0xFFF9DEDC),
    background = Color(0xFF03061C),
    surface = Color(0xFF0A1030),
    onSurface = Color(0xFFEEF2FF),
    onSurfaceVariant = Color(0xFFA9BCE8),
    surfaceContainerLowest = Color(0xFF03061C),
    surfaceContainerLow = Color(0xFF0D1742),
    surfaceContainer = Color(0xFF12205A),
    surfaceContainerHigh = Color(0xFF182B72),
    surfaceContainerHighest = Color(0xFF1F3790),
    outline = Color(0xFF8FA3D9),
    outlineVariant = Color(0xFF2A3C78),
    inverseSurface = Color(0xFFF4F6FD),
    inverseOnSurface = Color(0xFF050A2E),
    inversePrimary = Color(0xFF1D44C8),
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
    background = Color(0xFFE8EEFF),
    panel = Color(0xFFF7F9FF),
    ink = Color(0xFF0A1B52),
    muted = Color(0xFF45548C),
    divider = Color(0xFFCBD8F5),
    accent = Color(0xFF1D44C8),
    progressTrack = Color(0xFFC4D3FA)
)

internal val DarkDashboardColors = DashboardColors(
    background = Color(0xFF03061C),
    panel = Color(0xFF0D1742),
    ink = Color(0xFFEEF2FF),
    muted = Color(0xFFA9BCE8),
    divider = Color(0xFF2A3C78),
    accent = Color(0xFF8FA9FF),
    progressTrack = Color(0xFF1E3276)
)

// Gradient royal: ujung terang #2E56E8 (teks ice ±5,4:1) ke ujung
// dalam #122E9E (±9:1). Nama lama dipertahankan, nilai royal.
internal val DashboardOcean = Color(0xFF2E56E8)
internal val DashboardDeepOcean = Color(0xFF122E9E)
internal val DashboardNav = Color(0xFF050A2E)
internal val DashboardNavInk = Color(0xFF0A1E66)
internal val DashboardIce = Color(0xFFEEF2FF)
// Ujung terang gradient tombol utama: royal pekat #1D44C8, teks ice
// di atasnya ±6,8:1; ujung dalamnya DashboardDeepOcean lebih pekat lagi.
internal val DashboardOceanButton = Color(0xFF1D44C8)

// Aksen kartu Knote (v1.8.0): pasangan gradient keluarga royal blue.
// Dipilih deterministik dari #tag pertama / hash judul di NotesScreen,
// jadi knote yang sama selalu dapat warna yang sama. Dekoratif saja
// (strip gradient), tidak pernah jadi warna teks.
internal val KnoteAccents: List<Pair<Color, Color>> = listOf(
    RoyalBlueBright to RoyalBlueDeep,
    Color(0xFF5B7FFF) to Color(0xFF1D44C8),
    Color(0xFF7A5CFF) to Color(0xFF3A2EA8),
    Color(0xFF2E9BE6) to Color(0xFF1450B4),
    Color(0xFF8FA9FF) to Color(0xFF3355D8),
    Color(0xFF4A6CF7) to Color(0xFF122E7A)
)

// Aksen ikon kategori bawaan (v1.9.12): satu rona per kategori, hanya
// untuk tint ikon kecil di chip — bukan warna teks. Dipilih cukup
// pekat terbaca di permukaan terang maupun navy gelap.
val CategoryAccentPR = Color(0xFFE05252)
val CategoryAccentSekolah = Color(0xFF2E56E8)
val CategoryAccentBisnis = Color(0xFF6C4BD8)
val CategoryAccentPlan = Color(0xFF1E8FD5)
val CategoryAccentRutinitas = Color(0xFF0E9F8A)
val CategoryAccentClient = Color(0xFF9B4DCA)
val CategoryAccentPribadi = Color(0xFFD64F8E)
val CategoryAccentKesehatan = Color(0xFF2FA84F)
val CategoryAccentIbadah = Color(0xFFB8860B)
val CategoryAccentBelanja = Color(0xFFE07B24)
val CategoryAccentLainnya = Color(0xFF64749F)
