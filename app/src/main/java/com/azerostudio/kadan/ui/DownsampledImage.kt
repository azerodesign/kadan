package com.azerostudio.kadan.ui

import android.graphics.BitmapFactory
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext

/*
 * Gambar raster bawaan (kucing/logo 512x512) yang ditampilkan
 * kecil (44-104dp). painterResource men-decode ukuran penuh:
 * bitmap 1 MB di-upload ke GPU dan di-scale tiap frame animasi
 * (pulse/napas), padahal kebutuhan tampilnya ~150-300px.
 * Di sini decode di-downsample mendekati ukuran tampil dan
 * hasilnya di-cache per resource, jadi decode hanya sekali
 * seumur proses dan teksturnya seperempat.
 */
private val downsampledCache = mutableMapOf<Int, ImageBitmap>()

@Composable
internal fun DownsampledImage(
    @DrawableRes resId: Int,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    targetPx: Int = 256,
    contentScale: ContentScale = ContentScale.Fit
) {
    val context = LocalContext.current
    val bitmap = remember(resId, targetPx) {
        synchronized(downsampledCache) {
            downsampledCache[resId] ?: run {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeResource(context.resources, resId, bounds)
                var sample = 1
                while (bounds.outWidth / sample > targetPx ||
                    bounds.outHeight / sample > targetPx
                ) {
                    sample *= 2
                }
                BitmapFactory.decodeResource(
                    context.resources,
                    resId,
                    BitmapFactory.Options().apply { inSampleSize = sample }
                )?.asImageBitmap()?.also { downsampledCache[resId] = it }
            }
        }
    }
    if (bitmap != null) {
        Image(
            bitmap = bitmap,
            colorFilter = com.azerostudio.kadan.ui.theme.LocalAppearance.current.artFilter,
            contentDescription = contentDescription,
            modifier = modifier,
            contentScale = contentScale
        )
    }
}
