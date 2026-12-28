package com.azerostudio.kadan.ui

import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.azerostudio.kadan.R
import com.azerostudio.kadan.data.Task
import com.azerostudio.kadan.ui.theme.kadanDataStore
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import com.azerostudio.kadan.ui.theme.KadanIcons

/*
 * Sistem streak Kadan (v1.9.0).
 *
 * Aturan: 1 hari streak = menyelesaikan minimal 1 tugas di hari itu
 * (Asia/Jakarta). Hari ini yang belum ada tugas selesai tidak
 * memutus streak kemarin.
 *
 * Ledger hari (fix v2.0.13): dulu hari streak dihitung murni dari
 * Task.completedAt, jadi menghapus tugas yang sudah selesai ikut
 * menghapus harinya dari streak. Sekarang setiap hari yang tercatat
 * selesai disimpan di ledger terpisah (DataStore, key
 * streak_ledger_days) saat tugas diselesaikan, dan streak dihitung
 * dari gabungan ledger + completedAt tugas yang masih ada. Tugas
 * dihapus / dibatalkan selesai sesudahnya tidak lagi mengurangi
 * streak. Migrasi aman: sync() pertama sesudah update mem-backfill
 * ledger dari semua completedAt yang masih ada, jadi streak lama
 * utuh; hari yang tugasnya sudah terlanjur dihapus sebelum v2.0.13
 * memang tidak bisa dipulihkan (datanya sudah tidak ada).
 *
 * Freeze/grace: stok awal 1. Kalau kemarin kosong padahal 2 hari lalu
 * streak jalan (>= 2 hari), 1 freeze otomatis dipakai untuk kemarin
 * supaya streak tidak putus. Freeze baru (+1, maks stok 2) didapat di
 * milestone 7/14/30 hari. Milestone 3/7/14/30 memunculkan kartu
 * perayaan sekali (bisa ditutup).
 *
 * Persistensi: DataStore yang sama dengan tema (kadan_settings) —
 * ledger hari selesai, best streak, hari freeze, stok freeze,
 * milestone terakhir.
 * Tidak ada migrasi Room, tidak ada data yang dihapus.
 */
internal val StreakZone: ZoneId = ZoneId.of("Asia/Jakarta")
internal val StreakMilestones = listOf(3, 7, 14, 30, 60, 100, 365)
/** Milestone yang ditampilkan di halaman Streaks (spec v3.2.2). */
internal val StreakPageMilestones = listOf(7, 14, 30, 60, 100, 365)

internal data class StreakPrefs(
    val ledgerDays: Set<Long> = emptySet(),
    val best: Int = 0,
    val frozenDays: Set<Long> = emptySet(),
    val freezeStock: Int = 1,
    val lastMilestoneShown: Int = 0,
    val lastMilestoneGranted: Int = 0
)

internal enum class StreakDayState { DONE, FROZEN, TODAY_PENDING, MISSED }

internal data class StreakInfo(
    val current: Int,
    val best: Int,
    val doneToday: Int,
    val todayRecorded: Boolean,
    val last7: List<Pair<LocalDate, StreakDayState>>,
    val freezeStock: Int,
    val frozeYesterday: Boolean,
    val pendingMilestone: Int?,
    val nextMilestone: Int?,
    /** Hari tercatat selesai (epoch day) — buat grid/kalender widget. */
    val doneDays: Set<Long> = emptySet(),
    val frozenDaySet: Set<Long> = emptySet()
)

internal fun streakDays(tasks: List<Task>): Set<Long> =
    tasks.filter { it.completedAt > 0 }
        .map { Instant.ofEpochMilli(it.completedAt).atZone(StreakZone).toLocalDate().toEpochDay() }
        .toSet()

