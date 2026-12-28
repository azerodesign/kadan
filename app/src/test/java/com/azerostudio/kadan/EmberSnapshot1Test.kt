package com.azerostudio.kadan

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import com.azerostudio.kadan.ui.theme.DarkColorScheme
import com.azerostudio.kadan.ui.theme.EmberHeat
import com.azerostudio.kadan.ui.theme.EmberHeatArgb
import com.azerostudio.kadan.ui.theme.EmberTokens
import com.azerostudio.kadan.ui.theme.KadanFonts
import com.azerostudio.kadan.ui.theme.KadanIcons
import com.azerostudio.kadan.ui.theme.KadanReadingType
import com.azerostudio.kadan.ui.theme.KadanTypography
import com.azerostudio.kadan.ui.theme.KnoteAccents
import com.azerostudio.kadan.ui.theme.LightColorScheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Snapshot 1 Ember Polish: token warna/tipografi/ikon terpusat. */
class EmberSnapshot1Test {
    @Test fun emberDarkTokens() {
        assertEquals(Color(0xFF101014), EmberTokens.Background)
        assertEquals(Color(0xFF19191F), EmberTokens.Surface)
        assertEquals(Color(0xFF23232B), EmberTokens.Elevated)
        assertEquals(Color(0xFFFF7835), EmberTokens.Accent)
        assertEquals(Color(0xFFF5F5F7), EmberTokens.TextPrimary)
        assertEquals(Color(0xFFA1A1AA), EmberTokens.TextSecondary)
        assertEquals(EmberTokens.Background, DarkColorScheme.background)
        assertEquals(EmberTokens.Surface, DarkColorScheme.surface)
        assertEquals(EmberTokens.Accent, DarkColorScheme.primary)
        // Container tidak brown tint lagi.
        assertEquals(EmberTokens.Elevated, DarkColorScheme.primaryContainer)
    }

    @Test fun emberAccentRoles() {
        // Tinta di atas oranye harus gelap: putih hanya 2,4:1 di #FF7835.
        assertEquals(Color(0xFF2A1508), EmberTokens.OnAccent)
        assertEquals(EmberTokens.OnAccent, DarkColorScheme.onPrimary)
        assertEquals(Color(0xFFE85D1F), EmberTokens.AccentPressed)
        assertEquals(Color(0xFFC34B18), EmberTokens.AccentDeep)
        assertEquals(Color(0xFFFFA26B), EmberTokens.AccentSoft)
        // Secondary/tertiary gelap netral, bukan oranye isi kartu.
        assertEquals(EmberTokens.TextSecondary, DarkColorScheme.secondary)
        assertEquals(EmberTokens.TextPrimary, DarkColorScheme.onSecondaryContainer)
        assertEquals(EmberTokens.Elevated, DarkColorScheme.secondaryContainer)
        assertEquals(EmberTokens.Elevated, DarkColorScheme.tertiaryContainer)
        // Light mode dipertahankan apa adanya pada Tahap 3.
        assertEquals(Color(0xFFE85D1F), LightColorScheme.primary)
        assertEquals(Color(0xFFFFFFFF), LightColorScheme.onPrimary)
    }

