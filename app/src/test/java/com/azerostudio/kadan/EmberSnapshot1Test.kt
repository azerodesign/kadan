package com.azerostudio.kadan

import androidx.compose.ui.graphics.Color
import com.azerostudio.kadan.ui.theme.DarkColorScheme
import com.azerostudio.kadan.ui.theme.EmberTokens
import com.azerostudio.kadan.ui.theme.KadanFonts
import com.azerostudio.kadan.ui.theme.KadanIcons
import com.azerostudio.kadan.ui.theme.KadanReadingType
import com.azerostudio.kadan.ui.theme.KadanTypography
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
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
