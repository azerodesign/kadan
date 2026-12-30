package com.azerostudio.kadan.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.net.Uri

internal data class SoundProfile(
    val alarm: String = "", val notification: String = "",
    val volume: Int = 100, val vibrate: Boolean = true, val seconds: Int = 120
) {
    fun uri(isAlarm:Boolean):Uri = (if(isAlarm) alarm else notification).takeIf { it.startsWith("content://") }
        ?.let(Uri::parse) ?: RingtoneManager.getDefaultUri(if(isAlarm) RingtoneManager.TYPE_ALARM else RingtoneManager.TYPE_NOTIFICATION)

    fun save(context:Context, key:String) {
        prefs(context).edit().putBoolean("$key.custom",true).putString("$key.alarm",alarm)
            .putString("$key.notice",notification).putInt("$key.volume",volume.coerceIn(0,100))
            .putInt("$key.seconds",seconds.coerceIn(5,120)).putBoolean("$key.vibrate",vibrate).apply()
    }

    companion object {
        fun prefs(context:Context) = context.getSharedPreferences("local_sound_v1",Context.MODE_PRIVATE)
        fun load(context:Context,category:String): SoundProfile {
            val p=prefs(context)
            val k=category.takeIf { p.getBoolean("$it.custom",false) } ?: ""
            return SoundProfile(p.getString("$k.alarm","").orEmpty(),p.getString("$k.notice","").orEmpty(),
                p.getInt("$k.volume",100),p.getBoolean("$k.vibrate",true),p.getInt("$k.seconds",120))
        }

        // Channels are immutable once created. Reuse the same channel for a
        // sound/vibration pair, and never bypass a blocked parent channel.
        fun channel(context:Context, category:String, base:String, alarm:Boolean=false):String {
            val cfg=load(context,category)
            if ((if(alarm) cfg.alarm else cfg.notification).isBlank() && cfg.vibrate) return base
            val manager=context.getSystemService(NotificationManager::class.java) ?: return base
            val parent=manager.getNotificationChannel(base) ?: return base
            if(parent.importance == NotificationManager.IMPORTANCE_NONE) return base
            val uri=cfg.uri(alarm)
            val id="$base.${uri.toString().hashCode().toUInt()}.${cfg.vibrate}"
            if(manager.getNotificationChannel(id)!=null) return id
            return runCatching {
                manager.createNotificationChannel(NotificationChannel(id,if(alarm) "Alarm pilihan" else "Pengingat pilihan",parent.importance).apply {
                    setSound(uri,AudioAttributes.Builder().setUsage(if(alarm) AudioAttributes.USAGE_ALARM else AudioAttributes.USAGE_NOTIFICATION).build())
                    enableVibration(cfg.vibrate)
                })
                id
            }.getOrDefault(base)
        }
    }
}
