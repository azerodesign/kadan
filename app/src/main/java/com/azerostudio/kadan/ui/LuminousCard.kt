package com.azerostudio.kadan.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.dp
import com.azerostudio.kadan.ui.theme.EmberAmber
import com.azerostudio.kadan.ui.theme.EmberBackground
import com.azerostudio.kadan.ui.theme.EmberDeep
import com.azerostudio.kadan.ui.theme.EmberSurface
import com.azerostudio.kadan.ui.theme.EmberSurfaceRaised

/** A clipped, contained light source for featured Ember surfaces. */
@Composable
fun LuminousCard(
    modifier: Modifier = Modifier,
    variant: LuminousVariant = LuminousVariant.Neutral,
    content: @Composable BoxScope.() -> Unit
) {
    val shape = RoundedCornerShape(24.dp)
    val base = if (variant == LuminousVariant.Neutral) EmberSurface else EmberSurfaceRaised
    val surfaceModifier = if (variant == LuminousVariant.Neutral) {
        modifier.clip(shape).background(base)
    } else {
        modifier.clip(shape).background(
            Brush.radialGradient(
                colors = listOf(
                    EmberAmber.copy(alpha = variant.hotspotAlpha),
                    EmberDeep.copy(alpha = variant.ambientAlpha),
                    base.copy(alpha = 0.96f),
                    EmberBackground
                ),
                radius = variant.radius
            )
        )
    }
    Box(modifier = surfaceModifier, content = content)
}

enum class LuminousVariant(
    val hotspotAlpha: Float = 0f,
    val ambientAlpha: Float = 0f,
    val radius: Float = 1f
) {
    Neutral,
    Ember(hotspotAlpha = 0.18f, ambientAlpha = 0.32f, radius = 720f),
    Active(hotspotAlpha = 0.28f, ambientAlpha = 0.42f, radius = 620f),
    Completed(hotspotAlpha = 0.14f, ambientAlpha = 0.18f, radius = 700f)
}
