package com.azerostudio.kadan.notifications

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
class DynamicIslandService : Service() {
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
        if (activeOverlay) {
            stopSelf(startId)
            return START_NOT_STICKY
        }

        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL, "Pill pengingat Kadan",
                NotificationManager.IMPORTANCE_LOW
            )
        )
        val notice = NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_kadan)
            .setContentTitle("Pengingat Kadan")
            .setContentText(title)
            .setOngoing(true)
            .build()
        startForeground(if (demo) DEMO_FOREGROUND_ID else FOREGROUND_ID, notice)

        if ((!demo && taskId < 1L) || title.isBlank() || !Settings.canDrawOverlays(this)) {
            stopSelf(startId)
            return START_NOT_STICKY
        }
        if (!showPill(taskId, title, detail, demo, openUpdate)) {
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
        openUpdate: Boolean = false
    ): Boolean {
        hidePill()
        val wm = getSystemService(WindowManager::class.java) ?: return false
        windowManager = wm

        val pill = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(14), dp(10), dp(10), dp(10))
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(999).toFloat()
                // Hitam kebiruan Kadan + garis royal tipis.
                setColor(Color.rgb(16, 14, 13))
                setStroke(dp(1), Color.rgb(51, 85, 216))
            }
            elevation = dp(10).toFloat()
            isClickable = true
            setOnClickListener {
                startActivity(
                    Intent(this@DynamicIslandService, MainActivity::class.java)
                        .putExtra(MainActivity.EXTRA_OPEN_UPDATES, openUpdate)
                        .addFlags(
                            Intent.FLAG_ACTIVITY_NEW_TASK or
                                Intent.FLAG_ACTIVITY_CLEAR_TOP
                        )
                )
                stopSelf()
            }
        }

        pill.addView(ImageView(this).apply {
            setImageResource(R.drawable.kadan_mascot_expression_happy)
            layoutParams = LinearLayout.LayoutParams(dp(34), dp(34))
            contentDescription = "Kucing Kadan"
        })

        val texts = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f
            ).apply { marginStart = dp(10); marginEnd = dp(8) }
        }
        texts.addView(TextView(this).apply {
            text = title
            setTextColor(Color.WHITE)
            textSize = 15f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            maxLines = 1
            ellipsize = android.text.TextUtils.TruncateAt.END
        })
        if (detail.isNotBlank()) {
            texts.addView(TextView(this).apply {
                text = detail
                setTextColor(Color.rgb(143, 169, 255))
                textSize = 12f
                maxLines = 1
                ellipsize = android.text.TextUtils.TruncateAt.END
            })
        }
        pill.addView(texts)

        if (!demo) {
            pill.addView(actionButton("Selesai", filled = true) {
                sendAction(taskId, ReminderActionReceiver.ACTION_COMPLETE)
                stopSelf()
            })
            pill.addView(actionButton("Tunda", filled = false) {
                sendAction(taskId, ReminderActionReceiver.ACTION_SNOOZE_10)
                stopSelf()
            })
        }
        pill.addView(TextView(this).apply {
            text = "×"
            setTextColor(Color.rgb(201, 215, 255))
            textSize = 20f
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(dp(34), dp(40))
            isClickable = true
            contentDescription = "Tutup pill pengingat"
            setOnClickListener { stopSelf() }
        })

        val width = minOf(
            resources.displayMetrics.widthPixels - dp(24), dp(560)
        )
        val params = WindowManager.LayoutParams(
            width,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            y = dp(14)
        }
        return try {
            pill.alpha = 0f
            pill.scaleX = 0.82f
            pill.scaleY = 0.82f
            wm.addView(pill, params)
            pillView = pill
            pill.animate().alpha(1f).scaleX(1f).scaleY(1f)
                .setDuration(260).start()
            true
        } catch (_: Exception) {
            // Izin dicabut di tengah jalan / window ditolak sistem:
            // notifikasi biasa tetap jadi pengingatnya.
            pillView = null
            false
        }
    }

    private fun actionButton(
        label: String, filled: Boolean, onClick: () -> Unit
    ): TextView = TextView(this).apply {
        text = label
        setTextColor(Color.WHITE)
        textSize = 13f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        gravity = Gravity.CENTER
        setPadding(dp(13), dp(9), dp(13), dp(9))
        background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(999).toFloat()
            if (filled) {
                setColor(Color.rgb(244, 119, 50))
            } else {
                setColor(Color.rgb(103, 39, 15))
                setStroke(dp(1), Color.rgb(51, 85, 216))
            }
        }
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { marginStart = dp(6) }
        isClickable = true
        setOnClickListener { onClick() }
    }

    private fun sendAction(taskId: Long, action: String) {
        sendBroadcast(
            Intent(this, ReminderActionReceiver::class.java).apply {
                this.action = action
                putExtra(NotificationHelper.EXTRA_TASK_ID, taskId)
            }
        )
    }

    private fun hidePill() {
        val view = pillView ?: return
        pillView = null
        try {
            windowManager?.removeView(view)
        } catch (_: Exception) {
            // Window sudah lepas oleh sistem.
        }
    }

    override fun onDestroy() {
        handler.removeCallbacks(dismiss)
        hidePill()
        activeOverlay = false
        activeDemo = false
        super.onDestroy()
    }

    companion object {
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

        fun showDemo(context: Context): Boolean {
            if (!Settings.canDrawOverlays(context) || activeOverlay) return false
            val intent = Intent(context, DynamicIslandService::class.java).apply {
                putExtra(EXTRA_TASK_ID, -1L)
                putExtra(EXTRA_TITLE, "Preview pengingat Kadan")
                putExtra(EXTRA_DETAIL, "Demo sementara · tidak terkait task")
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
                putExtra(EXTRA_DEMO, true)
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
