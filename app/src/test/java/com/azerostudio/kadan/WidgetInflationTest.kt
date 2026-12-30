package com.azerostudio.kadan

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.widget.ImageView
import android.view.ViewGroup
import java.io.File
import org.robolectric.annotation.GraphicsMode
import android.widget.FrameLayout
import android.widget.RemoteViews
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w360dp-h800dp-mdpi")
class WidgetInflationTest {
    @Test fun launcherCanInflateEveryRemoteLayout() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val host = FrameLayout(context)
        val layouts = listOf(
            R.layout.widget_actions,
            R.layout.widget_focus_timer,
            R.layout.widget_heatmap,
            R.layout.widget_kadan,
            R.layout.widget_knote,
            R.layout.widget_next,
            R.layout.widget_progress,
            R.layout.widget_streak,
            R.layout.widget_streak_cal_cell,
            R.layout.widget_streak_calendar,
            R.layout.widget_streak_cell,
            R.layout.widget_streak_dot,
            R.layout.widget_streak_row,
            R.layout.widget_streak_week,
            R.layout.widget_streak_week_row,
            R.layout.widget_today,
        )
        for (layout in layouts) {
            val view = RemoteViews(context.packageName, layout).apply(context, host)
            assertNotNull(context.resources.getResourceName(layout), view)
            if (layout == R.layout.widget_actions) {
                view.measure(View.MeasureSpec.makeMeasureSpec(320, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(160, View.MeasureSpec.EXACTLY))
                view.layout(0, 0, 320, 160)
                val actions = listOf(R.id.wact_task, R.id.wact_note, R.id.wact_focus)
                    .map { view.findViewById<ViewGroup>(it) }
                actions.zipWithNext().forEach { (left, right) ->
                    org.junit.Assert.assertEquals(8, right.left - left.right)
                }
                for (action in actions) {
                    val icon = action.getChildAt(0) as ImageView
                    assertNotNull(icon.imageTintList)
                    org.junit.Assert.assertTrue(action.width >= 48 && action.height >= 48)
                }
                val bitmap = Bitmap.createBitmap(320, 160, Bitmap.Config.ARGB_8888)
                view.draw(Canvas(bitmap))
                val dir = File(System.getProperty("kadan.screenshots.dir") ?: "build/screenshots")
                dir.mkdirs()
                File(dir, "widget-actions.png").outputStream().use {
                    check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it))
                }
            }
        }
    }
}
