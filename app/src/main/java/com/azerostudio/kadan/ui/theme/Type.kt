package com.azerostudio.kadan.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.azerostudio.kadan.R

/*
 * Typography tokens terpusat Kadan Ember (v3.2.3-snapshot.1).
 * Font lokal offline di res/font, lisensi di assets/licenses/:
 *  - Fredoka (Google Fonts, OFL): heading, angka besar, streak, timer.
 *  - Manrope (Fontshare, OFL): UI utama (menggantikan Inter/Jakarta).
 *  - Sentient (Fontshare, FFL): HANYA editor/reading Knote & journal.
 * Komponen tidak mendefinisikan FontFamily sendiri; pakai token di sini.
 * Ukuran sp supaya menghormati font scaling sistem.
 */
object KadanFonts {
    val Fredoka = FontFamily(
        Font(R.font.fredoka_regular, FontWeight.Normal),
        Font(R.font.fredoka_medium, FontWeight.Medium),
        Font(R.font.fredoka_semibold, FontWeight.SemiBold),
        Font(R.font.fredoka_bold, FontWeight.Bold),
        Font(R.font.fredoka_bold, FontWeight.ExtraBold)
    )
    val Manrope = FontFamily(
        Font(R.font.manrope_regular, FontWeight.Normal),
        Font(R.font.manrope_medium, FontWeight.Medium),
        Font(R.font.manrope_semibold, FontWeight.SemiBold),
        Font(R.font.manrope_bold, FontWeight.Bold),
        Font(R.font.manrope_extrabold, FontWeight.ExtraBold)
    )
    val Sentient = FontFamily(
        Font(R.font.sentient_regular, FontWeight.Normal),
        Font(R.font.sentient_medium, FontWeight.Medium),
        Font(R.font.sentient_bold, FontWeight.Bold),
        Font(R.font.sentient_bold, FontWeight.ExtraBold),
        Font(R.font.sentient_italic, FontWeight.Normal, FontStyle.Italic),
        Font(R.font.sentient_bold_italic, FontWeight.Bold, FontStyle.Italic)
    )
}

/** Gaya baca/tulis Knote & journal (Sentient saja, bukan UI umum). */
object KadanReadingType {
    val title = TextStyle(
        fontFamily = KadanFonts.Sentient, fontWeight = FontWeight.Bold,
        fontSize = 26.sp, lineHeight = 32.sp
    )
    val body = TextStyle(
        fontFamily = KadanFonts.Sentient, fontWeight = FontWeight.Normal,
        fontSize = 17.sp, lineHeight = 26.sp
    )
}

val KadanTypography = Typography(
    displayLarge = TextStyle(fontFamily = KadanFonts.Fredoka, fontWeight = FontWeight.Bold, fontSize = 44.sp, lineHeight = 48.sp, letterSpacing = (-0.5).sp),
    displayMedium = TextStyle(fontFamily = KadanFonts.Fredoka, fontWeight = FontWeight.Bold, fontSize = 36.sp, lineHeight = 40.sp, letterSpacing = (-0.5).sp),
    displaySmall = TextStyle(fontFamily = KadanFonts.Fredoka, fontWeight = FontWeight.SemiBold, fontSize = 30.sp, lineHeight = 36.sp),
    headlineLarge = TextStyle(fontFamily = KadanFonts.Fredoka, fontWeight = FontWeight.Bold, fontSize = 24.sp, lineHeight = 30.sp, letterSpacing = (-0.5).sp),
    headlineMedium = TextStyle(fontFamily = KadanFonts.Fredoka, fontWeight = FontWeight.SemiBold, fontSize = 19.sp, lineHeight = 24.sp, letterSpacing = (-0.25).sp),
    headlineSmall = TextStyle(fontFamily = KadanFonts.Fredoka, fontWeight = FontWeight.SemiBold, fontSize = 17.sp, lineHeight = 22.sp),
    titleLarge = TextStyle(fontFamily = KadanFonts.Manrope, fontWeight = FontWeight.SemiBold, fontSize = 17.sp, lineHeight = 22.sp),
    titleMedium = TextStyle(fontFamily = KadanFonts.Manrope, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, lineHeight = 20.sp, letterSpacing = 0.1.sp),
    titleSmall = TextStyle(fontFamily = KadanFonts.Manrope, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 19.sp),
    bodyLarge = TextStyle(fontFamily = KadanFonts.Manrope, fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 22.sp),
    bodyMedium = TextStyle(fontFamily = KadanFonts.Manrope, fontWeight = FontWeight.Normal, fontSize = 13.sp, lineHeight = 18.sp, letterSpacing = 0.25.sp),
    bodySmall = TextStyle(fontFamily = KadanFonts.Manrope, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.4.sp),
    labelLarge = TextStyle(fontFamily = KadanFonts.Manrope, fontWeight = FontWeight.Medium, fontSize = 13.sp, lineHeight = 18.sp, letterSpacing = 0.1.sp),
    labelMedium = TextStyle(fontFamily = KadanFonts.Manrope, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, lineHeight = 18.sp, letterSpacing = 0.25.sp),
    labelSmall = TextStyle(fontFamily = KadanFonts.Manrope, fontWeight = FontWeight.SemiBold, fontSize = 11.sp, lineHeight = 16.sp, letterSpacing = 1.2.sp)
)
