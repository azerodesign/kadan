package com.azerostudio.kadan.notifications

import com.azerostudio.kadan.ui.theme.appearance

import android.app.NotificationManager
import com.azerostudio.kadan.ui.StreakPreferences
import android.content.Context
import android.media.AudioAttributes
import android.media.Ringtone
import android.media.RingtoneManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.azerostudio.kadan.R
import com.azerostudio.kadan.data.KadanDatabase
import com.azerostudio.kadan.data.rollNextOccurrence
import com.azerostudio.kadan.ui.KadanViewModel
import com.azerostudio.kadan.ui.theme.KadanTheme
import com.azerostudio.kadan.widget.KadanWidgetProvider
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import com.azerostudio.kadan.ui.theme.KadanIcons

/*
 * Layar alarm pengingat (v1.9.12) — hanya untuk tugas yang modenya
 * "Alarm suara" (opt-in per tugas, default tetap notifikasi biasa).
 *
 * Dibuka lewat full-screen intent notifikasi (NotificationHelper
 * .showAlarmReminder), jadi bisa tampil di atas lock screen tanpa
 * izin overlay. Di sini bunyi alarm sistem diputar BERULANG
 * (RingtoneManager TYPE_ALARM, fallback TYPE_NOTIFICATION) + getar,
 * sampai user menekan Selesai / Tunda 5 / Tunda 10, atau 2 menit
 * lewat (berhenti sendiri supaya tidak bunyi selamanya; notifikasi
 * alarm tetap tinggal di shade dengan tombol yang sama).
 *
 * Mode teks (v2.0.3, EXTRA_TEXT_MODE): activity yang sama dipakai
 * sebagai layar teks penuh — judul tugas besar + catatan + tombol
 * Selesai/Tunda, TANPA bunyi alarm dan tanpa getar. Dibuka lewat
 * full-screen intent notifikasi senyap (showTextReminder); kalau
 * izin layar penuh belum ada, tap notifikasi heads-up membuka layar
 * ini. Auto-tutup 5 menit (notifikasi tetap tinggal di shade).
 *
 * Selesai = tugas ditandai selesai beneran (auto-roll kemunculan
 * berikutnya untuk tugas berulang). Tunda = alarm dijadwalkan ulang
 * 5/10 menit dari sekarang lewat ReminderScheduler.snooze, tugas
 * tetap belum selesai.
 */
class AlarmActivity : ComponentActivity() {

    private var ringtone: Ringtone? = null
    private var vibrator: Vibrator? = null
    private val handler = Handler(Looper.getMainLooper())
    private val autoStop = Runnable { finish() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        }
        @Suppress("DEPRECATION")
        window.addFlags(
            WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON or
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD
        )

        val taskId = intent.getLongExtra(NotificationHelper.EXTRA_TASK_ID, -1L)
        val title = intent.getStringExtra(EXTRA_TITLE) ?: "Pengingat Kadan"
        val category = intent.getStringExtra(EXTRA_CATEGORY) ?: ""
        val notes = intent.getStringExtra(EXTRA_NOTES) ?: ""
        val textMode = intent.getBooleanExtra(EXTRA_TEXT_MODE, false)

        if (!textMode) {
            startAlarmSound(SoundProfile.load(this,category))
            if (SoundProfile.load(this,category).vibrate) startVibration()
        }
        handler.postDelayed(autoStop, if (textMode) TEXT_AUTO_STOP_MS else SoundProfile.load(this,category).seconds * 1000L)

        setContent {
            KadanTheme(darkTheme = !applicationContext.appearance().light, monochrome = applicationContext.appearance().mono) {
                if (textMode) {
                    TextReminderScreen(
                        title = title,
                        category = category,
                        notes = notes,
                        onDone = { completeTask(taskId) },
                        onSnooze = { minutes -> snoozeTask(taskId, minutes) }
                    )
                } else {
                    AlarmScreen(
                        title = title,
                        category = category,
                        onDone = { completeTask(taskId) },
                        onSnooze = { minutes -> snoozeTask(taskId, minutes) }
                    )
                }
            }
        }
    }

    override fun onDestroy() {
        handler.removeCallbacks(autoStop)
        stopAlarmSound()
        vibrator?.cancel()
        super.onDestroy()
    }

    private fun startAlarmSound(profile: SoundProfile) {
        val uri = profile.uri(true)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            ?: return
        ringtone = (runCatching { RingtoneManager.getRingtone(this, uri) }.getOrNull() ?: RingtoneManager.getRingtone(this, RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)))?.apply {
            audioAttributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                volume = profile.volume / 100f
                isLooping = true
            }
            play()
        }
    }

    private fun stopAlarmSound() {
        try {
            ringtone?.stop()
        } catch (_: Exception) {
            // Ringtone sudah berhenti / dilepas sistem.
        }
        ringtone = null
    }

    private fun startVibration() {
        vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }
        val pattern = longArrayOf(0, 500, 300, 500, 300)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator?.vibrate(VibrationEffect.createWaveform(pattern, 0))
        } else {
            @Suppress("DEPRECATION")
            vibrator?.vibrate(pattern, 0)
        }
    }

    private fun completeTask(taskId: Long) {
        stopAlarmSound()
        vibrator?.cancel()
        cancelAlarmNotification(taskId)
        if (taskId >= 1L) {
            val appContext = applicationContext
            CoroutineScope(Dispatchers.IO).launch {
                val dao = KadanDatabase.get(appContext).taskDao()
                val task = dao.getById(taskId)
                if (task != null && !task.isDone) {
                    dao.update(
                        task.copy(isDone = true, completedAt = System.currentTimeMillis())
                    )
                    StreakPreferences.recordCompletion(appContext)
                    ReminderScheduler.cancelDue(appContext, taskId)
                    rollNextOccurrence(
                        dao, task, LocalDate.now(KadanViewModel.ZONE).toEpochDay()
                    ) { next -> ReminderScheduler.scheduleDue(appContext, next) }
                    KadanWidgetProvider.requestUpdate(appContext)
                }
            }
        }
        finish()
    }

    private fun snoozeTask(taskId: Long, minutes: Int) {
        stopAlarmSound()
        vibrator?.cancel()
        cancelAlarmNotification(taskId)
        if (taskId >= 1L) {
            val appContext = applicationContext
            CoroutineScope(Dispatchers.IO).launch {
                val task = KadanDatabase.get(appContext).taskDao().getById(taskId)
                if (task != null && !task.isDone) {
                    ReminderScheduler.snooze(appContext, task, minutes)
                }
            }
        }
        finish()
    }

    private fun cancelAlarmNotification(taskId: Long) {
        if (taskId >= 1L) {
            getSystemService(NotificationManager::class.java)?.cancel(taskId.toInt())
        }
    }

    companion object {
        const val EXTRA_TITLE = "kadan_alarm_title"
        const val EXTRA_CATEGORY = "kadan_alarm_category"
        const val EXTRA_NOTES = "kadan_alarm_notes"
        const val EXTRA_TEXT_MODE = "kadan_text_mode"
        private const val AUTO_STOP_MS = 2 * 60 * 1000L
        private const val TEXT_AUTO_STOP_MS = 5 * 60 * 1000L
    }
}

