package com.azerostudio.kadan.focus

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RadialGradient
import android.graphics.Typeface
import android.graphics.Shader
import android.graphics.Path
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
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
        val (content, detailView) = if (fullScreen) {
            focusBlockScreen(heading, detail, actions)
        } else {
            reminderScreen(heading, detail, actions)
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

    private fun reminderScreen(
        heading: String,
        detail: String,
        actions: List<Pair<String, () -> Unit>>
    ): Pair<View, TextView> {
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
            content.addView(actionButton(label, click))
        }
        return content to detailView
    }

    private fun focusBlockScreen(
        heading: String,
        detail: String,
        actions: List<Pair<String, () -> Unit>>
    ): Pair<View, TextView> {
        val root = FrameLayout(context).apply {
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.rgb(3, 13, 39), Color.rgb(4, 31, 74), Color.rgb(3, 16, 48))
            )
            isClickable = true
        }
        root.addView(
            FocusGlowView(context),
            FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        )

        val content = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(24), dp(28), dp(24), dp(28))
            isClickable = true
        }
        content.addView(
            FocusShieldIconView(context),
            LinearLayout.LayoutParams(dp(112), dp(132)).apply { bottomMargin = dp(28) }
        )
        content.addView(text(heading, 25f, bold = true))
        val detailView = text(detail, 21f, bold = true).apply {
            setPadding(0, dp(16), 0, dp(26))
        }
        content.addView(detailView)
        actions.forEachIndexed { index, (label, click) ->
            val button = actionButton(label, click)
            content.addView(
                button,
                LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(66)).apply {
                    topMargin = if (index == 0) 0 else dp(12)
                }
            )
        }
        root.addView(
            content,
            FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT, Gravity.CENTER)
        )
        return root to detailView
    }

    private fun actionButton(label: String, click: () -> Unit) = Button(context).apply {
        text = label
        isAllCaps = false
        textSize = 19f
        setTextColor(Color.rgb(244, 251, 255))
        typeface = Typeface.create("sans-serif", Typeface.BOLD)
        background = GradientDrawable(
            GradientDrawable.Orientation.LEFT_RIGHT,
            intArrayOf(Color.rgb(0, 207, 220), Color.rgb(0, 111, 222))
        ).apply { cornerRadius = dp(19).toFloat() }
        stateListAnimator = null
        setOnClickListener { click() }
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

private class FocusGlowView(context: Context) : View(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val radius = width * 0.54f
        paint.shader = RadialGradient(
            width * 0.04f,
            height * 0.08f,
            radius,
            intArrayOf(Color.argb(105, 0, 174, 224), Color.argb(42, 0, 97, 190), Color.TRANSPARENT),
            floatArrayOf(0f, 0.48f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(width * 0.04f, height * 0.08f, radius, paint)
        paint.shader = RadialGradient(
            width * 0.96f,
            height * 0.90f,
            radius * 0.85f,
            intArrayOf(Color.argb(95, 0, 188, 229), Color.argb(35, 0, 102, 201), Color.TRANSPARENT),
            floatArrayOf(0f, 0.5f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(width * 0.96f, height * 0.90f, radius * 0.85f, paint)
        paint.shader = null
    }
}

private class FocusShieldIconView(context: Context) : View(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    init {
        setLayerType(LAYER_TYPE_SOFTWARE, null)
        contentDescription = "Perisai fokus"
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val s = minOf(width / 100f, height / 130f)
        val ox = (width - 100f * s) / 2f
        val oy = (height - 130f * s) / 2f
        fun x(v: Float) = ox + v * s
        fun y(v: Float) = oy + v * s

        val shield = Path().apply {
            moveTo(x(50f), y(5f))
            lineTo(x(86f), y(18f))
            quadTo(x(94f), y(21f), x(92f), y(33f))
            lineTo(x(82f), y(75f))
            quadTo(x(76f), y(105f), x(50f), y(124f))
            quadTo(x(24f), y(105f), x(18f), y(75f))
            lineTo(x(8f), y(33f))
            quadTo(x(6f), y(21f), x(14f), y(18f))
            close()
        }
        paint.style = Paint.Style.FILL
        paint.color = Color.rgb(4, 16, 55)
        paint.setShadowLayer(12f * s, 0f, 8f * s, Color.argb(160, 0, 8, 28))
        canvas.drawPath(shield, paint)
        paint.clearShadowLayer()

        val face = Path().apply {
            moveTo(x(50f), y(13f))
            lineTo(x(82f), y(24f))
            lineTo(x(73f), y(72f))
            quadTo(x(68f), y(96f), x(50f), y(111f))
            quadTo(x(32f), y(96f), x(27f), y(72f))
            lineTo(x(18f), y(24f))
            close()
        }
        paint.shader = LinearGradient(0f, y(12f), 0f, y(112f), Color.rgb(27, 237, 248), Color.rgb(0, 103, 222), Shader.TileMode.CLAMP)
        canvas.drawPath(face, paint)
        paint.shader = null

        val bolt = Path().apply {
            moveTo(x(52f), y(35f))
            lineTo(x(37f), y(67f))
            lineTo(x(49f), y(68f))
            lineTo(x(43f), y(93f))
            lineTo(x(68f), y(62f))
            lineTo(x(55f), y(61f))
            lineTo(x(64f), y(37f))
            close()
        }
        paint.color = Color.rgb(2, 31, 95)
        paint.setShadowLayer(4f * s, 0f, 3f * s, Color.argb(180, 0, 10, 45))
        canvas.drawPath(bolt, paint)
        paint.clearShadowLayer()
        paint.shader = LinearGradient(x(44f), y(38f), x(65f), y(94f), Color.rgb(33, 244, 255), Color.rgb(0, 177, 239), Shader.TileMode.CLAMP)
        canvas.drawPath(bolt, paint)
        paint.shader = null

        val shine = Path().apply {
            moveTo(x(24f), y(30f))
            quadTo(x(36f), y(17f), x(47f), y(19f))
        }
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 4f * s
        paint.strokeCap = Paint.Cap.ROUND
        paint.color = Color.argb(230, 224, 255, 255)
        canvas.drawPath(shine, paint)
        paint.style = Paint.Style.FILL
    }
}
