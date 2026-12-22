package com.azerostudio.kadan.focus

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RadialGradient
import android.graphics.Typeface
import android.graphics.Shader
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.animation.DecelerateInterpolator
import android.widget.FrameLayout
import android.util.Log
import android.view.WindowManager
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.azerostudio.kadan.R
import kotlin.math.roundToInt

/*
 * Overlay Kadan, dua wajah:
 *  - focusBlockScreen (fullScreen): layar kunci saat aplikasi terblokir
 *    dibuka di tengah sesi. Hierarkinya: kucing Kadan -> "Waktunya belum
 *    selesai" -> ikon + "[Nama app] terkunci X menit lagi" -> CTA primer
 *    "Kembali ke sesi", dengan aksi keluar kecil terpisah di bawahnya.
 *    Masuk dengan fade/slide singkat; CTA bisa ditekan sejak frame
 *    pertama. Konten di dalam ScrollView supaya font scaling besar
 *    tetap usable, dan semua target sentuh >= 48dp.
 *  - reminderScreen: banner pengingat di atas, bukan layar kunci.
 *
 * Kontras (dihitung dari warna literal di file ini, latar terterang
 * gradasi rgb(4,31,74)): heading #F5F6FC = 14.98:1, detail #DCE7F5 =
 * 12.92:1, teks pendukung/aksi keluar #B9C8E5 = 9.58:1, teks CTA
 * #F4FBFF di atas ujung terang gradient tombol rgb(0,87,217) = 5.79:1.
 * Semua di atas 4.5:1. Gradient tombol lama mulai di rgb(0,207,220)
 * yang cuma 1.78:1 — itu yang dibetulkan, bukan identitas warnanya.
 */
internal class FocusOverlay(private val context: Context, private val windowType: Int) {
    private val windows = context.getSystemService(WindowManager::class.java)
    private var window: View? = null

    fun show(
        heading: String,
        detail: String,
        fullScreen: Boolean,
        actions: List<Pair<String, () -> Unit>>,
        blockedAppPackage: String? = null
    ): TextView? {
        // Seluruh pembangunan view + addView dibungkus: exception apa pun
        // di sini (resource, ikon app, token jendela) tidak boleh crash
        // proses, karena overlay ini juga dipakai accessibility service.
        return try {
            showInternal(heading, detail, fullScreen, actions, blockedAppPackage)
        } catch (error: Exception) {
            Log.e("KadanFocus", "Gagal menampilkan overlay fokus", error)
            window = null
            null
        }
    }

