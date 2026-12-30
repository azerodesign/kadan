package com.azerostudio.kadan

import com.azerostudio.kadan.widget.*
import com.azerostudio.kadan.ui.theme.*
import com.azerostudio.kadan.notifications.DynamicIslandService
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
            for (palette in listOf(lightAppearance, monoAppearance, darkAppearance)) {
                val themed = RemoteViews(context.packageName, layout)
                themed.applyPalette(palette)
                assertNotNull(themed.apply(context, host))
            }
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

    private fun capture(view: View, name: String, height: Int) {
        view.measure(View.MeasureSpec.makeMeasureSpec(320, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(height, if (height == 160) View.MeasureSpec.EXACTLY else View.MeasureSpec.AT_MOST))
        view.layout(0, 0, 320, view.measuredHeight)
        val bitmap = Bitmap.createBitmap(320, view.height, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bitmap))
        if ("MONOCHROME" in name) {
            for (y in 0 until bitmap.height) for (x in 0 until bitmap.width) {
                val pixel = bitmap.getPixel(x, y)
                if (android.graphics.Color.alpha(pixel) < 128) continue
                val r = android.graphics.Color.red(pixel)
                val g = android.graphics.Color.green(pixel)
                val b = android.graphics.Color.blue(pixel)
                check(maxOf(r,g,b) - minOf(r,g,b) <= 3) { "Unexpected color at $x,$y in $name" }
            }
        }
        val dir = File(System.getProperty("kadan.screenshots.dir") ?: "build/screenshots").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)) }
    }

    @Test fun compactWidgets() {
        val context=ApplicationProvider.getApplicationContext<Context>()
        for ((label,provider) in listOf("streak" to StreakWidgetProvider(),"today" to TodayTasksWidgetProvider())) {
            for (style in listOf("glow","pixel")) {
                context.appearancePrefs().edit().putString("style",style).apply()
                val views=kotlinx.coroutines.runBlocking(kotlinx.coroutines.Dispatchers.IO){provider.previewViews(context)}
                capture(views.apply(context,FrameLayout(context)),"$label-$style",160)
            }
        }
    }

    @Test fun nativeSurfacesFollowThemeAndOverride() {
        val controller = org.robolectric.Robolectric.buildService(DynamicIslandService::class.java).create()
        val context = controller.get()
        val prefs = context.appearancePrefs()
        for (mode in listOf(ThemeMode.DARK, ThemeMode.LIGHT, ThemeMode.MONOCHROME)) {
            prefs.edit().putString("appTheme", mode.name).remove("widgetTheme").apply()
            check(context.appearance() === context.appearance(true))
            val pill = context.createPill(0L, "Kadan", "Pengingat · Demo", true, false, false, false)
            capture(pill, "island-$mode", 260)
            pill.getChildAt(0).performClick()
            capture(pill, "island-toggle-$mode", 260)
            for (style in listOf("glow", "pixel")) {
                prefs.edit().putString("style", style).apply()
                val rv = RemoteViews(context.packageName, R.layout.widget_actions)
                rv.setArt(context, R.id.wact_cat, R.drawable.kadan_pose_waving)
                KadanWidgets.applyWidgetStyle(context, rv, R.id.wact_root)
                capture(rv.apply(context, FrameLayout(context)), "actions-$mode-$style", 160)
            }
            prefs.edit().putString("widgetTheme", "LIGHT").apply()
            check(context.appearance(true) === lightAppearance)
        }
        controller.destroy()
    }
}
