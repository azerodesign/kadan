package com.azerostudio.kadan.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import com.azerostudio.kadan.ui.theme.LocalAppearance

/** An opaque, clipped card with a contained corner light in the dark theme. */
@Composable
internal fun LuminousCard(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val colors = MaterialTheme.colorScheme

    val palette = LocalAppearance.current
    val base = colors.surface
    val dark = base.luminance() < 0.12f
    val accent = colors.primary
    Box(
        modifier.silverGlass(palette.mono,RoundedCornerShape(24.dp)).clip(RoundedCornerShape(24.dp)).drawWithCache {
            // Glow memakai ember dalam dari palet resmi. Sebelumnya
            // RoyalBlueDeep (#B34A1B) yang membuat sudut kartu kecokelatan.
            val glow = if (dark) Brush.radialGradient(
                colors = listOf(
                    accent.copy(alpha = 0.09f),
                    palette.AccentSoft.copy(alpha = 0.03f),
                    base.copy(alpha = 0f)
                ),
                center = Offset(size.width, size.height),
                radius = size.width.coerceAtLeast(1f) * 0.31f
            ) else null
            onDrawBehind {
                drawRect(base)
                if (glow != null) drawRect(glow)
            }
        },
        content = content
    )
}

/** A cached rim and narrow specular pass. No backdrop texture or blur. */
internal fun Modifier.silverGlass(enabled:Boolean, shape:androidx.compose.ui.graphics.Shape):Modifier {
    if(!enabled) return this
    val white=androidx.compose.ui.graphics.Color.White
    return clip(shape).border(1.dp, Brush.linearGradient(listOf(white.copy(.32f),white.copy(.075f),white.copy(.18f))),shape)
        .drawWithCache {
            val light=Brush.linearGradient(0f to white.copy(.095f), .25f to white.copy(.018f),
                .55f to white.copy(0f), 1f to white.copy(.025f),end=Offset(size.width*.42f,size.height))
            onDrawWithContent { drawContent();drawRect(light) }
        }
}
