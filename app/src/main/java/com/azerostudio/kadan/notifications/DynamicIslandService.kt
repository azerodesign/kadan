package com.azerostudio.kadan.notifications

import com.azerostudio.kadan.ui.theme.*

import androidx.compose.ui.graphics.toArgb
import com.azerostudio.kadan.ui.theme.EmberTokens
import com.azerostudio.kadan.focus.FocusSessions
import com.azerostudio.kadan.focus.focusActivityIntent
import com.azerostudio.kadan.focus.countdownLabel
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.azerostudio.kadan.MainActivity
import com.azerostudio.kadan.R
import com.azerostudio.kadan.data.Task

/*
 * Dynamic Island pill pengingat (v2.1.0).
 *
 * Saat pengingat mode Notifikasi bunyi dan izin "tampil di atas
 * aplikasi lain" aktif, pill melayang muncul di atas layar (gaya
 * Dynamic Island): kucing Kadan + judul tugas + jam, tombol
 * Selesai / Tunda 10 / tutup. Ketuk badan pill membuka Kadan.
 * Pill hilang sendiri sesudah 45 detik; notifikasi biasa tetap
 * ada sebagai cadangan, jadi tanpa izin overlay pun pengingat
 * tidak hilang — pill hanya lapisan tambahan.
 *
 * Mode teks & alarm suara tidak ditumpuk pill: keduanya sudah
 * layar penuh. Tombol Selesai/Tunda memakai jalur yang sama
 * dengan tombol notifikasi (ReminderActionReceiver), jadi
 * streak/auto-roll/widget ikut ter-update.
 */
internal enum class PillSample(val label:String,val title:String,val detail:String) {
    REMINDER("Pengingat","Preview pengingat Kadan","Demo sementara · tidak terkait task"),
    FOCUS("Fokus","Fokus","Demo sesi fokus"),
    TIMER("Timer","Timer","Demo hitung mundur"),
    DONE("Selesai","Tugas selesai","Demo konfirmasi"),
    UPDATE("Update","Pembaruan Kadan","Demo informasi versi baru"),
    NOTICE("Notifikasi","Notifikasi","Demo pesan singkat")
}

