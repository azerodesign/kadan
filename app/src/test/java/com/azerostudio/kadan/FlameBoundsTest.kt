package com.azerostudio.kadan

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Rect
import androidx.test.core.app.ApplicationProvider
import com.airbnb.lottie.LottieCompositionFactory
import com.airbnb.lottie.LottieDrawable
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "mdpi")
class FlameBoundsTest {
    @Test
    fun measureAnimationEnvelope() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        for (id in listOf(R.raw.lottie_flame, R.raw.lottie_flame_inactive)) {
            val composition = requireNotNull(LottieCompositionFactory.fromRawResSync(context, id).value)
            val side = composition.bounds.width()
            val bitmap = Bitmap.createBitmap(side, side, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            val drawable = LottieDrawable().apply {
                setComposition(composition)
                setBounds(0, 0, side, side)
            }
            val pixels = IntArray(side * side)
            val envelope = Rect()
            val heights = mutableListOf<Int>()
            val frames = kotlin.math.ceil(composition.durationFrames).toInt()
            // Sample between source frames too. Include the reduced-motion pose.
            for (step in 0..frames * 2 + 1) {
                drawable.progress = if (step > frames * 2) .42f else step / (frames * 2f)
                bitmap.eraseColor(0)
                drawable.draw(canvas)
                bitmap.getPixels(pixels, 0, side, 0, 0, side, side)
                var left = side
                var top = side
                var right = 0
                var bottom = 0
                for (i in pixels.indices) {
                    if (pixels[i] ushr 24 < 12) continue
                    left = minOf(left, i % side)
                    right = maxOf(right, i % side + 1)
                    top = minOf(top, i / side)
                    bottom = maxOf(bottom, i / side + 1)
                }
                val bounds = Rect(left, top, right, bottom)
                assertTrue("Empty frame $step", !bounds.isEmpty)
                envelope.union(bounds)
                heights.add(bounds.height())
                if (step > frames * 2) println("Pose $bounds")
            }
            println("Flame $side envelope $envelope heights $heights")
            bitmap.recycle()
        }
    }
}