@Composable
private fun AlarmScreen(
    title: String,
    category: String,
    onDone: () -> Unit,
    onSnooze: (Int) -> Unit
) {
    val now = LocalTime.now(KadanViewModel.ZONE)
        .format(DateTimeFormatter.ofPattern("HH.mm"))
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 24.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            Modifier
                .size(92.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painterResource(KadanIcons.Bell.solid),
                contentDescription = null,
                modifier = Modifier.size(52.dp),
                tint = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
        Spacer(Modifier.height(20.dp))
        Text(
            now,
            style = MaterialTheme.typography.displayMedium,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(Modifier.height(8.dp))
        Text(
            title,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onBackground
        )
        if (category.isNotBlank()) {
            Spacer(Modifier.height(6.dp))
            Text(
                category,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.height(36.dp))
        Button(
            onClick = onDone,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp),
            shape = RoundedCornerShape(18.dp)
        ) {
            Icon(
                painterResource(KadanIcons.Check.solid),
                contentDescription = null,
                modifier = Modifier.size(22.dp)
            )
            Text(
                "  Selesai",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(
                onClick = { onSnooze(5) },
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 52.dp),
                shape = RoundedCornerShape(18.dp)
            ) { Text("Tunda 5 mnt", fontWeight = FontWeight.Bold) }
            OutlinedButton(
                onClick = { onSnooze(10) },
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 52.dp),
                shape = RoundedCornerShape(18.dp)
            ) { Text("Tunda 10 mnt", fontWeight = FontWeight.Bold) }
        }
    }
}

/**
 * Layar Mode teks (v2.0.3): teks pengingat layar penuh yang jelas —
 * label mode + jam, judul tugas besar, catatan, lalu Selesai/Tunda.
 * Senyap total (tidak ada bunyi/getar yang dimulai untuk mode ini).
 * Warna ikut tema royal blue yang sama seperti layar alarm.
 */
@Composable
private fun TextReminderScreen(
    title: String,
    category: String,
    notes: String,
    onDone: () -> Unit,
    onSnooze: (Int) -> Unit
) {
    val now = LocalTime.now(KadanViewModel.ZONE)
        .format(DateTimeFormatter.ofPattern("HH.mm"))
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center
    ) {
    Column(
        modifier = Modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            Modifier
                .size(92.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painterResource(KadanIcons.Text.solid),
                contentDescription = null,
                modifier = Modifier.size(52.dp),
                tint = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
        Spacer(Modifier.height(20.dp))
        Text(
            "MODE TEKS · $now WIB",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(Modifier.height(10.dp))
        Text(
            title,
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.ExtraBold,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onBackground
        )
        if (notes.isNotBlank()) {
            Spacer(Modifier.height(14.dp))
            Text(
                notes,
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (category.isNotBlank()) {
            Spacer(Modifier.height(10.dp))
            Text(
                category,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.height(36.dp))
        Button(
            onClick = onDone,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp),
            shape = RoundedCornerShape(18.dp)
        ) {
            Icon(
                painterResource(KadanIcons.Check.solid),
                contentDescription = null,
                modifier = Modifier.size(22.dp)
            )
            Text(
                "  Selesai",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(
                onClick = { onSnooze(5) },
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 52.dp),
                shape = RoundedCornerShape(18.dp)
            ) { Text("Tunda 5 mnt", fontWeight = FontWeight.Bold) }
            OutlinedButton(
                onClick = { onSnooze(10) },
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 52.dp),
                shape = RoundedCornerShape(18.dp)
            ) { Text("Tunda 10 mnt", fontWeight = FontWeight.Bold) }
        }
    }
    }
}
