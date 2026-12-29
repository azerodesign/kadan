package com.azerostudio.kadan.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.airbnb.lottie.compose.*
import com.azerostudio.kadan.R
import com.azerostudio.kadan.ui.theme.*

/** Offline Flame animation by Vladimir Gashenko, Lottie Simple License. */
@Composable
internal fun EmberFlame(
    tier: StreakFlameTier, inactive: Boolean, reduceMotion: Boolean,
    playing: Boolean = true, loop: Boolean = true, replay: Int = 0
) {
    val label = if (inactive) "Api tidak aktif" else "Api " + tier.label
    val source = if (inactive) R.raw.lottie_flame_inactive else R.raw.lottie_flame
    val composition by rememberLottieComposition(LottieCompositionSpec.RawRes(source))
    val paint = remember(tier, inactive) {
        val index = tier.ordinal
        val green = listOf(1.06f, 1.20f, .94f, .76f, .64f, 1.08f)[index]
        val blue = listOf(.37f, .12f, .03f, .08f, .28f, .55f)[index]
        Paint().apply {
            if (!inactive) colorFilter = ColorFilter.colorMatrix(ColorMatrix(floatArrayOf(
                1f,0f,0f,0f,0f,
                0f,green,0f,0f,0f,
                0f,blue,1f,0f,0f,
                0f,0f,0f,1f,0f
            )))
        }
    }
    Box(Modifier.size(116.dp).semantics { contentDescription = label }, contentAlignment = Alignment.Center) {
        if (composition == null) {
            Icon(painterResource(KadanIcons.Flame.solid), null, Modifier.size(84.dp),
                tint = if (inactive) EmberTokens.TextSecondary else tier.color)
        } else key(tier, inactive, replay, loop) {
            val running = playing && !inactive && !reduceMotion
            val progress by animateLottieCompositionAsState(
                composition, isPlaying = running,
                iterations = if (loop) LottieConstants.IterateForever else 1,
                speed = 0.85f + tier.ordinal * .07f
            )
            LottieAnimation(
                composition = composition,
                progress = { if (running) progress else 0.42f },
                modifier = Modifier.size((96 + tier.ordinal * 4).dp).drawWithContent {
                    val canvas = drawContext.canvas
                    canvas.saveLayer(Rect(0f, 0f, size.width, size.height), paint)
                    drawContent()
                    canvas.restore()
                }
            )
        }
    }
}
