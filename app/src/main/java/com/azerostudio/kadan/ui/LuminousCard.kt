package com.azerostudio.kadan.ui

import androidx.compose.foundation.layout.Box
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
import com.azerostudio.kadan.ui.theme.RoyalBlueDeep

/** An opaque, clipped card with a contained corner light in the dark theme. */
@Composable
internal fun LuminousCard(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val base = colors.surface
    val dark = base.luminance() < 0.25f
    val accent = colors.primary
    Box(
        modifier.clip(RoundedCornerShape(24.dp)).drawWithCache {
            val glow = if (dark) Brush.radialGradient(
                colors = listOf(accent.copy(alpha = 0.25f), RoyalBlueDeep.copy(alpha = 0.12f), base.copy(alpha = 0f)),
                center = Offset(size.width, size.height),
                radius = size.width.coerceAtLeast(1f) * 0.72f
            ) else null
            onDrawBehind {
                drawRect(base)
                if (glow != null) drawRect(glow)
            }
        },
        content = content
    )
}
