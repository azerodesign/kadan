package com.azerostudio.kadan.update

import android.Manifest
import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.azerostudio.kadan.MainActivity
import com.azerostudio.kadan.R
import com.azerostudio.kadan.notifications.DynamicIslandService
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/** Periodic, network constrained updater check. Android controls its cadence. */
class UpdateCheckJobService : JobService() {
    private var scope: CoroutineScope? = null

    override fun onStartJob(params: JobParameters): Boolean {
        if (!ReleaseChannel.automaticChecksEnabled(applicationContext)) {
            jobFinished(params, false)
            return false
        }
        val jobScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        scope = jobScope
        jobScope.launch {
            try {
                checkAutomatically(applicationContext)
            } catch (_: CancellationException) {
                // The system stopped this job; the next scheduled run retries.
            } finally {
                if (scope === jobScope) {
                    scope = null
                    jobFinished(params, false)
                }
            }
        }
        return true
    }

    override fun onStopJob(params: JobParameters): Boolean {
        scope?.cancel()
        scope = null
        return true
    }

    companion object {
        private const val JOB_ID = 0x4b4144
        private const val CHANNEL = "kadan_updates"
        private const val NOTIFICATION_ID = 0x4b44

        fun schedule(context: Context) {
            val scheduler = context.getSystemService(JobScheduler::class.java) ?: return
            if (scheduler.getPendingJob(JOB_ID) != null) return
            val component = ComponentName(context, UpdateCheckJobService::class.java)
            val job = JobInfo.Builder(JOB_ID, component)
                .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                .setPeriodic(6 * 60 * 60 * 1000L, 30 * 60 * 1000L)
                .setPersisted(true)
                .build()
            scheduler.schedule(job)
        }
    }


}

private val automaticLock = kotlinx.coroutines.sync.Mutex()
private val foregroundScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

internal fun checkUpdatesOnOpen(context: Context) {
    val app = context.applicationContext
    foregroundScope.launch { checkAutomatically(app) }
}

private suspend fun checkAutomatically(app: Context) {
    if (!ReleaseChannel.automaticChecksEnabled(app) || !automaticLock.tryLock()) return
    try {
        val channel = ReleaseChannel.read(app)
        val prefs = app.getSharedPreferences("kadan_updates", Context.MODE_PRIVATE)
        val key = "next_check_" + channel.name
        val now = System.currentTimeMillis()
        if (prefs.getLong(key, 0L) - now in 1L..21_600_000L) return
        val result = UpdateChecker.check(app, channel)
        prefs.edit().putLong(key, now + if (result is UpdateResult.Failed) 900_000L else 21_600_000L).apply()
        if (result is UpdateResult.Available && channel == ReleaseChannel.read(app) &&
            ReleaseChannel.automaticChecksEnabled(app)) app.notifyOnce(result.info)
    } finally {
        automaticLock.unlock()
    }
}

private fun Context.notifyOnce(info: AvailableUpdate) {
        val prefs = getSharedPreferences("kadan_updates", Context.MODE_PRIVATE)
        val key = "notified_build"
        if (prefs.getInt(key, 0) >= (info.versionCode ?: Int.MAX_VALUE) ||
            prefs.getString("notified_${info.channel.name}", null) == info.version) return
        val canNotify = NotificationManagerCompat.from(this).areNotificationsEnabled() &&
            (Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(
                this, Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED)
        var delivered = false
        if (canNotify) {
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(
                NotificationChannel("kadan_updates", "Pembaruan Kadan", NotificationManager.IMPORTANCE_DEFAULT)
                    .apply { description = "Pemberitahuan saat ada versi Kadan baru pada channel pilihan." }
            )
            val open = Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra(MainActivity.EXTRA_OPEN_UPDATES, true)
            }
            val pending = PendingIntent.getActivity(
                this, 7301, open,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val size = if (info.sizeBytes > 0) " · ${"%.1f".format(info.sizeBytes / 1_000_000.0)} MB" else ""
            val notification = NotificationCompat.Builder(this, "kadan_updates")
                .setSmallIcon(R.drawable.ic_stat_kadan)
                .setContentTitle("Kadan v${info.version} tersedia")
                .setContentText("Channel ${info.channel.label}$size · ketuk untuk melihat changelog")
                .setStyle(NotificationCompat.BigTextStyle().bigText("Kadan v${info.version} tersedia di channel ${info.channel.label}$size. ${info.notes.take(200)}"))
                .addAction(R.drawable.ic_stat_kadan, "Lihat pembaruan", pending)
                .setContentIntent(pending)
                .setAutoCancel(true)
                .setOnlyAlertOnce(true)
                .setCategory(NotificationCompat.CATEGORY_STATUS)
                .build()
            delivered = runCatching {
                NotificationManagerCompat.from(this).notify(0x4b44, notification)
                true
            }.getOrDefault(false)
        }
        // Best-effort overlay only when the owner granted draw-over-apps;
        // Android may reject starting an FGS from background, which is safe.
        delivered = DynamicIslandService.showUpdate(this, info.version) || delivered
        if (delivered) prefs.edit().putInt(key, info.versionCode ?: 0).putString("notified_${info.channel.name}", info.version).apply()
    }
