package com.azerostudio.kadan.focus

import com.azerostudio.kadan.ui.theme.*

import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RadialGradient
import android.graphics.Typeface
import androidx.compose.ui.graphics.toArgb
import com.azerostudio.kadan.ui.theme.EmberTokens
import android.graphics.Shader
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.os.Handler
import android.os.Looper
import android.view.animation.AccelerateDecelerateInterpolator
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
    private var ownsBlock: Boolean = false
    private var ownBlockPackage: String? = null
    private var detailView: TextView? = null
    private var shownAtMillis: Long = 0L
    private var ringView: FocusRingView? = null
    private var countdownView: TextView? = null
    // Ikon app terkunci di-cache per paket: getApplicationIcon itu
    // IPC + decode, dan dulu jalan di main thread tepat saat layar
    // kunci harus naik secepatnya (menunda frame pertama overlay).
    private val iconCache = mutableMapOf<String, Drawable?>()

    /** True kalau jendela overlay ini benar-benar masih menempel. */
    fun isAttached(): Boolean = window?.isAttachedToWindow == true

    /**
     * True kalau overlay ini sudah punya jendela (sudah addView),
     * walau belum attach ke window manager. INI penjaga "sudah
     * tampil" yang benar: jendela yang baru ditambahkan belum
     * isAttachedToWindow sampai frame berikutnya, dan event
     * aksesibilitas beruntun di celah itu dulu membangun ulang
     * seluruh layar kunci tiap event (hide+show+animasi dari alpha
     * 0) — kedip/glitch, UI tidak pernah stabil tampil.
     */
    fun hasWindow(): Boolean = window != null

    /**
     * Jendela ada tapi tidak attach lebih dari 1,5 detik = sistem
     * sudah mencabutnya (OEM/token basi). Penanda "sedang tampil"
     * tidak boleh dipercaya selamanya; pemanggil harus membangun
     * ulang. Di bawah 1,5 detik belum-attach adalah normal.
     */
    fun isWindowStale(): Boolean =
        window != null && window?.isAttachedToWindow != true &&
            System.currentTimeMillis() - shownAtMillis > 1_500L

    /** Update countdown detik + progress ring tanpa membangun ulang overlay. */
    fun updateCountdown(remainingSeconds: Int, totalSeconds: Int) {
        countdownView?.text = countdownLabel(remainingSeconds)
        ringView?.setProgress(
            if (totalSeconds > 0) {
                1f - remainingSeconds.toFloat() / totalSeconds.toFloat()
            } else 0f
        )
    }

    fun show(
        heading: String,
        detail: String,
        fullScreen: Boolean,
        actions: List<Pair<String, () -> Unit>>,
        blockedAppPackage: String? = null,
        remainingSeconds: Int = 0,
        totalSeconds: Int = 0,
        blockedAttempts: Int = 0
    ): TextView? {
        // Idempoten untuk layar kunci yang sama: panggilan beruntun
        // (event aksesibilitas + polling + penjaga cadangan) tidak
        // boleh membongkar-pasang jendela yang sudah naik.
        if (fullScreen && blockedAppPackage != null && window != null &&
            ownBlockPackage == blockedAppPackage && !isWindowStale()
        ) return detailView
        // Seluruh pembangunan view + addView dibungkus: exception apa pun
        // di sini (resource, ikon app, token jendela) tidak boleh crash
        // proses, karena overlay ini juga dipakai accessibility service.
        return try {
            showInternal(heading, detail, fullScreen, actions, blockedAppPackage, remainingSeconds, totalSeconds, blockedAttempts)
        } catch (error: Exception) {
            Log.e("KadanFocus", "Gagal menampilkan overlay fokus", error)
            window = null
            detailView = null
            if (ownsBlock && showingPackage == ownBlockPackage) showingPackage = null
            ownsBlock = false
            ownBlockPackage = null
            null
        }
    }

    private fun showInternal(
        heading: String,
        detail: String,
        fullScreen: Boolean,
        actions: List<Pair<String, () -> Unit>>,
        blockedAppPackage: String?,
        remainingSeconds: Int = 0,
        totalSeconds: Int = 0,
        blockedAttempts: Int = 0
    ): TextView? {
        hide()
        val (content, detailView) = if (fullScreen) {
            focusBlockScreen(heading, detail, actions, blockedAppPackage, remainingSeconds, totalSeconds, blockedAttempts)
        } else {
            reminderScreen(heading, detail, actions)
        }

        val match = WindowManager.LayoutParams.MATCH_PARENT
        val wrap = WindowManager.LayoutParams.WRAP_CONTENT
        val params = WindowManager.LayoutParams(
            match,
            if (fullScreen) match else wrap,
            windowType,
            // Layar kunci HARUS focusable: kalau tidak, back gesture/key
            // lolos ke aplikasi terkunci di belakang overlay (celah
            // bypass). Banner pengingat tetap tidak focusable.
            if (fullScreen) {
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
            } else {
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
            },
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = if (fullScreen) Gravity.CENTER else Gravity.TOP
            title = "Kadan"
        }
        try {
            windows.addView(content, params)
            window = content
            shownAtMillis = System.currentTimeMillis()
            this.detailView = detailView
            if (fullScreen && blockedAppPackage != null) {
                ownsBlock = true
                ownBlockPackage = blockedAppPackage
                showingPackage = blockedAppPackage
                content.requestFocus()
            }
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
            setBackgroundColor(context.appearance().Background.toArgb())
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
        blockedAppPackage: String?,
        remainingSeconds: Int = 0,
        totalSeconds: Int = 0,
        blockedAttempts: Int = 0
    ): Pair<View, TextView> {
        val root = FrameLayout(context).apply {
            // Telan back/menu: satu-satunya jalan keluar adalah tombol
            // di layar ini. (Home/recents ditangani service: overlay
            // tetap naik di atasnya.)
            isFocusable = true
            isFocusableInTouchMode = true
            setOnKeyListener { _, keyCode, _ ->
                keyCode == KeyEvent.KEYCODE_BACK || keyCode == KeyEvent.KEYCODE_MENU
            }
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(context.appearance().Background.toArgb(), context.appearance().Background.toArgb(), context.appearance().Background.toArgb())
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
        // Bernapas pelan (scale 1.0 -> 1.045, 2,4 detik bolak-balik).
        val cat = ImageView(context).apply {
            // Bitmap 512px di-downsample ke ~256px dan di-cache
            // antar-overlay (v2.0.4): decode penuh di main thread
            // saat layar kunci naik menunda frame pertama, dan
            // animasi bernapas menggambar ulang tekstur 1 MB.
            val bitmap = catBitmap(context)
            if (context.appearance().mono) colorFilter = android.graphics.ColorMatrixColorFilter(android.graphics.ColorMatrix().apply { setSaturation(0f) })
            if (bitmap != null) setImageBitmap(bitmap)
            else setImageResource(R.drawable.kadan_pose_focus)
            scaleType = ImageView.ScaleType.FIT_CENTER
            contentDescription = "Kucing Kadan menemani sesi fokusmu"
            // Scale bernapas lewat hardware layer: transform GPU,
            // bukan redraw bitmap tiap frame.
            setLayerType(View.LAYER_TYPE_HARDWARE, null)
        }
        content.addView(
            cat,
            LinearLayout.LayoutParams(dp(76), dp(76)).apply { bottomMargin = dp(12) }
        )
        startBreathing(cat)

        content.addView(text(heading, 23f, bold = true, color = context.appearance().TextPrimary.toArgb()))
        // Teks motivasi berganti tiap ~8 detik dengan fade halus.
        val motivationView = text(
            MOTIVATIONS[0], 16f, color = context.appearance().TextSecondary.toArgb()
        ).apply {
            setPadding(dp(8), dp(10), dp(8), 0)
            minHeight = dp(44)
        }
        content.addView(motivationView)
        rotateMotivation(motivationView)

        // Progress ring sesi + countdown live per detik di tengahnya.
        val ring = FocusRingView(context).also { ringView = it }
        val countdown = text(
            countdownLabel(remainingSeconds), 41f, bold = true,
            color = context.appearance().TextPrimary.toArgb()
        ).apply {
            typeface = context.resources.getFont(R.font.fredoka_bold)
            setAutoSizeTextTypeUniformWithConfiguration(18, 41, 1, android.util.TypedValue.COMPLEX_UNIT_SP)
            maxLines = 1
        }.also { countdownView = it }
        val ringBox = FrameLayout(context)
        ringBox.addView(
            ring,
            FrameLayout.LayoutParams(dp(178), dp(178), Gravity.CENTER)
        )
        ringBox.addView(
            countdown,
            FrameLayout.LayoutParams(
                dp(142), dp(72), Gravity.CENTER
            )
        )
        content.addView(
            ringBox,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(18); gravity = Gravity.CENTER_HORIZONTAL }
        )
        updateCountdown(remainingSeconds, totalSeconds)
        if (blockedAttempts > 1) {
            content.addView(
                text(
                    "Percobaan membuka app terkunci ke-$blockedAttempts di sesi ini.",
                    13f, color = context.appearance().TextSecondary.toArgb()
                ).apply { setPadding(0, dp(8), 0, 0) }
            )
        }

        // Ikon asli + "[Nama app] terkunci X menit lagi" sebagai satu baris.
        // detailView dikembalikan ke pemanggil untuk di-update tiap detik.
        val detailView = text(detail, 15f, bold = true, color = context.appearance().TextPrimary.toArgb())
        val appIcon = blockedAppPackage?.let { pkg ->
            if (pkg in iconCache) iconCache[pkg]
            else runCatching { context.packageManager.getApplicationIcon(pkg) }
                .getOrNull().also { iconCache[pkg] = it }
        }
        // Kartu aplikasi terblokir: ikon + nama dalam panel tembus
        // pandang berbingkai, bukan baris teks melayang.
        val appRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(dp(14), dp(9), dp(14), dp(9))
            background = GradientDrawable().apply {
                cornerRadius = dp(20).toFloat()
                setColor(context.appearance().Surface.toArgb())
                setStroke(dp(1), context.appearance().Elevated.toArgb())
            }
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(20); bottomMargin = dp(24) }
        }
        if (appIcon != null) {
            appRow.addView(
                ImageView(context).apply {
                    setImageDrawable(appIcon)
                    scaleType = ImageView.ScaleType.FIT_CENTER
                    contentDescription = null
                },
                LinearLayout.LayoutParams(dp(32), dp(32)).apply { marginEnd = dp(12) }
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

        // Masuk slide singkat TANPA fade dari alpha 0 (v2.0.4):
        // dulu frame pertama cuma gradien kosong lalu konten
        // fade-in 280 ms — terbaca sebagai kedip/glitch, apalagi
        // barengan transisi app yang dibuka. Sekarang konten
        // terlihat penuh sejak frame pertama, cuma bergeser
        // 14dp -> 0 dalam 200 ms. CTA bisa ditekan sejak awal.
        content.translationY = dp(14).toFloat()
        content.post {
            content.animate()
                .translationY(0f)
                .setDuration(200L)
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
        setTextColor(context.appearance().OnAccent.toArgb())
        typeface = context.resources.getFont(R.font.manrope_bold)
        background = GradientDrawable(
            GradientDrawable.Orientation.LEFT_RIGHT,
            intArrayOf(context.appearance().Accent.toArgb(), context.appearance().AccentPressed.toArgb())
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
        setTextColor(context.appearance().TextSecondary.toArgb())
        typeface = context.resources.getFont(R.font.manrope_regular)
        background = null
        stateListAnimator = null
        setOnClickListener { click() }
    }

    fun hide() {
        ringView = null
        countdownView = null
        detailView = null
        val attached = window ?: run {
            // Tidak ada jendela, tapi penanda milik sendiri jangan
            // tertinggal (penanda basi = service lain mengira layar
            // kunci masih tampil dan tidak pernah menampilkannya).
            if (ownsBlock && showingPackage == ownBlockPackage) showingPackage = null
            ownsBlock = false
            ownBlockPackage = null
            return
        }
        window = null
        if (ownsBlock) {
            ownsBlock = false
            // Hanya hapus penanda kalau memang milik overlay ini;
            // jangan menghapus penanda layar kunci service lain.
            if (showingPackage == ownBlockPackage) showingPackage = null
            ownBlockPackage = null
        }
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
        color: Int = context.appearance().TextPrimary.toArgb()
    ) = TextView(context).apply {
        text = value
        textSize = size
        gravity = Gravity.CENTER
        setTextColor(color)
        typeface = context.resources.getFont(if (bold) R.font.manrope_bold else R.font.manrope_regular)
    }

    private fun startBreathing(cat: ImageView) {
        val scaleX = ObjectAnimator.ofFloat(cat, View.SCALE_X, 1f, 1.045f)
        val scaleY = ObjectAnimator.ofFloat(cat, View.SCALE_Y, 1f, 1.045f)
        listOf(scaleX, scaleY).forEach { animator ->
            animator.duration = 2400L
            animator.repeatCount = ValueAnimator.INFINITE
            animator.repeatMode = ValueAnimator.REVERSE
            animator.interpolator = AccelerateDecelerateInterpolator()
        }
        cat.addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(view: View) {
                scaleX.start(); scaleY.start()
            }
            override fun onViewDetachedFromWindow(view: View) {
                scaleX.cancel(); scaleY.cancel()
                cat.scaleX = 1f; cat.scaleY = 1f
            }
        })
    }

    private fun rotateMotivation(view: TextView) {
        val handler = Handler(Looper.getMainLooper())
        var index = 0
        val rotate = object : Runnable {
            override fun run() {
                if (!view.isAttachedToWindow) return
                index = (index + 1) % MOTIVATIONS.size
                view.animate().alpha(0f).setDuration(350L).withEndAction {
                    view.text = MOTIVATIONS[index]
                    view.animate().alpha(1f).setDuration(350L).start()
                }.start()
                handler.postDelayed(this, 8_000L)
            }
        }
        view.addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(v: View) {
                handler.postDelayed(rotate, 8_000L)
            }
            override fun onViewDetachedFromWindow(v: View) {
                handler.removeCallbacks(rotate)
                view.animate().cancel()
            }
        })
    }

    private fun dp(value: Int): Int = (value * context.resources.displayMetrics.density).roundToInt()

    companion object {
        /**
         * Paket yang layar kuncinya sedang tampil, dari service mana
         * pun (aksesibilitas atau penjaga cadangan). Mencegah dua
         * overlay bertumpuk; keduanya di proses + thread utama sama.
         */
        @Volatile
        var showingPackage: String? = null
            private set

        @Volatile
        private var cachedCatBitmap: Bitmap? = null

        /** Kucing overlay ter-downsample (~256px), decode sekali. */
        private fun catBitmap(context: Context): Bitmap? {
            cachedCatBitmap?.let { return it }
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeResource(
                context.resources, R.drawable.kadan_pose_focus, bounds
            )
            var sample = 1
            while (bounds.outWidth / sample > 256 || bounds.outHeight / sample > 256) {
                sample *= 2
            }
            val decoded = runCatching {
                BitmapFactory.decodeResource(
                    context.resources,
                    R.drawable.kadan_pose_focus,
                    BitmapFactory.Options().apply { inSampleSize = sample }
                )
            }.getOrNull()
            cachedCatBitmap = decoded
            return decoded
        }

        private val MOTIVATIONS = listOf(
            "Sebentar lagi selesai. Kamu bisa, pelan-pelan saja.",
            "Fokusmu lagi dijaga. Satu hal dulu, sampai tuntas.",
            "Napas dulu. Aplikasi itu bisa menunggu, tugasmu nggak.",
            "Sedikit lagi. Versi kamu yang selesai bakal berterima kasih.",
            "Kucingnya aja anteng nemenin. Kamu juga bisa."
        )
    }
}