internal fun computeStreak(
    tasks: List<Task>,
    prefs: StreakPrefs,
    today: LocalDate = LocalDate.now(StreakZone)
): StreakInfo {
    // Ledger + tugas yang masih ada: hari yang sudah tercatat tidak
    // hilang walau tugasnya dihapus (v2.0.13).
    val days = streakDays(tasks) + prefs.ledgerDays
    val effective = days + prefs.frozenDays
    val todayEpoch = today.toEpochDay()

    var current = 0
    var cursor = if (todayEpoch in effective) todayEpoch else todayEpoch - 1
    while (cursor in effective) { current++; cursor-- }

    var bestRun = 0; var run = 0; var prev = Long.MIN_VALUE
    for (d in effective.sorted()) {
        run = if (d == prev + 1) run + 1 else 1
        bestRun = maxOf(bestRun, run); prev = d
    }

    val doneToday = tasks.count {
        it.completedAt > 0 &&
            Instant.ofEpochMilli(it.completedAt).atZone(StreakZone).toLocalDate().toEpochDay() == todayEpoch
    }
    val last7 = (6 downTo 0).map { offset ->
        val date = today.minusDays(offset.toLong())
        val epoch = date.toEpochDay()
        val state = when {
            epoch in days -> StreakDayState.DONE
            epoch in prefs.frozenDays -> StreakDayState.FROZEN
            epoch == todayEpoch -> StreakDayState.TODAY_PENDING
            else -> StreakDayState.MISSED
        }
        date to state
    }
    return StreakInfo(
        current = current,
        best = maxOf(bestRun, prefs.best),
        doneToday = doneToday,
        todayRecorded = todayEpoch in days,
        last7 = last7,
        freezeStock = prefs.freezeStock,
        frozeYesterday = (todayEpoch - 1) in prefs.frozenDays && (todayEpoch - 1) !in days,
        pendingMilestone = StreakMilestones.lastOrNull {
            current >= it && it > prefs.lastMilestoneShown &&
                (doneToday > 0 || todayEpoch in days)
        },
        nextMilestone = StreakMilestones.firstOrNull { it > current },
        doneDays = days,
        frozenDaySet = prefs.frozenDays
    )
}

internal object StreakPreferences {
    private val LEDGER_KEY = stringPreferencesKey("streak_ledger_days")
    private val BEST_KEY = intPreferencesKey("streak_best")
    private val FROZEN_KEY = stringPreferencesKey("streak_frozen_days")
    private val STOCK_KEY = intPreferencesKey("streak_freeze_stock")
    private val SHOWN_KEY = intPreferencesKey("streak_milestone_shown")
    private val GRANTED_KEY = intPreferencesKey("streak_milestone_granted")
    private val LAST_SYNC_KEY = longPreferencesKey("streak_last_sync_day")

    fun flow(context: Context): Flow<StreakPrefs> =
        context.kadanDataStore.data.map { p ->
            StreakPrefs(
                ledgerDays = p[LEDGER_KEY]?.split(',')
                    ?.mapNotNull { it.trim().toLongOrNull() }?.toSet() ?: emptySet(),
                best = p[BEST_KEY] ?: 0,
                frozenDays = p[FROZEN_KEY]?.split(',')
                    ?.mapNotNull { it.trim().toLongOrNull() }?.toSet() ?: emptySet(),
                freezeStock = p[STOCK_KEY] ?: 1,
                lastMilestoneShown = p[SHOWN_KEY] ?: 0,
                lastMilestoneGranted = p[GRANTED_KEY] ?: 0
            )
        }

