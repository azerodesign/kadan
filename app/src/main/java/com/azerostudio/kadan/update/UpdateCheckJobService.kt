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
                when (val result = UpdateChecker.check(applicationContext)) {
                    is UpdateResult.Available -> notifyOnce(result.info)
                    UpdateResult.UpToDate, is UpdateResult.Failed -> Unit
                }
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

    private fun notifyOnce(info: AvailableUpdate) {
        val prefs = getSharedPreferences("kadan_updates", MODE_PRIVATE)
        val key = "notified_${info.channel.name}"
        if (prefs.getString(key, null) == info.version) return
        val canNotify = NotificationManagerCompat.from(this).areNotificationsEnabled() &&
            (Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(
                this, Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED)
        var delivered = false
        if (canNotify) {
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL, "Pembaruan Kadan", NotificationManager.IMPORTANCE_DEFAULT)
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
            val notification = NotificationCompat.Builder(this, CHANNEL)
                .setSmallIcon(R.drawable.ic_stat_kadan)
                .setContentTitle("Kadan v${info.version} tersedia")
                .setContentText("Channel ${info.channel.label}$size · ketuk untuk melihat changelog")
                .setStyle(NotificationCompat.BigTextStyle().bigText("Kadan v${info.version} tersedia di channel ${info.channel.label}$size. Ketuk untuk membuka halaman pembaruan."))
                .setContentIntent(pending)
                .setAutoCancel(true)
                .setOnlyAlertOnce(true)
                .setCategory(NotificationCompat.CATEGORY_STATUS)
                .build()
            delivered = runCatching {
                NotificationManagerCompat.from(this).notify(NOTIFICATION_ID, notification)
                true
            }.getOrDefault(false)
        }
        // Best-effort overlay only when the owner granted draw-over-apps;
        // Android may reject starting an FGS from background, which is safe.
        delivered = DynamicIslandService.showUpdate(this, info.version) || delivered
        if (delivered) prefs.edit().putString(key, info.version).apply()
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