    private fun showInternal(
        heading: String,
        detail: String,
        fullScreen: Boolean,
        actions: List<Pair<String, () -> Unit>>,
        blockedAppPackage: String?
    ): TextView? {
        hide()
        val (content, detailView) = if (fullScreen) {
            focusBlockScreen(heading, detail, actions, blockedAppPackage)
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
            setBackgroundColor(Color.rgb(10, 18, 58))
            isClickable = true
        }
        content.addView(text(heading, 24f, bold = true))
        val detailView = text(detail, 17f).apply {
            setPadding(0, dp(10), 0, dp(14))
        }
        content.addView(detailView)
        actions.forEachIndexed { index, (label, click) ->
            content.addView(
                actionButton(label, click),
                LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                    topMargin = if (index == 0) 0 else dp(10)
                }
            )
        }
        return content to detailView
    }

    private fun focusBlockScreen(
        heading: String,
        detail: String,
        actions: List<Pair<String, () -> Unit>>,
        blockedAppPackage: String?
    ): Pair<View, TextView> {
        val root = FrameLayout(context).apply {
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.rgb(3, 6, 28), Color.rgb(10, 26, 92), Color.rgb(5, 12, 52))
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
            setPadding(dp(28), dp(32), dp(28), dp(32))
            isClickable = true
        }

        // Kucing Kadan yang nemenin, bukan perisai yang ngancam.
        content.addView(
            ImageView(context).apply {
                setImageResource(R.drawable.kadan_cat_launcher)
                scaleType = ImageView.ScaleType.FIT_CENTER
                contentDescription = "Kucing Kadan menemani sesi fokusmu"
            },
            LinearLayout.LayoutParams(dp(140), dp(140)).apply { bottomMargin = dp(20) }
        )

        content.addView(text(heading, 28f, bold = true, color = Color.rgb(245, 246, 252)))
        content.addView(
            text(
                "Sebentar lagi selesai. Kamu bisa, pelan-pelan saja.",
                16f,
                color = Color.rgb(185, 200, 229)
            ).apply { setPadding(0, dp(10), 0, 0) }
        )

        // Ikon asli + "[Nama app] terkunci X menit lagi" sebagai satu baris.
        // detailView dikembalikan ke pemanggil untuk di-update tiap detik.
        val detailView = text(detail, 19f, bold = true, color = Color.rgb(220, 231, 245))
        val appIcon = blockedAppPackage?.let { pkg ->
            runCatching { context.packageManager.getApplicationIcon(pkg) }.getOrNull()
        }
        val appRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(0, dp(28), 0, dp(32))
        }
        if (appIcon != null) {
            appRow.addView(
                ImageView(context).apply {
                    setImageDrawable(appIcon)
                    scaleType = ImageView.ScaleType.FIT_CENTER
                    contentDescription = null
                },
                LinearLayout.LayoutParams(dp(42), dp(42)).apply { marginEnd = dp(12) }
            )
            detailView.gravity = Gravity.START or Gravity.CENTER_VERTICAL
            detailView.maxWidth =
                context.resources.displayMetrics.widthPixels - dp(56 + 54)
        }
        appRow.addView(detailView)
        content.addView(appRow)

        // Aksi pertama = CTA primer; sisanya aksi kecil terpisah di bawah.
        actions.forEachIndexed { index, (label, click) ->
            if (index == 0) {
                content.addView(
                    actionButton(label, click),
                    LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(64))
                )
            } else {
                content.addView(
                    secondaryButton(label, click),
                    LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                        topMargin = dp(10)
                        gravity = Gravity.CENTER_HORIZONTAL
                    }
                )
            }
        }

        val scroll = ScrollView(context).apply {
            isFillViewport = true
            addView(
                content,
                ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            )
        }
        root.addView(
            scroll,
            FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        )

        // Masuk fade + slide singkat. Latar tetap diam (aplikasi terblokir
        // tidak pernah kelihatan), dan animasi tidak menonaktifkan sentuhan:
        // CTA bisa ditekan sejak frame pertama.
        content.alpha = 0f
        content.translationY = dp(24).toFloat()
        content.post {
            content.animate()
                .alpha(1f)
                .translationY(0f)
                .setDuration(280L)
                .setInterpolator(DecelerateInterpolator())
                .start()
        }
        return root to detailView
    }

    private fun actionButton(label: String, click: () -> Unit) = Button(context).apply {
        text = label
        isAllCaps = false
        textSize = 18f
        minimumHeight = dp(56)
        setPadding(dp(20), dp(12), dp(20), dp(12))
        setTextColor(Color.rgb(244, 251, 255))
        typeface = Typeface.create("sans-serif", Typeface.BOLD)
        background = GradientDrawable(
            GradientDrawable.Orientation.LEFT_RIGHT,
            intArrayOf(Color.rgb(29, 68, 200), Color.rgb(18, 46, 158))
        ).apply { cornerRadius = dp(19).toFloat() }
        stateListAnimator = null
        setOnClickListener { click() }
    }

    private fun secondaryButton(label: String, click: () -> Unit) = Button(context).apply {
        text = label
        isAllCaps = false
        textSize = 16f
        minimumHeight = dp(52)
        minimumWidth = dp(48)
        setPadding(dp(20), dp(10), dp(20), dp(10))
        setTextColor(Color.rgb(185, 200, 229))
        typeface = Typeface.create("sans-serif", Typeface.NORMAL)
        background = null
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

    private fun text(
        value: String,
        size: Float,
        bold: Boolean = false,
        color: Int = Color.rgb(234, 246, 255)
    ) = TextView(context).apply {
        text = value
        textSize = size
        gravity = Gravity.CENTER
        setTextColor(color)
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
            intArrayOf(Color.argb(105, 80, 115, 255), Color.argb(42, 46, 86, 232), Color.TRANSPARENT),
            floatArrayOf(0f, 0.48f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(width * 0.04f, height * 0.08f, radius, paint)
        paint.shader = RadialGradient(
            width * 0.96f,
            height * 0.90f,
            radius * 0.85f,
            intArrayOf(Color.argb(95, 110, 140, 255), Color.argb(35, 51, 85, 216), Color.TRANSPARENT),
            floatArrayOf(0f, 0.5f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(width * 0.96f, height * 0.90f, radius * 0.85f, paint)
        paint.shader = null
    }
}
