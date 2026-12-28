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

    /** Ujung gradient tombol/aksen; masih lolos kontras dengan OnAccent. */
    val AccentPressed = Color(0xFFE85D1F)

    /** Ember dalam untuk identitas/glow, bukan untuk teks kecil. */
    val AccentDeep = Color(0xFFC34B18)

    /** Rona aksen terang untuk label sekunder di atas charcoal. */
    val AccentSoft = Color(0xFFFFA26B)

    /**
     * Tinta di atas permukaan aksen. Putih di atas #FF7835 hanya 2,4:1,
     * jadi teks/ikon di dalam bidang oranye wajib memakai tinta gelap ini
     * (6,6:1 di atas Accent, 4,9:1 di atas AccentPressed).
     */
    val OnAccent = Color(0xFF2A1508)

    val TextPrimary = Color(0xFFF5F5F7)
    val TextSecondary = Color(0xFFA1A1AA)
    val Border = Color(0xFF2E2E36)

    // Semantik dari DESIGN.md, tidak dipakai sebagai dekorasi.
    val Success = Color(0xFF75C99A)
    val Danger = Color(0xFFF07878)
}

// Alias lama (nama dipertahankan untuk call site + prefs) yang sekarang
// menunjuk palet Ember resmi.
val RoyalBlue = EmberTokens.AccentPressed
val RoyalBlueBright = EmberTokens.Accent
val RoyalBlueDeep = EmberTokens.AccentDeep
val RoyalBluePale = EmberTokens.AccentSoft

val CyanFixedDim = Color(0xFFFF7835)
val KadanBlue = Color(0xFFFF7835)
val KadanFocusDarkBackground = Color(0xFF101014)

// Light mode tidak diubah Tahap 3: tetap netral hangat apa adanya.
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
    primary = EmberTokens.Accent,
    onPrimary = EmberTokens.OnAccent,
    primaryContainer = EmberTokens.Elevated,
    onPrimaryContainer = EmberTokens.TextPrimary,
    // Secondary/tertiary tetap netral: oranye hanya untuk penekanan,
    // bukan warna isi kartu biasa.
    secondary = EmberTokens.TextSecondary,
    onSecondary = EmberTokens.Background,
    secondaryContainer = EmberTokens.Elevated,
    onSecondaryContainer = EmberTokens.TextPrimary,
    tertiary = EmberTokens.TextSecondary,
    onTertiary = EmberTokens.Background,
    tertiaryContainer = EmberTokens.Elevated,
    onTertiaryContainer = EmberTokens.TextPrimary,
    error = Color(0xFFF2B8B5),
    onError = Color(0xFF601410),
    errorContainer = Color(0xFF8C1D18),
    onErrorContainer = Color(0xFFF9DEDC),
    background = EmberTokens.Background,
    surface = EmberTokens.Surface,
    surfaceVariant = EmberTokens.Elevated,
    onSurface = EmberTokens.TextPrimary,
    onSurfaceVariant = EmberTokens.TextSecondary,
    surfaceContainerLowest = Color(0xFF101014),
    surfaceContainerLow = Color(0xFF19191F),
    surfaceContainer = Color(0xFF23232B),
    surfaceContainerHigh = Color(0xFF2B2B33),
    surfaceContainerHighest = Color(0xFF34343E),
    outline = Color(0xFF9A9AA3),
    outlineVariant = EmberTokens.Border,
    inverseSurface = Color(0xFFF7F7F8),
    inverseOnSurface = Color(0xFF17171C),
    inversePrimary = EmberTokens.AccentPressed,
    surfaceTint = EmberTokens.Accent,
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
    background = EmberTokens.Background,
    panel = EmberTokens.Surface,
    ink = EmberTokens.TextPrimary,
    muted = EmberTokens.TextSecondary,
    divider = EmberTokens.Border,
    accent = EmberTokens.Accent,
    progressTrack = EmberTokens.Border
)

// Nama lama tetap ada untuk call site, tapi nilainya mengikuti palet
// resmi: aksen terang, ujung gradientnya aksen pressed (bukan cokelat),
// dan navigasi memakai elevated charcoal.
internal val DashboardOcean = EmberTokens.Accent
internal val DashboardDeepOcean = EmberTokens.AccentPressed
internal val DashboardNav = EmberTokens.Elevated
internal val DashboardNavInk = EmberTokens.OnAccent
internal val DashboardIce = EmberTokens.TextPrimary
internal val DashboardOceanButton = EmberTokens.Accent

