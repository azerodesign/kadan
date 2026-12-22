package com.azerostudio.kadan.ui.theme

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer

/*
 * Kadan motion language — v1.9.0, dipendekkan v1.9.12 (feedback
 * lag di HyperOS): transisi 110-180ms, jarak slide lebih kecil,
 * spring lebih kaku/redam supaya cepat selesai, tetap ringan.
 *
 * Satu bahasa gerak di semua layar: spring M3 (damping 0.85, stiffness
 * medium) 200-350ms untuk perpindahan tab/screen, fade+slide kecil,
 * press-scale 0.97 di kartu/tombol, animateItem di list tugas, progress
 * yang menganimasi. Semua menghormati "Kurangi animasi" di Pengaturan
 * (ThemePreferences.reduceMotion): kalau aktif, transisi jadi fade
 * sangat singkat / tanpa gerak, press-scale dan pulse mati.
 *
 * Hero lama tetap: drop-in spring dari atas + fade.
 */
val HeroEnterTransition: EnterTransition =
    slideInVertically(
        animationSpec = spring(
            dampingRatio = 0.9f,
            stiffness = Spring.StiffnessMedium
        ),
        initialOffsetY = { -it / 6 }
    ) + fadeIn(animationSpec = tween(durationMillis = 180))

fun statEnterTransition(delayMillis: Int): EnterTransition =
    fadeIn(
        animationSpec = tween(durationMillis = 180, delayMillis = delayMillis / 2)
    ) + slideInVertically(
        animationSpec = tween(durationMillis = 180, delayMillis = delayMillis / 2),
        initialOffsetY = { it / 8 }
    )

/** Spring standar Kadan untuk placement/progress/press. */
fun <T> kadanSpring() = spring<T>(dampingRatio = 0.9f, stiffness = Spring.StiffnessMedium)

/**
 * Transisi antar tab: fade + slide horizontal searah urutan tab
 * (maju = masuk dari kanan), spring medium. Reduce-motion: fade 80ms.
 */
fun pageEnterTransition(forward: Boolean, reduceMotion: Boolean): EnterTransition =
    if (reduceMotion) {
        fadeIn(animationSpec = tween(durationMillis = 80))
    } else {
        fadeIn(animationSpec = tween(durationMillis = 140)) +
            slideInHorizontally(
                animationSpec = spring(dampingRatio = 0.9f, stiffness = Spring.StiffnessMedium),
                initialOffsetX = { if (forward) it / 10 else -it / 10 }
            )
    }

fun pageExitTransition(forward: Boolean, reduceMotion: Boolean): ExitTransition =
    if (reduceMotion) {
        fadeOut(animationSpec = tween(durationMillis = 80))
    } else {
        fadeOut(animationSpec = tween(durationMillis = 110)) +
            slideOutHorizontally(
                animationSpec = tween(durationMillis = 140),
                targetOffsetX = { if (forward) -it / 8 else it / 8 }
            )
    }

/** Layar overlay (Knote/Info device/Struktur data/Fokus): naik + fade. */
fun screenEnterTransition(reduceMotion: Boolean): EnterTransition =
    if (reduceMotion) {
        fadeIn(animationSpec = tween(durationMillis = 80))
    } else {
        fadeIn(animationSpec = tween(durationMillis = 140)) +
            slideInVertically(
                animationSpec = spring(dampingRatio = 0.9f, stiffness = Spring.StiffnessMedium),
                initialOffsetY = { it / 14 }
            )
    }

fun screenExitTransition(reduceMotion: Boolean): ExitTransition =
    if (reduceMotion) {
        fadeOut(animationSpec = tween(durationMillis = 80))
    } else {
        fadeOut(animationSpec = tween(durationMillis = 110)) +
            slideOutVertically(
                animationSpec = tween(durationMillis = 140),
                targetOffsetY = { it / 12 }
            )
    }

/**
 * Press-scale halus (0.97) mengikuti interaction source elemen yang
 * bisa ditekan. Mati total saat reduce-motion.
 */
@Composable
fun Modifier.pressScale(
    interactionSource: InteractionSource,
    reduceMotion: Boolean,
    pressedScale: Float = 0.97f
): Modifier {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale = animateFloatAsState(
        targetValue = if (pressed && !reduceMotion) pressedScale else 1f,
        animationSpec = spring(dampingRatio = 0.9f, stiffness = Spring.StiffnessMedium),
        label = "pressScale"
    )
    // Nilai animasi dibaca di fase layer (v2.0.4), bukan saat
    // komposisi: dulu tiap frame press-scale me-recompose elemen
    // pemanggilnya (kartu/tombol + isinya).
    return graphicsLayer {
        val value = scale.value
        scaleX = value
        scaleY = value
    }
}