    @Test fun emberRampsStayOnHue() {
        // Level 0 heatmap netral, level teratas aksen resmi, tidak ada cokelat.
        assertEquals(EmberTokens.Elevated, EmberHeat.first())
        assertEquals(EmberTokens.Accent, EmberHeat.last())
        assertEquals(EmberHeat.size, EmberHeatArgb.size)
        for (index in EmberHeat.indices) {
            assertEquals(EmberHeat[index].toArgb(), EmberHeatArgb[index])
        }
        // Pasangan dekoratif knote berakhir di ujung yang lolos AA.
        assertEquals(EmberTokens.Accent to EmberTokens.AccentPressed, KnoteAccents.first())
        for ((start, end) in KnoteAccents) {
            // Teks/ikon di atas gradient memakai tinta gelap, jadi kedua
            // ujung harus cukup terang (luminance >= 0,24 -> AA 4,5:1).
            assertTrue("${start.value.toString(16)} terlalu gelap", start.luminance() >= 0.24f)
            assertTrue("${end.value.toString(16)} terlalu gelap", end.luminance() >= 0.24f)
        }
    }
    @Test fun typographyFamilies() {
        assertEquals(KadanFonts.Fredoka, KadanTypography.headlineLarge.fontFamily)
        assertEquals(KadanFonts.Fredoka, KadanTypography.displayLarge.fontFamily)
        assertEquals(KadanFonts.Manrope, KadanTypography.bodyLarge.fontFamily)
        assertEquals(KadanFonts.Manrope, KadanTypography.titleMedium.fontFamily)
        assertEquals(KadanFonts.Manrope, KadanTypography.labelLarge.fontFamily)
        assertEquals(KadanFonts.Sentient, KadanReadingType.body.fontFamily)
        assertEquals(KadanFonts.Sentient, KadanReadingType.title.fontFamily)
    }
    @Test fun iconRegistryRegularSolid() {
        assertNotEquals(KadanIcons.Calendar.regular, KadanIcons.Calendar.solid)
        assertEquals(KadanIcons.Calendar.regular, KadanIcons.Calendar.forState(false))
        assertEquals(KadanIcons.Calendar.solid, KadanIcons.Calendar.forState(true))
        assertEquals(KadanIcons.Note.regular, KadanIcons.Note.forState(false))
        // Tanpa varian regular di FA Free: fallback solid konsisten.
        assertEquals(KadanIcons.Tasks.regular, KadanIcons.Tasks.solid)
    }
    @Test fun iconRegistryTahap2Lengkap() {
        // Semua konsep Tahap 2 terdaftar, resource valid, forState konsisten.
        val all = listOf(
            KadanIcons.Home, KadanIcons.Tasks, KadanIcons.Calendar, KadanIcons.Note,
            KadanIcons.Session, KadanIcons.Settings, KadanIcons.Search, KadanIcons.Bell,
            KadanIcons.Flame, KadanIcons.Check, KadanIcons.Plus, KadanIcons.Trash,
            KadanIcons.Edit, KadanIcons.Pin, KadanIcons.Flag, KadanIcons.Star,
            KadanIcons.Heart, KadanIcons.User, KadanIcons.ChevronRight,
            KadanIcons.ChevronDown, KadanIcons.ArrowLeft, KadanIcons.ArrowRight,
            KadanIcons.Close, KadanIcons.Eye, KadanIcons.Moon, KadanIcons.Sun,
            KadanIcons.Chart, KadanIcons.Trophy, KadanIcons.Snowflake,
            KadanIcons.Database, KadanIcons.Layers, KadanIcons.Text, KadanIcons.Timer,
            KadanIcons.Play, KadanIcons.Pause, KadanIcons.Send, KadanIcons.Chat,
            KadanIcons.More, KadanIcons.Info, KadanIcons.CircleCheck,
            KadanIcons.CalendarCheck, KadanIcons.Copy, KadanIcons.Share,
            KadanIcons.Download, KadanIcons.Image, KadanIcons.Camera, KadanIcons.Link,
            KadanIcons.Bold, KadanIcons.Italic, KadanIcons.ListUl, KadanIcons.ListOl,
            KadanIcons.Heading, KadanIcons.Strikethrough,
        )
        assertEquals(53, all.size)
        for (icon in all) {
            org.junit.Assert.assertTrue(icon.regular != 0 && icon.solid != 0)
            assertEquals(icon.regular, icon.forState(false))
            assertEquals(icon.solid, icon.forState(true))
        }
        // Navigasi: regular dan solid benar-benar beda glyph.
        assertNotEquals(KadanIcons.Home.regular, KadanIcons.Home.solid)
        assertNotEquals(KadanIcons.Session.regular, KadanIcons.Session.solid)
    }
}
