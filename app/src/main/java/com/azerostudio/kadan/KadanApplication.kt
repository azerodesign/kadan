package com.azerostudio.kadan

import android.app.Application
import android.util.Log
import com.azerostudio.kadan.ember.EmberTasksActivity
import com.azerostudio.kadan.ember.KadanTasksPackage
import com.facebook.react.PackageList
import com.facebook.react.ReactApplication
import com.facebook.react.ReactHost
import com.facebook.react.ReactNativeApplicationEntryPoint.loadReactNative
import com.facebook.react.defaults.DefaultReactHost.getDefaultReactHost
import java.lang.ref.WeakReference
import com.azerostudio.kadan.notifications.NotificationHelper
import com.azerostudio.kadan.notifications.ReminderScheduler

/*
 * Application entry point.
 * Creates the notification channel and seeds the weekday PR nudge chain
 * on every launch. Seeding is idempotent: schedulePrNudge() computes the
 * next weekday 15:15 and replaces the same PendingIntent, so calling it
 * on every launch cannot double-schedule the nudge.
 */
class KadanApplication : Application(), ReactApplication {
    private var emberActivity = WeakReference<EmberTasksActivity>(null)
    private var emberLoaded = false

    override val reactHost: ReactHost by lazy {
        getDefaultReactHost(
            context = applicationContext,
            packageList = PackageList(this).packages.apply { add(KadanTasksPackage()) },
            useDevSupport = false,
            exceptionHandler = { failure ->
                val activity = emberActivity.get()
                if (activity != null) {
                    activity.returnToCompose(failure)
                } else {
                    Log.e("KadanEmber", "Ember host failed", failure)
                }
            }
        )
    }

    internal fun startEmberHost(activity: EmberTasksActivity) {
        emberActivity = WeakReference(activity)
        if (!emberLoaded) {
            loadReactNative(this)
            emberLoaded = true
        }
    }

    override fun onCreate() {
        super.onCreate()
        NotificationHelper.createChannel(this)
        ReminderScheduler.schedulePrNudge(this)
    }
}