private class FocusGlowView(context: Context) : View(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    // Shader dibuat sekali per ukuran (v2.0.4), bukan dua
    // RadialGradient baru tiap onDraw — overlay digambar ulang
    // tiap detik countdown + animasi bernapas.
    private var topShader: RadialGradient? = null
    private var bottomShader: RadialGradient? = null
    private var radius = 0f

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        radius = w * 0.54f
        topShader = RadialGradient(
            w * 0.04f,
            h * 0.08f,
            radius,
            intArrayOf(context.appearance().Accent.copy(alpha = 54 / 255f).toArgb(), context.appearance().Accent.copy(alpha = 20 / 255f).toArgb(), Color.TRANSPARENT),
            floatArrayOf(0f, 0.48f, 1f),
            Shader.TileMode.CLAMP
        )
        bottomShader = RadialGradient(
            w * 0.96f,
            h * 0.90f,
            radius * 0.85f,
            intArrayOf(context.appearance().Accent.copy(alpha = 18 / 255f).toArgb(), context.appearance().Accent.copy(alpha = 7 / 255f).toArgb(), Color.TRANSPARENT),
            floatArrayOf(0f, 0.5f, 1f),
            Shader.TileMode.CLAMP
        )
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        paint.shader = topShader
        canvas.drawCircle(width * 0.04f, height * 0.08f, radius, paint)
        paint.shader = bottomShader
        canvas.drawCircle(width * 0.96f, height * 0.90f, radius * 0.85f, paint)
        paint.shader = null
    }
}

