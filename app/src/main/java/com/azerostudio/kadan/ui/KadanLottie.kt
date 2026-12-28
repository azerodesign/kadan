package com.azerostudio.kadan.ui

import androidx.annotation.DrawableRes
import androidx.annotation.RawRes
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.LottieConstants
import com.airbnb.lottie.compose.animateLottieCompositionAsState
import com.airbnb.lottie.compose.rememberLottieComposition
import androidx.compose.ui.res.painterResource

/**
 * Lottie lokal v3.2.2: file JSON di res/raw (digambar khusus untuk
 * Kadan, lihat res/raw/lottie_license.txt), diputar lottie-compose
 * tanpa WebView/streaming. Berhenti saat [playing] false (halaman
 * tidak terlihat), reduced motion / komposisi gagal = ikon statis.
 */
@Composable
internal fun KadanLottie(
    @RawRes rawRes: Int,
    @DrawableRes fallbackIcon: Int,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    playing: Boolean = true,
    reduceMotion: Boolean = false,
    iterations: Int = LottieConstants.IterateForever
) {
    if (reduceMotion) {
        Icon(
            painterResource(fallbackIcon),
            contentDescription = contentDescription,
            tint = MaterialTheme.colorScheme.primary,
            modifier = modifier
        )
        return
    }
    val composition by rememberLottieComposition(LottieCompositionSpec.RawRes(rawRes))
    if (composition == null) {
        Icon(
            painterResource(fallbackIcon),
            contentDescription = contentDescription,
            tint = MaterialTheme.colorScheme.primary,
            modifier = modifier
        )
        return
    }
    val progress by animateLottieCompositionAsState(
        composition = composition,
        iterations = iterations,
        isPlaying = playing
    )
    LottieAnimation(
        composition = composition,
        progress = { progress },
        modifier = modifier
    )
}