// Decorative Ember accents for Knote cards.
// Dipilih deterministik dari #tag pertama / hash judul di NotesScreen,
// jadi knote yang sama selalu dapat warna yang sama. Dekoratif saja
// (strip gradient), tidak pernah jadi warna teks.
// Semua pasangan berhenti di #E85D1F atau lebih terang supaya tinta
// gelap (EmberTokens.OnAccent) selalu lolos AA di atas gradient-nya.
internal val KnoteAccents: List<Pair<Color, Color>> = listOf(
    EmberTokens.Accent to EmberTokens.AccentPressed,
    Color(0xFFFF8A4C) to Color(0xFFF06A2A),
    EmberTokens.AccentSoft to EmberTokens.AccentPressed,
    Color(0xFFF06A2A) to EmberTokens.AccentPressed,
    EmberTokens.AccentSoft to Color(0xFFFF8A4C),
    Color(0xFFFF9A5C) to EmberTokens.AccentPressed
)

/**
 * Heatmap streak: level 0 netral (tanpa oranye), lalu rona ember yang
 * naik terang. Hue dikunci ke aksen (#FF7835, LCh hue 50,9) dengan
 * chroma tinggi supaya tidak terbaca cokelat seperti ramp lama
 * #4A2A16/#7C3F14 yang chroma-nya cuma 23/43. Level terendah
 * sengaja dinaikkan ke L32 supaya satu tugas pun sudah terbaca oranye,
 * bukan cokelat.
 */
internal val EmberHeat: List<Color> = listOf(
    EmberTokens.Elevated,
    Color(0xFF853002),
    Color(0xFFAD3F01),
    Color(0xFFDD5509),
    EmberTokens.Accent
)

/** Versi ARGB untuk RemoteViews (widget) yang tidak bisa baca Compose. */
internal val EmberHeatArgb: IntArray = intArrayOf(
    0xFF23232B.toInt(),
    0xFF853002.toInt(),
    0xFFAD3F01.toInt(),
    0xFFDD5509.toInt(),
    0xFFFF7835.toInt()
)

/**
 * Tingkatan api streak (v3.2.3-snapshot.3).
 *
 * Api streak tumbuh seiring panjang streak: bukan angka karangan, tapi
 * ambang yang sama dengan milestone yang sudah ada di StreaksScreen
 * (7/14/30/60/100/365). Warna tetap hue-locked ember supaya tidak ada
 * lompatan hue (dulu heatmap sempat cokelat); yang berubah hanya
 * intensitas + skala, jadi terasa "memanas" bukan berubah tema.
 *
 * - Sparka   0-6    : satu percikan, netral
 * - Nyala    7-13   : ember muda, aksen standar
 * - Membara  14-29  : ember lebih pekat
 * - Membakar 30-59  : ember terang + cincin tipis
 * - Bara     60-99  : ember dalam + glow
 * - Inferno  100+   : aksen penuh + glow terkuat
 */
internal enum class StreakFlameTier(
    val label: String,
    val minDays: Int,
    val color: Color,
    val scale: Float,
    val glowAlpha: Float
) {
    SPARK("Percikan", 0, EmberTokens.TextSecondary, 0.88f, 0f),
    LIT("Nyala", 7, EmberTokens.AccentSoft, 0.96f, 0.10f),
    EMBER("Membara", 14, EmberTokens.Accent, 1.02f, 0.18f),
    BURNING("Membakar", 30, EmberTokens.AccentPressed, 1.08f, 0.26f),
    BLAZE("Bara", 60, EmberTokens.AccentDeep, 1.14f, 0.34f),
    INFERNO("Inferno", 100, EmberTokens.Accent, 1.20f, 0.44f);

    companion object {
        /** Tingkatan untuk streak hari ini. Selalu mengembalikan nilai. */
        fun forDays(days: Int): StreakFlameTier {
            var result = SPARK
            for (tier in entries) if (days >= tier.minDays) result = tier
            return result
        }

        /** Ambang berikutnya, atau null kalau sudah tingkatan tertinggi. */
        fun next(days: Int): StreakFlameTier? =
            entries.firstOrNull { it.minDays > days }
    }
}

/** Sel "freeze" sengaja sejuk, tapi ditahan agar tetap kalem. */
internal val EmberFrozen = Color(0xFF3B4553)

// Aksen ikon kategori bawaan (v1.9.12): satu rona per kategori, hanya
// untuk tint ikon kecil di chip — bukan warna teks. Dipilih cukup
// pekat terbaca di permukaan terang maupun charcoal gelap.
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
