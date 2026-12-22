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
 * Kadan motion language — v1.9.0: smoother, tetap ringan.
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
            dampingRatio = 0.8f,
            stiffness = Spring.StiffnessMediumLow
        ),
        initialOffsetY = { -it / 3 }
    ) + fadeIn(animationSpec = tween(durationMillis = 300))

fun statEnterTransition(delayMillis: Int): EnterTransition =
    fadeIn(
        animationSpec = tween(durationMillis = 300, delayMillis = delayMillis)
    ) + slideInVertically(
        animationSpec = tween(durationMillis = 300, delayMillis = delayMillis),
        initialOffsetY = { it / 4 }
    )

/** Spring standar Kadan untuk placement/progress/press. */
fun <T> kadanSpring() = spring<T>(dampingRatio = 0.85f, stiffness = Spring.StiffnessMedium)

/**
 * Transisi antar tab: fade + slide horizontal searah urutan tab
 * (maju = masuk dari kanan), spring medium. Reduce-motion: fade 80ms.
 */
fun pageEnterTransition(forward: Boolean, reduceMotion: Boolean): EnterTransition =
    if (reduceMotion) {
        fadeIn(animationSpec = tween(durationMillis = 80))
    } else {
        fadeIn(animationSpec = tween(durationMillis = 220)) +
            slideInHorizontally(
                animationSpec = spring(dampingRatio = 0.9f, stiffness = Spring.StiffnessMedium),
                initialOffsetX = { if (forward) it / 6 else -it / 6 }
            )
    }

fun pageExitTransition(forward: Boolean, reduceMotion: Boolean): ExitTransition =
    if (reduceMotion) {
        fadeOut(animationSpec = tween(durationMillis = 80))
    } else {
        fadeOut(animationSpec = tween(durationMillis = 160)) +
            slideOutHorizontally(
                animationSpec = tween(durationMillis = 200),
                targetOffsetX = { if (forward) -it / 8 else it / 8 }
            )
    }

/** Layar overlay (Knote/Info device/Struktur data/Fokus): naik + fade. */
fun screenEnterTransition(reduceMotion: Boolean): EnterTransition =
    if (reduceMotion) {
        fadeIn(animationSpec = tween(durationMillis = 80))
    } else {
        fadeIn(animationSpec = tween(durationMillis = 200)) +
            slideInVertically(
                animationSpec = spring(dampingRatio = 0.9f, stiffness = Spring.StiffnessMedium),
                initialOffsetY = { it / 10 }
            )
    }

fun screenExitTransition(reduceMotion: Boolean): ExitTransition =
    if (reduceMotion) {
        fadeOut(animationSpec = tween(durationMillis = 80))
    } else {
        fadeOut(animationSpec = tween(durationMillis = 150)) +
            slideOutVertically(
                animationSpec = tween(durationMillis = 200),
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
    val scale by animateFloatAsState(
        targetValue = if (pressed && !reduceMotion) pressedScale else 1f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMedium),
        label = "pressScale"
    )
    return graphicsLayer(scaleX = scale, scaleY = scale)
}
