package com.azerostudio.kadan.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.azerostudio.kadan.R
import com.azerostudio.kadan.data.Task
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.launch
import com.azerostudio.kadan.ui.theme.EmberFrozen
import com.azerostudio.kadan.ui.theme.EmberHeat
import com.azerostudio.kadan.ui.theme.KadanIcons
import com.azerostudio.kadan.ui.theme.StreakFlameTier

// Heatmap memakai ramp ember terpusat (ui/theme/Color.kt). Level 0
// netral; tidak ada lagi cokelat #60351F/#A84D24 di skala ini.
private val HeatColors = EmberHeat
private val HeatDateFormat =
    DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Locale.forLanguageTag("id-ID"))
private val HeatMonthFormat =
    DateTimeFormatter.ofPattern("MMM", Locale.forLanguageTag("id-ID"))

/**
 * Halaman Streaks khusus (v3.2.2): hero api Lottie + maskot
 * kontekstual, heatmap kontribusi 12 minggu / tahunan dari data
 * asli (activityCounts), milestone 7..365, freeze existing.
 * Angka streak dari computeStreak yang sama dengan Home/Settings/
 * widget — satu sumber kebenaran, tidak dihitung ulang di sini.
 */
@Composable
internal fun StreaksScreen(
    tasks: List<Task>,
    reduceMotion: Boolean = false,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs by remember(context) { StreakPreferences.flow(context) }
        .collectAsState(initial = StreakPrefs())
    val info = remember(tasks, prefs) { computeStreak(tasks, prefs) }
    val counts = remember(tasks, prefs) { activityCounts(tasks, prefs) }
    val today = remember { LocalDate.now(StreakZone) }
    var yearly by remember { mutableStateOf(false) }
    var selectedDay by remember { mutableStateOf<LocalDate?>(null) }

    LaunchedEffect(tasks) { StreakPreferences.sync(context, tasks) }
    BackHandler { onBack() }

    val mascot = when {
        info.pendingMilestone != null -> R.drawable.kadan_pose_celebration
        info.current >= 7 -> R.drawable.kadan_pose_checklist
        info.current >= 1 -> R.drawable.kadan_pose_waving
        info.best > 0 -> R.drawable.kadan_pose_thinking
        else -> R.drawable.kadan_pose_resting
    }
    val message = when {
        info.frozeYesterday && !info.todayRecorded ->
            "Kemarin diselamatkan Streak Freeze. Selesaikan 1 tugas hari ini biar apinya lanjut."
        info.todayRecorded ->
            "Hari ini sudah tercatat — ${info.doneToday.coerceAtLeast(1)} tugas selesai. Api aman."
        info.current > 0 ->
            "Streak ${info.current} hari lagi jalan. Selesaikan 1 tugas hari ini biar nggak putus."
        info.best > 0 ->
            "Streak lagi istirahat. Rekormu ${info.best} hari — mulai lagi hari ini."
        else -> "Selesaikan 1 tugas pertamamu buat menyalakan streak."
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            Modifier.fillMaxSize().statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.size(44.dp)) {
                    Icon(
                        painterResource(KadanIcons.ArrowLeft.solid),
                        contentDescription = "Kembali",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Text(
                    "Streaks",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.weight(1f)
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        painterResource(KadanIcons.Snowflake.solid),
                        contentDescription = "Streak Freeze",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(19.dp)
                    )
                    Text(
                        "${info.freezeStock} freeze",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }

            // Hero
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Api streak tumbuh per tingkatan (snapshot.3):
                    // skala + glow naik di ambang 7/14/30/60/100, warna
                    // tetap hue-locked ember. Reduce-motion mematikan
                    // animasi tapi tingkatan tetap terlihat dari skala.
                    val tier = StreakFlameTier.forDays(info.current)
                    val tierScale by animateFloatAsState(
                        targetValue = tier.scale,
                        animationSpec = tween(
                            durationMillis = if (reduceMotion) 0 else 420
                        ),
                        label = "flameTierScale"
                    )
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(70.dp)
                    ) {
                        if (tier.glowAlpha > 0f) {
                            Box(
                                Modifier.size(64.dp).clip(CircleShape).background(
                                    Brush.radialGradient(
                                        listOf(
                                            tier.color.copy(alpha = tier.glowAlpha),
                                            Color.Transparent
                                        )
                                    )
                                )
                            )
                        }
                        KadanLottie(
                            rawRes = if (info.current > 0 || info.todayRecorded) {
                                R.raw.lottie_flame
                            } else {
                                R.raw.lottie_flame_inactive
                            },
                            fallbackIcon = KadanIcons.Flame.solid,
                            contentDescription = "Api streak, tingkatan ${tier.label}",
                            modifier = Modifier.size(62.dp).graphicsLayer {
                                scaleX = tierScale
                                scaleY = tierScale
                            },
                            reduceMotion = reduceMotion
                        )
                    }
                    Column(Modifier.weight(1f).padding(horizontal = 8.dp)) {
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                "${info.current}",
                                fontSize = 52.sp,
                                lineHeight = 52.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                " hari streak",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(bottom = 7.dp)
                            )
                        }
                        val tierNow = StreakFlameTier.forDays(info.current)
                        val tierNext = StreakFlameTier.next(info.current)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = tierNow.color.copy(alpha = 0.16f)
                            ) {
                                Text(
                                    tierNow.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = tierNow.color,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                            if (tierNext != null) {
                                Text(
                                    "${tierNext.minDays - info.current} hari lagi ke ${tierNext.label}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Text(
                            message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "Rekor ${info.best} hari · ${info.doneDays.size} hari produktif",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Image(
                        painter = painterResource(mascot),
                        contentDescription = "Maskot Kadan",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(72.dp)
                    )
                }
            }

            if (info.pendingMilestone != null) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        KadanLottie(
                            rawRes = R.raw.lottie_celebration,
                            fallbackIcon = KadanIcons.Trophy.solid,
                            contentDescription = "Perayaan milestone",
                            modifier = Modifier.size(56.dp),
                            reduceMotion = reduceMotion
                        )
                        Column(Modifier.weight(1f).padding(horizontal = 8.dp)) {
                            Text(
                                "Milestone ${info.pendingMilestone} hari tercapai!",
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                if ((info.pendingMilestone ?: 0) >= 7) {
                                    "Konsisten banget — freeze bonus masuk stokmu."
                                } else {
                                    "Awal yang bagus, lanjutkan besok."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        Image(
                            painter = painterResource(R.drawable.kadan_pose_celebration),
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(54.dp)
                        )
                    }
                }
                LaunchedEffect(info.pendingMilestone) {
                    // Perayaan tampil sekali per milestone (mekanisme existing).
                    kotlinx.coroutines.delay(4_000)
                    info.pendingMilestone?.let {
                        StreakPreferences.dismissMilestone(context, it)
                    }
                }
            }

            // Heatmap
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "Aktivitas",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.weight(1f)
                        )
                        listOf(false to "12 minggu", true to "Setahun").forEach { (value, label) ->
                            Surface(
                                onClick = { yearly = value },
                                shape = CircleShape,
                                color = if (yearly == value) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainer
                                },
                                modifier = Modifier.padding(start = 6.dp)
                            ) {
                                Text(
                                    label,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = if (yearly == value) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    val weeks = remember(today, yearly) {
                        heatmapWeeks(today, if (yearly) 53 else 12)
                    }
                    val cellSize = if (yearly) 13.dp else 20.dp
                    val cellGap = if (yearly) 3.dp else 4.dp
                    Row {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(cellGap),
                            modifier = Modifier.padding(end = 6.dp, top = 16.dp)
                        ) {
                            listOf("Sen", "", "Rab", "", "Jum", "", "Min").forEach { label ->
                                Box(Modifier.height(cellSize), contentAlignment = Alignment.CenterStart) {
                                    Text(
                                        label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                        // Satu scroll horizontal untuk label bulan + kotak,
                        // supaya keduanya tidak pernah lepas sinkron.
                        Column(
                            Modifier.weight(1f)
                                .horizontalScroll(rememberScrollState())
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(cellGap)) {
                                weeks.forEachIndexed { index, week ->
                                    val first = week.first()
                                    val showMonth = index == 0 ||
                                        first.month != weeks[index - 1].first().month
                                    Box(Modifier.width(cellSize).height(14.dp)) {
                                        if (showMonth) {
                                            Text(
                                                first.format(HeatMonthFormat),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme
                                                    .onSurfaceVariant,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }
                                }
                            }
                            Spacer(Modifier.height(2.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(cellGap)) {
                                weeks.forEach { week ->
                                    Column(verticalArrangement = Arrangement.spacedBy(cellGap)) {
                                        week.forEach { date ->
                                            val epoch = date.toEpochDay()
                                            val future = date.isAfter(today)
                                            val frozen = epoch in info.frozenDaySet
                                            val count = counts[epoch] ?: 0
                                            Box(
                                                Modifier.size(cellSize)
                                                    .clip(RoundedCornerShape(3.dp))
                                                    .background(
                                                        when {
                                                            future -> Color.Transparent
                                                            frozen && count == 0 ->
                                                                EmberFrozen
                                                            else -> HeatColors[heatLevel(count)]
                                                        }
                                                    )
                                                    .then(
                                                        when {
                                                            date == selectedDay -> Modifier.border(
                                                                1.5.dp,
                                                                MaterialTheme.colorScheme.onSurface,
                                                                RoundedCornerShape(3.dp)
                                                            )
                                                            future -> Modifier.border(
                                                                1.dp,
                                                                MaterialTheme.colorScheme
                                                                    .outlineVariant,
                                                                RoundedCornerShape(3.dp)
                                                            )
                                                            date == today -> Modifier.border(
                                                                1.dp,
                                                                MaterialTheme.colorScheme.primary,
                                                                RoundedCornerShape(3.dp)
                                                            )
                                                            else -> Modifier
                                                        }
                                                    )
                                                    .clickable { selectedDay = date }
                                                    .semantics {
                                                        contentDescription =
                                                            "${date.format(HeatDateFormat)}: " +
                                                                when {
                                                                    future -> "hari mendatang"
                                                                    frozen && count == 0 ->
                                                                        "Streak Freeze"
                                                                    count == 0 -> "tidak ada tugas selesai"
                                                                    else -> "$count tugas selesai"
                                                                }
                                                    }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            selectedDay?.let { date ->
                                val epoch = date.toEpochDay()
                                val count = counts[epoch] ?: 0
                                "${date.format(HeatDateFormat)} · " + when {
                                    date.isAfter(today) -> "hari mendatang"
                                    epoch in info.frozenDaySet && count == 0 ->
                                        "diselamatkan Streak Freeze"
                                    count == 0 -> "tidak ada tugas selesai"
                                    else -> "$count tugas selesai"
                                }
                            } ?: "Ketuk kotak buat lihat detail hari",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            "Sedikit ",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        HeatColors.forEach { color ->
                            Box(
                                Modifier.size(11.dp).padding(end = 2.dp)
                                    .clip(RoundedCornerShape(3.dp)).background(color)
                            )
                            Spacer(Modifier.width(2.dp))
                        }
                        Text(
                            "Banyak",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Milestones
            Text(
                "Milestone",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                StreakPageMilestones.forEach { milestone ->
                    val state = milestoneState(milestone, info.current, info.best)
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                Modifier.size(40.dp).clip(CircleShape)
                                    .background(
                                        when (state) {
                                            MilestoneState.ACHIEVED ->
                                                MaterialTheme.colorScheme.primary
                                            MilestoneState.CURRENT ->
                                                MaterialTheme.colorScheme.primaryContainer
                                            MilestoneState.LOCKED ->
                                                MaterialTheme.colorScheme.surfaceContainer
                                        }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    painterResource(
                                        when (state) {
                                            MilestoneState.ACHIEVED ->
                                                KadanIcons.Check.solid
                                            MilestoneState.CURRENT ->
                                                KadanIcons.Flame.solid
                                            MilestoneState.LOCKED ->
                                                KadanIcons.Trophy.solid
                                        }
                                    ),
                                    contentDescription = null,
                                    tint = when (state) {
                                        MilestoneState.ACHIEVED ->
                                            MaterialTheme.colorScheme.onPrimary
                                        MilestoneState.CURRENT ->
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        MilestoneState.LOCKED ->
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                                Text(
                                    "$milestone hari streak",
                                    fontWeight = FontWeight.Bold,
                                    color = if (state == MilestoneState.LOCKED) {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    }
                                )
                                Text(
                                    when (state) {
                                        MilestoneState.ACHIEVED -> "Sudah dicapai"
                                        MilestoneState.CURRENT ->
                                            "Sedang dikejar — ${milestone - info.current} hari lagi"
                                        MilestoneState.LOCKED -> "Masih terkunci"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (state == MilestoneState.CURRENT && milestone > 0) {
                                Text(
                                    "${info.current}/$milestone",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }

            // Freeze
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (info.frozeYesterday) {
                        KadanLottie(
                            rawRes = R.raw.lottie_freeze,
                            fallbackIcon = KadanIcons.Snowflake.solid,
                            contentDescription = "Streak Freeze aktif",
                            modifier = Modifier.size(52.dp),
                            reduceMotion = reduceMotion,
                            iterations = 1
                        )
                    } else {
                        Icon(
                            painterResource(KadanIcons.Snowflake.solid),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                    Column(Modifier.weight(1f).padding(start = 12.dp)) {
                        Text(
                            "Streak Freeze · stok ${info.freezeStock}",
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            buildString {
                                append(
                                    "Freeze otomatis dipakai kalau kemarin kosong " +
                                        "padahal streak lagi jalan. Bonus +1 di " +
                                        "milestone 7/14/30/60/100/365 (maks stok 2)."
                                )
                                val frozen = info.frozenDaySet.sorted()
                                if (frozen.isNotEmpty()) {
                                    append("\nTerpakai: ")
                                    append(
                                        frozen.takeLast(5).joinToString(", ") {
                                            LocalDate.ofEpochDay(it).format(
                                                DateTimeFormatter.ofPattern(
                                                    "d MMM yyyy",
                                                    Locale.forLanguageTag("id-ID")
                                                )
                                            )
                                        }
                                    )
                                }
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Image(
                        painter = painterResource(R.drawable.kadan_pose_coffee),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(58.dp)
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}
