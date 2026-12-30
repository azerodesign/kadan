package com.azerostudio.kadan.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.luminance
import androidx.compose.material3.MaterialTheme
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

// Union of nontransparent pixels over the timeline. Keep this pivot fixed:
// fitting individual frames would cancel the natural dip of the flame.
internal val activeFlameBounds = Rect(237f, 235f, 568f, 644f)
internal val inactiveFlameBounds = Rect(51f, 38f, 149f, 167f)

/** Offline Flame animation by Vladimir Gashenko, Lottie Simple License. */
@Composable
internal fun EmberFlame(
    tier: StreakFlameTier, inactive: Boolean, reduceMotion: Boolean,
    playing: Boolean = true, loop: Boolean = true, replay: Int = 0
) {
    val label = if (inactive) "Api tidak aktif" else "Api " + tier.label
    val source = if (inactive) R.raw.lottie_flame_inactive else R.raw.lottie_flame
    val composition by rememberLottieComposition(LottieCompositionSpec.RawRes(source))
    val height = if (inactive) 72.dp else 100.dp * tier.scale
    val bounds = if (inactive) inactiveFlameBounds else activeFlameBounds
    val sourceSide = if (inactive) 200f else 800f

    val palette = LocalAppearance.current
    val dark = MaterialTheme.colorScheme.surface.luminance() < .5f
    val paint = remember(tier, inactive, palette) {
        Paint().apply {
            if (palette.mono) colorFilter = com.azerostudio.kadan.ui.theme.silverFilter else if (!inactive) colorFilter = tier.flameFilter()
        }
    }
    Box(
        Modifier.size(136.dp).semantics { contentDescription = label }.drawWithCache {
            val glow = if (inactive) 0f else tier.glowAlpha * if (dark) .68f else .28f
            val brush = Brush.radialGradient(
                listOf(palette.AccentSoft.copy(alpha = glow),
                    palette.Accent.copy(alpha = glow * .65f),
                    palette.AccentDeep.copy(alpha = 0f)),
                radius = size.minDimension / 2f
            )
            onDrawBehind { if (glow > 0f) drawRect(brush) }
        },
        contentAlignment = Alignment.Center
    ) {
        if (composition == null) {
            Icon(painterResource(KadanIcons.Flame.solid), null, Modifier.size(height),
                tint = if (inactive) palette.TextSecondary else if (palette.mono) palette.Accent else tier.color)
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
                modifier = Modifier.size(136.dp).drawWithContent {
                    val units = height.toPx() / bounds.height
                    val zoom = units * sourceSide / size.minDimension
                    val canvas = drawContext.canvas
                    canvas.saveLayer(Rect(0f, 0f, size.width, size.height), paint)
                    canvas.translate(
                        center.x - bounds.center.x * units,
                        center.y - bounds.center.y * units
                    )
                    canvas.scale(zoom, zoom)
                    drawContent()
                    canvas.restore()
                }
            )
        }
    }
}

// Preserve luminance detail in the source gradients while moving from soft peach
// through amber and deep embers to a bright, nearly white Inferno core.
private fun StreakFlameTier.flameFilter(): ColorFilter {
    fun warm(redToGreen: Float, green: Float, greenToBlue: Float, blue: Float) =
        ColorFilter.colorMatrix(ColorMatrix(floatArrayOf(
            1f, 0f, 0f, 0f, 0f,
            redToGreen, green, 0f, 0f, 0f,
            0f, greenToBlue, blue, 0f, 0f,
            0f, 0f, 0f, 1f, 0f
        )))
    return when (this) {
        StreakFlameTier.SPARK -> warm(.20f, .84f, .48f, .75f)
        StreakFlameTier.LIT -> warm(.12f, 1.16f, .03f, .80f)
        StreakFlameTier.EMBER -> warm(0f, .99f, .03f, .85f)
        StreakFlameTier.BURNING -> warm(0f, .71f, 0f, .90f)
        StreakFlameTier.BLAZE -> warm(0f, .57f, .26f, 1.15f)
        StreakFlameTier.INFERNO -> warm(0f, 1.38f, .78f, 1f)
    }
}
