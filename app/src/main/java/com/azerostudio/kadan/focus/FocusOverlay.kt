package com.azerostudio.kadan.focus

import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import kotlin.math.roundToInt

internal class FocusOverlay(private val context: Context, private val windowType: Int) {
    private val windows = context.getSystemService(WindowManager::class.java)
    private var window: View? = null

    fun show(
        heading: String,
        detail: String,
        fullScreen: Boolean,
        actions: List<Pair<String, () -> Unit>>
    ): TextView? {
        hide()
        val content = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(24), dp(24), dp(24), dp(24))
            setBackgroundColor(Color.rgb(11, 38, 59))
            isClickable = true
        }
        content.addView(text(heading, 24f, bold = true))
        val detailView = text(detail, 17f).apply {
            setPadding(0, dp(10), 0, dp(14))
        }
        content.addView(detailView)
        actions.forEach { (label, click) ->
            val button = Button(context).apply {
                text = label
                isAllCaps = false
                setOnClickListener { click() }
            }
            content.addView(button)
        }

        val match = WindowManager.LayoutParams.MATCH_PARENT
        val wrap = WindowManager.LayoutParams.WRAP_CONTENT
        val params = WindowManager.LayoutParams(
            match,
            if (fullScreen) match else wrap,
            windowType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = if (fullScreen) Gravity.CENTER else Gravity.TOP
            title = "Kadan"
        }
        try {
            windows.addView(content, params)
            window = content
            return detailView
        } catch (_: WindowManager.BadTokenException) {
            return null
        } catch (_: SecurityException) {
            return null
        }
    }

    fun hide() {
        val attached = window ?: return
        window = null
        try {
            windows.removeViewImmediate(attached)
        } catch (_: IllegalArgumentException) {
            // The system already removed the window.
        }
    }

    private fun text(value: String, size: Float, bold: Boolean = false) =
        TextView(context).apply {
            text = value
            textSize = size
            gravity = Gravity.CENTER
            setTextColor(Color.rgb(234, 246, 255))
            if (bold) setTypeface(typeface, Typeface.BOLD)
        }

    private fun dp(value: Int): Int = (value * context.resources.displayMetrics.density).roundToInt()
}
