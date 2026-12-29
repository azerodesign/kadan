package com.azerostudio.kadan

import android.app.Application
import com.azerostudio.kadan.notifications.NotificationHelper
import com.azerostudio.kadan.notifications.ReminderScheduler
import com.azerostudio.kadan.update.UpdateCheckJobService

/*
 * Application entry point.
 * Creates the notification channel and seeds the weekday PR nudge chain
 * on every launch. Seeding is idempotent: schedulePrNudge() computes the
 * next weekday 15:15 and replaces the same PendingIntent, so calling it
 * on every launch cannot double-schedule the nudge.
 *
 * v3.2.3-snapshot.3: host React Native "Kadan Ember" dihapus. Preview
 * tugas sekarang sepenuhnya Compose (KadanDashboard), jadi tidak ada
 * lagi Hermes/ReactHost yang dimuat di startup — APK lebih kecil dan
 * waktu buka aplikasi tidak lagi menunggu inisialisasi RN.
 */
class KadanApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        NotificationHelper.createChannel(this)
        ReminderScheduler.schedulePrNudge(this)
        UpdateCheckJobService.schedule(this)
    }
}