    /**
     * Sinkronisasi sekali per perubahan: auto-freeze kemarin bila
     * memenuhi syarat, simpan best, beri freeze milestone 7/14/30.
     * Semua keputusan diulang di dalam edit{} dari nilai tersimpan
     * terbaru, jadi tidak dobel walau dipanggil dari Home + Pengaturan.
     */
    suspend fun sync(context: Context, tasks: List<Task>) {
        val today = LocalDate.now(StreakZone).toEpochDay()
        val taskDays = streakDays(tasks)
        context.kadanDataStore.edit { p ->
            // Backfill migrasi v2.0.13: gabungkan hari dari tugas yang
            // masih ada ke ledger. Sekali tercatat, hari tidak pernah
            // dihapus dari ledger (tidak di-prune; CSV-nya kecil).
            val ledger = (p[LEDGER_KEY]?.split(',')
                ?.mapNotNull { it.trim().toLongOrNull() }?.toSet() ?: emptySet()) + taskDays
            val days = ledger
            val frozen = (p[FROZEN_KEY]?.split(',')
                ?.mapNotNull { it.trim().toLongOrNull() }?.toSet() ?: emptySet())
                .filter { it >= today - 90 }.toMutableSet()
            var stock = p[STOCK_KEY] ?: 1
            val effective = days + frozen

            // Auto-freeze: kemarin kosong, run yang berakhir 2 hari
            // lalu minimal 2 hari, stok tersedia.
            val yesterday = today - 1
            if (yesterday !in effective && stock > 0) {
                var runEnding = 0
                var c = yesterday - 1
                while (c in effective) { runEnding++; c-- }
                if (runEnding >= 2) {
                    frozen += yesterday
                    stock -= 1
                }
            }

            val eff2 = days + frozen
            var current = 0
            var cursor = if (today in eff2) today else today - 1
            while (cursor in eff2) { current++; cursor-- }
            var bestRun = 0; var run = 0; var prev = Long.MIN_VALUE
            for (d in eff2.sorted()) {
                run = if (d == prev + 1) run + 1 else 1
                bestRun = maxOf(bestRun, run); prev = d
            }
            p[BEST_KEY] = maxOf(p[BEST_KEY] ?: 0, bestRun)

            // Freeze bonus milestone (sekali per milestone).
            val granted = p[GRANTED_KEY] ?: 0
            val reached = StreakMilestones.filter { it >= 7 && current >= it && it > granted }
            if (reached.isNotEmpty()) {
                stock = minOf(2, stock + reached.size)
                p[GRANTED_KEY] = reached.max()
            }
            // Streak putus total: milestone boleh dirayakan lagi nanti.
            if (current == 0) {
                p[SHOWN_KEY] = 0
                p[GRANTED_KEY] = 0
            }
            p[LEDGER_KEY] = ledger.sorted().joinToString(",")
            p[FROZEN_KEY] = frozen.sorted().joinToString(",")
            p[STOCK_KEY] = stock
            p[LAST_SYNC_KEY] = today
        }
    }

    /**
     * Catat hari ini ke ledger tepat saat tugas diselesaikan, dari
     * jalur mana pun (Home, fokus, alarm, notifikasi, widget) —
     * supaya hari tetap terhitung walau tugasnya langsung dihapus
     * sebelum kartu streak sempat tampil/sync.
     */
    suspend fun recordCompletion(context: Context) {
        val today = LocalDate.now(StreakZone).toEpochDay()
        context.kadanDataStore.edit { p ->
            val ledger = (p[LEDGER_KEY]?.split(',')
                ?.mapNotNull { it.trim().toLongOrNull() }?.toSet() ?: emptySet()) + today
            p[LEDGER_KEY] = ledger.sorted().joinToString(",")
        }
    }

    suspend fun dismissMilestone(context: Context, milestone: Int) {
        context.kadanDataStore.edit { it[SHOWN_KEY] = milestone }
    }
}

private fun dayInitial(day: DayOfWeek): String = when (day) {
    DayOfWeek.MONDAY -> "Sen"
    DayOfWeek.TUESDAY -> "Sel"
    DayOfWeek.WEDNESDAY -> "Rab"
    DayOfWeek.THURSDAY -> "Kam"
    DayOfWeek.FRIDAY -> "Jum"
    DayOfWeek.SATURDAY -> "Sab"
    DayOfWeek.SUNDAY -> "Min"
}

/**
 * Kartu streak dipakai di Home dan Pengaturan (satu sumber, satu
 * tampilan): api + angka hari, kalender mini 7 hari, rekor, stok
 * freeze, progress ke milestone berikutnya, kartu milestone.
 */
