package com.azerostudio.kadan

import com.azerostudio.kadan.experience.*
import com.azerostudio.kadan.ui.theme.ThemeMode
import org.junit.Assert.*
import org.junit.Test

class ExperienceKitTest {
    @Test fun resolveCompatibleLicensedVariantOrStop() {
        val first = Art("asset", 1, AssetKind.POSE, 1, "default",
            setOf(ThemeMode.DARK), "test only", "other")
        val next = first.copy(version = 2, resource = 2)
        val alternate = first.copy(id = "other", resource = 3,
            themes = setOf(ThemeMode.LIGHT), fallback = "asset")
        val registry = Registry(listOf(first, next, alternate))
        assertEquals(next, registry.resolve("asset", "missing", ThemeMode.DARK))
        assertEquals(alternate, registry.resolve("asset", "default", ThemeMode.LIGHT))
        assertNull(registry.resolve("asset", "default", ThemeMode.MONOCHROME))
        assertNull(registry.resolve("absent", "default", ThemeMode.DARK))
        assertThrows(IllegalArgumentException::class.java) { first.copy(license = "") }
    }

    @Test fun reducedMotionHasNoTransformAtAnyPhase() {
        for (cue in Cue.entries) for (step in 0..100) {
            val phase = step / 100f
            assertEquals(Pose(), pose(cue, phase, true))
            val frame = pose(cue, phase, false)
            assertTrue(frame.scale in 1f..1.1f)
            assertTrue(frame.eye in 0f..1.001f)
            assertTrue(frame.offset in -6f..0.001f)
        }
        assertEquals(0f, pillSpring.getInterpolation(0f), 0.0001f)
        assertEquals(1f, pillSpring.getInterpolation(1f), 0.0001f)
    }
}