class DynamicIslandService : Service() {
    private var transition:android.animation.ValueAnimator?=null
    private var sample=PillSample.REMINDER
    private var collapse:Runnable?=null
    private val handler = Handler(Looper.getMainLooper())
    private var windowManager: WindowManager? = null
    private var pillView: View? = null
    private val dismiss = Runnable { stopSelf() }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP_DEMO) {
            if (activeDemo) stopSelf(startId)
            return START_NOT_STICKY
        }
        val taskId = intent?.getLongExtra(EXTRA_TASK_ID, -1L) ?: -1L
        val title = intent?.getStringExtra(EXTRA_TITLE).orEmpty()
        val detail = intent?.getStringExtra(EXTRA_DETAIL).orEmpty()
        val demo = intent?.getBooleanExtra(EXTRA_DEMO, false) == true
        val openUpdate = intent?.getBooleanExtra(EXTRA_OPEN_UPDATE, false) == true
        val focus = intent?.getBooleanExtra(EXTRA_FOCUS, false) == true
        if (activeOverlay) {
            return START_NOT_STICKY
        }

        sample=PillSample.entries.firstOrNull { it.name==intent?.getStringExtra("sample") } ?: PillSample.REMINDER
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL, "Pill pengingat Kadan",
                NotificationManager.IMPORTANCE_LOW
            )
        )
        val notice = NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_kadan)
            .setContentTitle(if (focus) "Sesi fokus" else if (openUpdate) "Pembaruan Kadan" else "Pengingat Kadan")
            .setContentText(title)
            .setOngoing(true)
            .build()
        startForeground(if (demo) DEMO_FOREGROUND_ID else FOREGROUND_ID, notice)

        if ((!demo && !focus && !openUpdate && taskId < 1L) || title.isBlank() || !Settings.canDrawOverlays(this)) {
            stopSelf(startId)
            return START_NOT_STICKY
        }
        if (!showPill(taskId, title, detail, demo, openUpdate, focus)) {
            stopSelf(startId)
            return START_NOT_STICKY
        }
        activeOverlay = true
        activeDemo = demo
        handler.removeCallbacks(dismiss)
        handler.postDelayed(dismiss, AUTO_DISMISS_MS)
        return START_NOT_STICKY
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    private fun showPill(
        taskId: Long, title: String, detail: String, demo: Boolean = false,
        openUpdate: Boolean = false, focus: Boolean = false
    ): Boolean {
        hidePill()
        val wm = getSystemService(WindowManager::class.java) ?: return false
        windowManager = wm

        val motion = android.animation.ValueAnimator.areAnimatorsEnabled() && !appearancePrefs().getBoolean("reduce", false)
        val pill = createPill(taskId, title, detail, demo, openUpdate, focus, motion)
        val (side,top) = if (android.os.Build.VERSION.SDK_INT >= 30) {
            val safe=wm.currentWindowMetrics.windowInsets.getInsetsIgnoringVisibility(
                android.view.WindowInsets.Type.displayCutout() or android.view.WindowInsets.Type.statusBars())
            maxOf(safe.left,safe.right) to safe.top
        } else 0 to 0
        val width = minOf(resources.displayMetrics.widthPixels - dp(24) - side*2, dp(336)).coerceAtLeast(1)
        val params = WindowManager.LayoutParams(
            width,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            // Stay inside system decor and never request cutout space.
            if (android.os.Build.VERSION.SDK_INT >= 28) {
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_NEVER
            }
            y = dp(if(android.os.Build.MANUFACTURER.equals("Xiaomi",true)) 22 else 8) + (top - dp(24)).coerceAtLeast(0)
        }
        return try {
            pill.alpha = if (motion) 0f else 1f
            pill.scaleX = 0.96f
            pill.scaleY = 0.96f
            wm.addView(pill, params)
            pillView = pill
            pill.animate().alpha(1f).scaleX(1f).scaleY(1f)
                .setInterpolator(com.azerostudio.kadan.experience.pillSpring).setDuration(if (motion) 240L else 0L).start()
            true
        } catch (_: Exception) {
            // Izin dicabut di tengah jalan / window ditolak sistem:
            // notifikasi biasa tetap jadi pengingatnya.
            pillView = null
            false
        }
    }

    internal fun createPill(
        taskId: Long, title: String, detail: String, demo: Boolean,
        openUpdate: Boolean, focus: Boolean, motion: Boolean
    ): LinearLayout {
        val pill = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(2), dp(6), dp(2))
            background = GradientDrawable().apply {
                cornerRadius = dp(26).toFloat()
                if(appearance().mono) {
                    colors=intArrayOf(0xff292929.toInt(),0xff111111.toInt(),0xff090909.toInt())
                    orientation=GradientDrawable.Orientation.TL_BR
                } else setColor(appearance().Background.toArgb())
                setStroke(dp(1), appearance().scheme.outlineVariant.toArgb())
            }
            elevation = dp(6).toFloat()
        }
        val header = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        pill.addView(header)
        header.addView(ImageView(this).apply {
            setImageResource(if (focus) R.drawable.kadan_pose_focus else R.drawable.kadan_pose_waving)
            scaleType = ImageView.ScaleType.FIT_CENTER
            if (appearance().mono) colorFilter = android.graphics.ColorMatrixColorFilter(android.graphics.ColorMatrix().apply { setSaturation(0f) })
        }, dp(34), dp(34))
        val heading = TextView(this).apply {
            text = title
            typeface = resources.getFont(R.font.manrope_bold)
            setTextColor(appearance().TextPrimary.toArgb())
            textSize = 15f
            maxLines = 1
            ellipsize = android.text.TextUtils.TruncateAt.END
            setPadding(dp(8), 0, 0, 0)
            gravity = Gravity.CENTER_VERTICAL
        }
        header.addView(heading, LinearLayout.LayoutParams(0, dp(48), 1f))
        header.addView(TextView(this).apply {
            text = "×"
            textSize = 22f
            gravity = Gravity.CENTER
            setTextColor(appearance().AccentSoft.toArgb())
            contentDescription = "Tutup"
            setOnClickListener { stopSelf() }
        }, dp(48), dp(48))
        val expanded = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            visibility = View.GONE
            setPadding(dp(6), 0, dp(12), dp(12))
        }
        pill.addView(expanded)
        expanded.addView(TextView(this).apply {
            text = detail
            maxLines = 3
            ellipsize = android.text.TextUtils.TruncateAt.END
            setTextColor(appearance().TextSecondary.toArgb())
            setPadding(0, 0, 0, dp(8))
        })
        val actions = LinearLayout(this).apply { gravity = Gravity.CENTER }
        expanded.addView(actions)
        if (!demo && !openUpdate && !focus) {
            actions.addView(actionButton("Selesai", true) {
                actions.isEnabled=false
                for(i in 0 until actions.childCount) actions.getChildAt(i).isEnabled=false
                sendAction(taskId, ReminderActionReceiver.ACTION_COMPLETE, object:android.os.ResultReceiver(handler) {
                    override fun onReceiveResult(code:Int,data:android.os.Bundle?) {
                        if(pillView!==pill) return
                        heading.text=if(code==1) "Tugas selesai" else "Buka Kadan untuk memeriksa tugas"
                        expanded.visibility=View.GONE
                        header.setOnClickListener(null)
                        handler.postDelayed(dismiss,1800)
                    }
                })
            })
            actions.addView(actionButton("Tunda 10 menit", false) {
                sendAction(taskId, ReminderActionReceiver.ACTION_SNOOZE_10)
                stopSelf()
            })
        } else {
            actions.addView(actionButton(if (focus) "Buka fokus" else if (openUpdate) "Lihat pembaruan" else "Tutup demo", true) {
                if (!demo) startActivity(if (focus) focusActivityIntent(this) else
                    Intent(this, MainActivity::class.java).putExtra(MainActivity.EXTRA_OPEN_UPDATES, true)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP))
                stopSelf()
            })
        }
        header.contentDescription = "$title · Perluas"
        var open=false
        var progress=0f
        val surface=pill.background as GradientDrawable
        fun paint(value:Float) {
            progress=value.coerceIn(0f,1f)
            expanded.alpha=((progress-.16f)/.84f).coerceIn(0f,1f)
            expanded.translationY=-dp(10)*(1-progress)
            surface.cornerRadius=dp(26)-dp(8)*progress
            val height=header.height+pill.paddingTop+pill.paddingBottom+(expanded.height*progress).toInt()
            if(pill.width>0 && height>0 && progress<1f)
                pill.clipBounds=android.graphics.Rect(0,0,pill.width,height)
            else pill.clipBounds=null
        }
        fun toggle(target:Boolean) {
            transition?.removeAllListeners()
            transition?.cancel()
            open=target
            header.contentDescription="$title · "+if(open)"Ciutkan" else "Perluas"
            collapse?.let { handler.removeCallbacks(it) }
            handler.removeCallbacks(dismiss)
            handler.postDelayed(dismiss,AUTO_DISMISS_MS)
            if(open) {
                expanded.visibility=View.VISIBLE
                collapse?.let { handler.postDelayed(it,12000) }
            }
            val end=if(open)1f else 0f
            fun finish() {
                paint(end)
                if(!open) expanded.visibility=View.GONE
                pill.clipBounds=null
            }
            if(!motion || !pill.isAttachedToWindow) { finish();return }
            paint(progress)
            transition=android.animation.ValueAnimator.ofFloat(progress,end).apply {
                interpolator=com.azerostudio.kadan.experience.pillSpring
                duration=if(open)300 else 230
                addUpdateListener { paint(it.animatedValue as Float) }
                addListener(object:android.animation.AnimatorListenerAdapter(){
                    override fun onAnimationEnd(animation:android.animation.Animator) { finish() }
                })
                start()
            }
        }
        collapse=Runnable { if(open)toggle(false) }
        header.setOnClickListener { toggle(!open) }
        if(demo && sample in listOf(PillSample.TIMER,PillSample.FOCUS)) {
            val end=android.os.SystemClock.elapsedRealtime()+30000L
            handler.post(object:Runnable {
                override fun run() {
                    val remain=(end-android.os.SystemClock.elapsedRealtime()).coerceAtLeast(0L)
                    heading.text="$title · 00:"+((remain+999)/1000).toString().padStart(2,'0')
                    if(remain>0)handler.postDelayed(this,1000)
                }
            })
        }
        if (focus) {
            handler.post(object : Runnable {
                override fun run() {
                    val session = FocusSessions.get(this@DynamicIslandService).session.value
                    if (session == null || session.secondsRemaining() <= 0) {
                        stopSelf()
                        return
                    }
                    heading.text = (if (session.isPaused) "Dijeda · " else "Fokus · ") + countdownLabel(session.secondsRemaining())
                    handler.postDelayed(this, 1000L)
                }
            })
        }
        return pill
    }

    private fun actionButton(
        label: String, filled: Boolean, onClick: () -> Unit
    ): TextView = TextView(this).apply {
        text = label
        setTextColor(if (filled) appearance().OnAccent.toArgb() else appearance().TextPrimary.toArgb())
        minHeight = dp(48)
        textSize = 13f
        typeface = resources.getFont(R.font.manrope_bold)
        gravity = Gravity.CENTER
        setPadding(dp(13), dp(9), dp(13), dp(9))
        background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(999).toFloat()
            if (filled) {
                setColor(appearance().Accent.toArgb())
            } else {
                setColor(appearance().Elevated.toArgb())

            }
        }
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { marginStart = dp(6) }
        isClickable = true
        setOnClickListener { onClick() }
    }

    private fun sendAction(taskId: Long, action: String, receipt:android.os.ResultReceiver?=null) {
        sendBroadcast(
            Intent(this, ReminderActionReceiver::class.java).apply {
                this.action = action
                if(receipt!=null) putExtra("completionReceipt",receipt)
                putExtra(NotificationHelper.EXTRA_TASK_ID, taskId)
            }
        )
    }

    private fun hidePill() {
        val view = pillView ?: return
        pillView = null
        transition?.removeAllListeners()
        transition?.cancel()
        transition=null
        collapse?.let { handler.removeCallbacks(it) }
        collapse=null
        view.animate().cancel()
        if(view is android.view.ViewGroup) android.transition.TransitionManager.endTransitions(view)
        try {
            windowManager?.removeView(view)
        } catch (_: Exception) {
            // Window sudah lepas oleh sistem.
        }
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        hidePill()
        activeOverlay = false
        activeDemo = false
        super.onDestroy()
    }

    companion object {
        private const val EXTRA_FOCUS = "focus_countdown"
        fun showFocus(context: Context) {
            if (activeOverlay || !Settings.canDrawOverlays(context)) return
            runCatching {
                ContextCompat.startForegroundService(context, Intent(context, DynamicIslandService::class.java)
                    .putExtra(EXTRA_FOCUS, true).putExtra(EXTRA_TITLE, "Fokus")
                    .putExtra(EXTRA_DETAIL, "Ketuk untuk kembali ke sesi."))
            }
        }
        private const val EXTRA_DEMO = "kadan_dynamic_island_demo"
        private const val EXTRA_OPEN_UPDATE = "kadan_dynamic_island_open_update"
        private const val ACTION_STOP_DEMO = "com.azerostudio.kadan.STOP_DYNAMIC_ISLAND_DEMO"
        private const val CHANNEL = "kadan_dynamic_island"
        private const val FOREGROUND_ID = 921_106
        private const val DEMO_FOREGROUND_ID = 921_107
        private const val AUTO_DISMISS_MS = 45_000L
        private const val EXTRA_TASK_ID = "task_id"
        private const val EXTRA_TITLE = "task_title"
        private const val EXTRA_DETAIL = "task_detail"
        @Volatile private var activeOverlay = false
        @Volatile private var activeDemo = false

        internal fun showDemo(context: Context,sample:PillSample=PillSample.REMINDER): Boolean {
            if (!Settings.canDrawOverlays(context) || activeOverlay) return false
            val intent = Intent(context, DynamicIslandService::class.java).apply {
                putExtra(EXTRA_TASK_ID, -1L)
                putExtra("sample",sample.name)
                putExtra(EXTRA_TITLE, sample.title)
                putExtra(EXTRA_DETAIL, sample.detail)
                putExtra(EXTRA_DEMO, true)
            }
            return try {
                ContextCompat.startForegroundService(context, intent)
                true
            } catch (_: IllegalStateException) {
                false
            } catch (_: SecurityException) {
                false
            }
        }

        fun stopDemo(context: Context) {
            if (activeDemo) {
                context.startService(
                    Intent(context, DynamicIslandService::class.java).setAction(ACTION_STOP_DEMO)
                )
            }
        }

        fun showUpdate(context: Context, version: String): Boolean {
            if (!Settings.canDrawOverlays(context) || activeOverlay) return false
            val intent = Intent(context, DynamicIslandService::class.java).apply {
                putExtra(EXTRA_TASK_ID, -1L)
                putExtra(EXTRA_TITLE, "Kadan v$version")
                putExtra(EXTRA_DETAIL, "Pembaruan tersedia · ketuk untuk detail")
                putExtra(EXTRA_OPEN_UPDATE, true)
            }
            try {
                ContextCompat.startForegroundService(context, intent)
                return true
            } catch (_: IllegalStateException) {
                // Android dapat membatasi foreground service saat background.
            } catch (_: SecurityException) {
                // Notifikasi update tetap menjadi jalur utama.
            }
            return false
        }

        /** Tampilkan pill kalau izin overlay aktif; diam kalau tidak. */
        fun show(context: Context, task: Task) {
            if (!Settings.canDrawOverlays(context)) return
            val time = task.dueTimeMinutes?.let {
                "%02d.%02d WIB".format(it / 60, it % 60)
            }
            val detail = listOfNotNull(
                "Pengingat",
                time,
                if (task.priority == Task.PRIORITY_TINGGI) {
                    "Prioritas tinggi"
                } else {
                    null
                },
                task.category
            ).joinToString(" · ")
            val intent = Intent(context, DynamicIslandService::class.java)
                .apply {
                    putExtra(EXTRA_TASK_ID, task.id)
                    putExtra(EXTRA_TITLE, task.title)
                    putExtra(EXTRA_DETAIL, detail)
                }
            try {
                ContextCompat.startForegroundService(context, intent)
            } catch (_: IllegalStateException) {
                // Alarm tidak tepat bisa tidak punya pengecualian
                // start dari background; notifikasi tetap tampil.
            } catch (_: SecurityException) {
                // Izin overlay dicabut; notifikasi tetap tampil.
            }
        }
    }
}
