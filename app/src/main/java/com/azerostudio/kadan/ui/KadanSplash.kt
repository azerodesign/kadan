package com.azerostudio.kadan.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.azerostudio.kadan.R
import com.azerostudio.kadan.ui.theme.DashboardIce
import com.azerostudio.kadan.ui.theme.KadanFocusDarkBackground
import com.azerostudio.kadan.ui.theme.RoyalBluePale
import kotlinx.coroutines.delay

/*
 * Splash Kadan (v2.1.1) — lapisan Compose di atas splash sistem.
 *
 * Splash sistem (values-v31/themes.xml) sekarang charcoal Ember + kucing, bukan royal terang full-screen. Lapisan ini
 * melanjutkan momen yang sama begitu Compose siap: maskot tampil
 * dengan wordmark, tagline, dan aksen tipis. Transisi berlangsung sekitar 400ms.
 *
 * Tidak memperlambat startup: konten di bawahnya tetap
 * ter-compose + memuat data selama splash tampil, ketuk layar
 * langsung melewatinya, dan MainActivity tidak menampilkannya
 * saat dibuka dari notifikasi (capture/knote/fokus langsung
 * terbuka). "Kurangi animasi" aktif = tanpa scale/geser, splash
 * langsung hilang begitu preferensinya terbaca.
 */
@Composable
internal fun KadanSplash(reduceMotion: Boolean, onDone: () -> Unit) {
    var leaving by remember { mutableStateOf(false) }
    val enter = remember { Animatable(0f) }
    val exit = remember { Animatable(1f) }

    LaunchedEffect(reduceMotion) {
        if (reduceMotion) {
            onDone()
            return@LaunchedEffect
        }
        enter.animateTo(1f, tween(durationMillis = 150))
        delay(120)
        if (!leaving) {
            leaving = true
            exit.animateTo(0f, tween(durationMillis = 130))
            onDone()
        }
    }

    Box(
        modifier = Modifier.fillMaxSize()
            .background(KadanFocusDarkBackground)
            .graphicsLayer { alpha = exit.value }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { onDone() }
            .semantics { contentDescription = "Kadan, ketuk untuk melewati splash" },
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.padding(horizontal = 32.dp)
                .graphicsLayer {
                    val t = enter.value
                    alpha = t
                    val scale = 0.94f + 0.06f * t
                    scaleX = scale
                    scaleY = scale
                    translationY = (1f - t) * 18f
                }
        ) {
            Box(contentAlignment = Alignment.Center) {
                Box(
                    Modifier.size(148.dp).clip(CircleShape)
                        .background(RoyalBluePale.copy(alpha = 0.08f))
                        .border(
                            1.dp,
                            RoyalBluePale.copy(alpha = 0.28f),
                            CircleShape
                        )
                )
                Image(
                    painter = painterResource(R.drawable.kadan_mascot_primary),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(118.dp).clip(CircleShape)
                )
            }
            Text(
                "Kadan",
                style = MaterialTheme.typography.headlineLarge,
                fontSize = 34.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.5).sp,
                color = DashboardIce
            )
            Text(
                "Pengingat & Knote, ditemani kucingmu",
                style = MaterialTheme.typography.bodyMedium,
                color = RoyalBluePale
            )
            // Garis progres tipis: terisi seiring animasi masuk,
            // aksen hemat satu warna, tanpa glow.
            Box(
                Modifier.width(96.dp).height(3.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(RoyalBluePale.copy(alpha = 0.18f))
            ) {
                Box(
                    Modifier.fillMaxWidth(enter.value).height(3.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(RoyalBluePale)
                )
            }
        }
        Text(
            "AzeroStudio",
            style = MaterialTheme.typography.labelSmall,
            color = RoyalBluePale.copy(alpha = 0.55f),
            modifier = Modifier.align(Alignment.BottomCenter)
                .padding(bottom = 28.dp)
                .graphicsLayer { alpha = enter.value }
        )
    }
}