/** Ring progress sesi fokus: busur Ember di atas track redup. */
private class FocusRingView(context: Context) : View(context) {
    private val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        color = context.appearance().Elevated.toArgb()
    }
    private val arcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        color = context.appearance().Accent.toArgb()
    }
    private var progress = 0f

    private var target = -1f
    private var motion: android.animation.ValueAnimator? = null
    fun setProgress(value: Float) {
        val end = value.coerceIn(0f, 1f)
        if (target == end) return
        motion?.cancel()
        target = end
        if (!isAttachedToWindow || !android.animation.ValueAnimator.areAnimatorsEnabled()) {
            progress = end
            invalidate()
            return
        }
        motion = android.animation.ValueAnimator.ofFloat(progress, end).apply {
            duration = 350
            addUpdateListener { progress = it.animatedValue as Float; invalidate() }
            start()
        }
    }
    override fun onDetachedFromWindow() {
        motion?.cancel()
        super.onDetachedFromWindow()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val stroke = width * 0.045f
        trackPaint.strokeWidth = stroke
        arcPaint.strokeWidth = stroke
        val inset = stroke / 2f + 2f
        canvas.drawArc(inset, inset, width - inset, height - inset, 0f, 360f, false, trackPaint)
        if (progress > 0f) {
            canvas.drawArc(inset, inset, width - inset, height - inset, -90f, 360f * progress, false, arcPaint)
        }
    }
}