@Composable
internal fun StreakCard(tasks: List<Task>, reduceMotion: Boolean = false) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs by remember(context) { StreakPreferences.flow(context) }
        .collectAsState(initial = StreakPrefs())
    val info = remember(tasks, prefs) { computeStreak(tasks, prefs) }

    LaunchedEffect(tasks, prefs.frozenDays, prefs.freezeStock) {
        StreakPreferences.sync(context, tasks)
    }

    val animatedCurrent by animateIntAsState(
        targetValue = info.current,
        animationSpec = if (reduceMotion) tween(0) else tween(220),
        label = "streakCount"
    )
    // Pulse api (v2.0.4): state animasi TIDAK dibaca saat komposisi.
    // Dulu `flameScale` dibaca di Modifier.scale() di badan kartu,
    // jadi seluruh StreakCard me-recompose tiap frame selamanya
    // selama streak > 0 — sumber lag Home yang paling konstan.
    // Sekarang dibaca di graphicsLayer (fase layer saja).
    val flamePulse = rememberInfiniteTransition(label = "flamePulse")
    val flameScale = flamePulse.animateFloat(
        initialValue = 1f,
        targetValue = when {
            info.current <= 0 || reduceMotion -> 1f
            info.pendingMilestone != null -> 1.16f
            else -> 1.07f
        },
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (info.pendingMilestone != null) 650 else 1000
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "flameScale"
    )

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer
            )
        ) {
            Column(Modifier.padding(horizontal = 13.dp, vertical = 10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(40.dp).clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painterResource(KadanIcons.Flame.solid),
                            contentDescription = "Streak",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(24.dp).graphicsLayer {
                                val value = flameScale.value
                                scaleX = value
                                scaleY = value
                            }
                        )
                    }
                    Column(Modifier.weight(1f).padding(start = 12.dp)) {
                        Text(
                            "$animatedCurrent hari streak",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            when {
                                info.frozeYesterday && !info.todayRecorded ->
                                    "Kemarin diselamatkan freeze — selesaikan 1 tugas hari ini"
                                info.doneToday > 0 ->
                                    "${info.doneToday} tugas selesai hari ini · rekor ${info.best} hari"
                                info.todayRecorded ->
                                    "Hari ini sudah tercatat · rekor ${info.best} hari"
                                info.current > 0 ->
                                    "Selesaikan 1 tugas hari ini biar streak nggak putus · rekor ${info.best} hari"
                                else -> "Selesaikan 1 tugas buat mulai streak"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                painterResource(KadanIcons.Snowflake.solid),
                                contentDescription = "Freeze",
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(17.dp)
                            )
                            Text(
                                " ${info.freezeStock}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        Text(
                            "freeze",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    info.last7.forEach { (date, state) ->
                        val isToday = date == LocalDate.now(StreakZone)
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                Modifier.size(30.dp).clip(CircleShape)
                                    .background(
                                        when (state) {
                                            StreakDayState.DONE -> MaterialTheme.colorScheme.primary
                                            StreakDayState.FROZEN -> MaterialTheme.colorScheme.tertiaryContainer
                                            else -> MaterialTheme.colorScheme.surfaceContainerLow
                                        }
                                    )
                                    .then(
                                        if (isToday) Modifier.border(
                                            2.dp, MaterialTheme.colorScheme.primary, CircleShape
                                        ) else Modifier
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                when (state) {
                                    StreakDayState.DONE -> Icon(
                                        painterResource(KadanIcons.Check.solid),
                                        contentDescription = "Selesai",
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    StreakDayState.FROZEN -> Icon(
                                        painterResource(KadanIcons.Snowflake.solid),
                                        contentDescription = "Freeze",
                                        tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    else -> Text(
                                        date.dayOfMonth.toString(),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Text(
                                dayInitial(date.dayOfWeek),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(top = 3.dp)
                            )
                        }
                    }
                }
                val next = info.nextMilestone
                if (next != null && info.current > 0) {
                    Spacer(Modifier.height(8.dp))
                    val target = info.current.toFloat() / next
                    val animated = animateFloatAsState(
                        targetValue = target,
                        animationSpec = if (reduceMotion) tween(0)
                        else spring(dampingRatio = 0.85f),
                        label = "streakProgress"
                    )
                    Box(
                        Modifier.fillMaxWidth().height(6.dp).clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    ) {
                        Box(
                            Modifier.fillMaxWidth()
                                .height(6.dp)
                                .graphicsLayer {
                                    scaleX = animated.value.coerceIn(0.02f, 1f)
                                    transformOrigin = TransformOrigin(0f, 0.5f)
                                }
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary)
                        )
                    }
                    Text(
                        "${next - info.current} hari lagi ke milestone $next hari",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(top = 5.dp)
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = info.pendingMilestone != null,
            enter = if (reduceMotion) fadeIn(tween(80))
            else fadeIn(tween(160)) + expandVertically(spring(dampingRatio = 0.9f, stiffness = 800f)),
            exit = fadeOut(tween(150)) + shrinkVertically(tween(200))
        ) {
            val milestone = info.pendingMilestone ?: 0
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer
                )
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 13.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier.size(40.dp).clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painterResource(KadanIcons.Trophy.solid),
                            contentDescription = "Milestone",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(23.dp).graphicsLayer {
                                val value = flameScale.value
                                scaleX = value
                                scaleY = value
                            }
                        )
                    }
                    Column(Modifier.weight(1f).padding(start = 12.dp)) {
                        Text(
                            "Milestone $milestone hari streak!",
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                        Text(
                            if (milestone >= 7) "Konsisten banget — dapat +1 freeze"
                            else "Awal yang bagus, lanjutkan besok",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    }
                    TextButton(onClick = {
                        scope.launch { StreakPreferences.dismissMilestone(context, milestone) }
                    }) { Text("Siap") }
                }
            }
        }
        // Tombol cadangan tidak ditampilkan; freeze otomatis.
        if (info.current == 0 && info.best > 0) {
            Text(
                "Rekor terbaikmu ${info.best} hari — mulai lagi hari ini",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * Jumlah tugas selesai per hari (epoch day) untuk heatmap v3.2.2.
 * Data asli: hitungan completedAt tugas yang masih ada; hari di
 * ledger yang tugasnya sudah dihapus dihitung minimal 1 (memang
 * tercatat selesai hari itu), tidak pernah dikarang lebih.
 */
internal fun activityCounts(tasks: List<Task>, prefs: StreakPrefs): Map<Long, Int> {
    val counts = mutableMapOf<Long, Int>()
    for (task in tasks) {
        if (task.completedAt > 0) {
            val day = Instant.ofEpochMilli(task.completedAt)
                .atZone(StreakZone).toLocalDate().toEpochDay()
            counts[day] = (counts[day] ?: 0) + 1
        }
    }
    for (day in prefs.ledgerDays) {
        if ((counts[day] ?: 0) < 1) counts[day] = 1
    }
    return counts
}

/** Level warna heatmap 0..4 dari jumlah tugas selesai hari itu. */
internal fun heatLevel(count: Int): Int = when {
    count <= 0 -> 0
    count == 1 -> 1
    count == 2 -> 2
    count <= 4 -> 3
    else -> 4
}

/**
 * Kolom-kolom minggu (Senin..Minggu) untuk heatmap: [weeks] kolom
 * terakhir, kolom terakhir = minggu berjalan (hari mendatang tetap
 * disertakan agar dibedakan tampilannya).
 */
internal fun heatmapWeeks(today: LocalDate, weeks: Int): List<List<LocalDate>> {
    val mondayThisWeek = today.minusDays((today.dayOfWeek.value - 1).toLong())
    val firstMonday = mondayThisWeek.minusWeeks((weeks - 1).toLong())
    return (0 until weeks).map { week ->
        (0 until 7).map { day -> firstMonday.plusDays(week * 7L + day) }
    }
}

internal enum class MilestoneState { ACHIEVED, CURRENT, LOCKED }

internal fun milestoneState(milestone: Int, current: Int, best: Int): MilestoneState =
    when {
        best >= milestone || current >= milestone -> MilestoneState.ACHIEVED
        StreakPageMilestones.firstOrNull { it > current } == milestone ->
            MilestoneState.CURRENT
        else -> MilestoneState.LOCKED
    }
