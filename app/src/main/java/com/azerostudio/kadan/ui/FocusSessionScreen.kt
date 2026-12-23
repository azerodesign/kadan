package com.azerostudio.kadan.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import com.azerostudio.kadan.R
import com.azerostudio.kadan.data.Task
import com.azerostudio.kadan.focus.countdownLabel
import com.azerostudio.kadan.ui.theme.DashboardDeepOcean
import com.azerostudio.kadan.ui.theme.DashboardIce
import com.azerostudio.kadan.ui.theme.DashboardOcean
import com.azerostudio.kadan.ui.theme.DashboardOceanButton
import com.azerostudio.kadan.ui.theme.KadanTheme
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/*
 * FocusSessionScreen — Screen Utama Sesi Fokus Kadan.
 *
 * Bahasa desain aslinya dipertahankan (biru laut/putih, kucing Kadan,
 * Plus Jakarta Sans); yang dibetulkan strukturnya:
 *  - Ring timer jadi hero: sisa waktu gede tabular di tengah ring,
 *    label state + "berakhir pukul …" di bawahnya.
 *  - State lengkap dan terbaca sekilas: belum mulai / berlangsung /
 *    dijeda / selesai. Tombol utama kontekstual Mulai -> Jeda ->
 *    Lanjutkan; "Akhiri sesi" terpisah di bawahnya dan minta konfirmasi,
 *    jadi tidak ada lagi satu tombol yang diam-diam berarti membatalkan.
 *  - Aplikasi terkunci ditampilkan sebagai ikon asli + nama, bukan teks.
 *  - Layar bisa di-scroll, jadi font scaling besar tetap usable.
 */
private enum class FocusUiState { NotStarted, Running, Paused, Finished }

private data class LockedApp(val packageName: String, val label: String, val icon: ImageBitmap?)

@Composable
fun FocusSessionScreen(
    task: Task?,
    tasksCount: Int = 0,
    onOpenTaskList: () -> Unit = {},
    onOpenCapture: () -> Unit = {},
    remainingSeconds: Int = 0,
    sessionFinished: Boolean = false,
    sessionPaused: Boolean = false,
    totalSeconds: Int = 0,
    endsAtMillis: Long = 0L,
    blockedPackages: Set<String> = emptySet(),
    accessibilityGranted: Boolean = true,
    onOpenAccessibilitySettings: () -> Unit = {},
    overlayGranted: Boolean = true,
    onOpenOverlaySettings: () -> Unit = {},
    onOpenAppInfo: () -> Unit = {},
    quietModeActive: Boolean = false,
    onStartFocus: () -> Unit = {},
    onPauseFocus: () -> Unit = {},
    onResumeFocus: () -> Unit = {},
    onEndFocus: () -> Unit = {},
    onSnooze: (minutes: Int) -> Unit = {},
    onCompleteTask: (Task) -> Unit = {}
) {
    val focusFont = remember {
        FontFamily(
            Font(R.font.jakarta_medium, FontWeight.Medium),
            Font(R.font.jakarta_bold, FontWeight.Bold),
            Font(R.font.jakarta_extra_bold, FontWeight.ExtraBold)
        )
    }
    val focusColors = com.azerostudio.kadan.ui.theme.DashboardColors(
        background = MaterialTheme.colorScheme.background,
        panel = MaterialTheme.colorScheme.surfaceContainerLow,
        ink = MaterialTheme.colorScheme.onSurface,
        muted = MaterialTheme.colorScheme.onSurfaceVariant,
        divider = MaterialTheme.colorScheme.outlineVariant,
        accent = MaterialTheme.colorScheme.primary,
        progressTrack = MaterialTheme.colorScheme.secondaryContainer
    )
    val ink = focusColors.ink
    val muted = focusColors.muted

    val state = when {
        sessionFinished -> FocusUiState.Finished
        remainingSeconds > 0 && sessionPaused -> FocusUiState.Paused
        remainingSeconds > 0 -> FocusUiState.Running
        else -> FocusUiState.NotStarted
    }
    val canSnooze = state == FocusUiState.NotStarted && task != null && !task.isDone
    var showEndConfirm by remember { mutableStateOf(false) }
    var accessibilityCardDismissed by remember { mutableStateOf(false) }

    // Ikon + nama asli aplikasi terkunci. Paket yang sudah ter-uninstall
    // jatuh ke nama paketnya saja, tanpa ikon — bukan crash.
    val context = LocalContext.current
    val lockedApps = remember(blockedPackages) {
        val pm = context.packageManager
        blockedPackages.map { pkg ->
            val label = runCatching {
                pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString()
            }.getOrDefault(pkg)
            // Ikon ditampilkan 28dp: raster 96px cukup, jangan
            // bitmap ukuran penuh dari launcher (bisa 512px).
            val icon = runCatching {
                pm.getApplicationIcon(pkg).toBitmap(96, 96).asImageBitmap()
            }.getOrNull()
            LockedApp(pkg, label, icon)
        }.sortedBy { it.label.lowercase() }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    // Dibaca di graphicsLayer saja (v2.0.4): dulu dibaca saat
    // komposisi untuk warna titik status, jadi SELURUH layar sesi
    // me-recompose tiap frame selama sesi berjalan.
    val pulseAlpha = infiniteTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseAlpha"
    )

    val startInteraction = remember { MutableInteractionSource() }
    val isStartPressed by startInteraction.collectIsPressedAsState()
    val startScale = animateFloatAsState(if (isStartPressed) 0.96f else 1f, label = "startScale")

    val snoozeInteraction = remember { MutableInteractionSource() }
    val isSnoozePressed by snoozeInteraction.collectIsPressedAsState()
    val snoozeScale = animateFloatAsState(if (isSnoozePressed) 0.92f else 1f, label = "snoozeScale")

    // Ring menunjukkan sisa: penuh saat mulai, menyusut sampai kosong.
    val effectiveTotal = if (totalSeconds > 0) totalSeconds else remainingSeconds
    val targetFraction = when (state) {
        FocusUiState.NotStarted -> 1f
        FocusUiState.Finished -> 0f
        else -> if (effectiveTotal > 0) {
            (remainingSeconds.toFloat() / effectiveTotal).coerceIn(0f, 1f)
        } else {
            1f
        }
    }
    val ringFraction by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = tween(300, easing = FastOutSlowInEasing),
        label = "ringFraction"
    )

    val stateLabel = when (state) {
        FocusUiState.NotStarted -> "Belum mulai"
        FocusUiState.Running -> "Fokus berlangsung"
        FocusUiState.Paused -> "Sesi dijeda"
        FocusUiState.Finished -> "Sesi selesai"
    }
    val stateDetail = when (state) {
        FocusUiState.NotStarted -> "Pilih durasi untuk memulai"
        FocusUiState.Running -> if (endsAtMillis > 0L) {
            val endTime = Instant.ofEpochMilli(endsAtMillis)
                .atZone(ZoneId.systemDefault())
                .format(DateTimeFormatter.ofPattern("HH.mm"))
            "berakhir pukul $endTime"
        } else {
            "Aplikasi pilihan terkunci"
        }
        FocusUiState.Paused -> "Aplikasi dibuka sementara"
        FocusUiState.Finished -> "Aplikasi bisa dibuka lagi"
    }
    val primaryLabel = when (state) {
        FocusUiState.NotStarted -> "Mulai sesi fokus"
        FocusUiState.Running -> "Jeda"
        FocusUiState.Paused -> "Lanjutkan"
        FocusUiState.Finished ->
            if (task != null && !task.isDone) "Tandai tugas selesai" else "Tutup sesi"
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(MaterialTheme.colorScheme.background, focusColors.background, MaterialTheme.colorScheme.background)))
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val viewportHeight = maxHeight
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = (viewportHeight - 28.dp).coerceAtLeast(0.dp)),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Top bar: status sesi + aksi cepat
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp, bottom = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .graphicsLayer {
                                        alpha = if (state == FocusUiState.Running) {
                                            pulseAlpha.value
                                        } else {
                                            0.4f
                                        }
                                    }
                                    .clip(CircleShape)
                                    .background(DashboardOcean)
                            )
                            Text(
                                text = "KADAN SESSION",
                                style = MaterialTheme.typography.titleSmall.copy(fontFamily = focusFont),
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp,
                                color = ink
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            if (quietModeActive) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier
                                        .alpha(0.85f)
                                        .padding(end = 4.dp)
                                ) {
                                    SilentDndIcon(
                                        modifier = Modifier.size(14.dp),
                                        tint = muted
                                    )
                                    Text(
                                        text = "Jangan Ganggu",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = muted
                                    )
                                }
                            }

                            IconButton(
                                onClick = onOpenTaskList,
                                modifier = Modifier.size(44.dp)
                            ) {
                                BadgedBox(
                                    badge = {
                                        if (tasksCount > 0) {
                                            Badge(
                                                containerColor = DashboardDeepOcean,
                                                contentColor = DashboardIce
                                            ) {
                                                Text("$tasksCount", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                ) {
                                    TaskListIcon(
                                        modifier = Modifier.size(22.dp),
                                        tint = muted
                                    )
                                }
                            }

                            IconButton(
                                onClick = onOpenCapture,
                                modifier = Modifier.size(44.dp)
                            ) {
                                AddPlusIcon(
                                    modifier = Modifier.size(22.dp),
                                    tint = DashboardOcean
                                )
                            }
                        }
                    }

                    // Konten utama
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Category pill
                        val categoryName = task?.category ?: "Fokus mandiri"
                        Surface(
                            shape = RoundedCornerShape(percent = 50),
                            color = focusColors.panel.copy(alpha = 0.94f),
                            border = BorderStroke(1.dp, focusColors.divider),
                            modifier = Modifier.padding(bottom = 10.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(DashboardOcean)
                                )
                                Text(
                                    text = categoryName,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = ink
                                )
                            }
                        }

                        // Task title
                        val taskTitle = task?.title?.ifBlank { null } ?: "Sesi tanpa tugas"
                        Text(
                            text = taskTitle,
                            style = MaterialTheme.typography.headlineMedium.copy(fontFamily = focusFont),
                            color = ink,
                            fontWeight = FontWeight.Bold,
                            fontSize = 22.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth(0.9f)
                                .padding(bottom = 20.dp)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = onOpenTaskList
                                )
                        )

                        // Ring timer hero
                        BoxWithConstraints(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            val ringSize = minOf(maxWidth * 0.8f, 272.dp)
                            Box(
                                modifier = Modifier.size(ringSize),
                                contentAlignment = Alignment.Center
                            ) {
                                Canvas(Modifier.fillMaxSize()) {
                                    val strokeWidth = 14.dp.toPx()
                                    val inset = strokeWidth / 2f
                                    val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
                                    drawArc(
                                        color = focusColors.progressTrack,
                                        startAngle = -90f,
                                        sweepAngle = 360f,
                                        useCenter = false,
                                        topLeft = Offset(inset, inset),
                                        size = arcSize,
                                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                                    )
                                    if (ringFraction > 0f) {
                                        if (state == FocusUiState.Paused) {
                                            drawArc(
                                                color = muted.copy(alpha = 0.55f),
                                                startAngle = -90f,
                                                sweepAngle = 360f * ringFraction,
                                                useCenter = false,
                                                topLeft = Offset(inset, inset),
                                                size = arcSize,
                                                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                                            )
                                        } else {
                                            drawArc(
                                                brush = Brush.sweepGradient(
                                                    listOf(DashboardOcean, DashboardDeepOcean, DashboardOcean)
                                                ),
                                                startAngle = -90f,
                                                sweepAngle = 360f * ringFraction,
                                                useCenter = false,
                                                topLeft = Offset(inset, inset),
                                                size = arcSize,
                                                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                                            )
                                        }
                                    }
                                }
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 28.dp)
                                ) {
                                    KadanCat(
                                        variant = KadanCatVariant.FOCUS,
                                        modifier = Modifier
                                            .padding(bottom = 4.dp)
                                            .size(46.dp)
                                    )
                                    Text(
                                        text = stateLabel,
                                        style = MaterialTheme.typography.titleSmall.copy(fontFamily = focusFont),
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.6.sp,
                                        color = muted,
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        text = if (state == FocusUiState.NotStarted) {
                                            "--:--"
                                        } else {
                                            countdownLabel(remainingSeconds)
                                        },
                                        style = MaterialTheme.typography.displayMedium.copy(
                                            fontFamily = focusFont,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 40.sp,
                                        color = if (state == FocusUiState.Paused) ink.copy(alpha = 0.75f) else ink,
                                        textAlign = TextAlign.Center,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = stateDetail,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontFamily = focusFont),
                                        color = muted,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(22.dp))

                        // Aplikasi terkunci: ikon asli + nama
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(bottom = 10.dp)
                        ) {
                            LockIcon(
                                modifier = Modifier.size(16.dp),
                                tint = muted
                            )
                            Text(
                                text = when (state) {
                                    FocusUiState.NotStarted -> "Akan terkunci saat sesi mulai"
                                    FocusUiState.Running -> "Terkunci selama sesi"
                                    FocusUiState.Paused -> "Dibuka sementara selama jeda"
                                    FocusUiState.Finished -> "Sudah bisa dibuka lagi"
                                },
                                style = MaterialTheme.typography.titleSmall.copy(fontFamily = focusFont),
                                fontWeight = FontWeight.Bold,
                                color = ink
                            )
                        }
                        if (lockedApps.isEmpty()) {
                            Text(
                                text = "Belum ada aplikasi dipilih. Atur di Pengaturan, bagian Sesi fokus.",
                                style = MaterialTheme.typography.bodySmall,
                                color = muted,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth(0.9f)
                                    .padding(bottom = 4.dp)
                            )
                        } else {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(bottom = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                lockedApps.forEach { app ->
                                    Surface(
                                        shape = RoundedCornerShape(percent = 50),
                                        color = focusColors.panel.copy(alpha = 0.94f),
                                        border = BorderStroke(1.dp, focusColors.divider)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            if (app.icon != null) {
                                                Image(
                                                    bitmap = app.icon,
                                                    contentDescription = null,
                                                    modifier = Modifier
                                                        .size(28.dp)
                                                        .clip(RoundedCornerShape(8.dp))
                                                )
                                            }
                                            Text(
                                                text = app.label,
                                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = focusFont),
                                                fontWeight = FontWeight.SemiBold,
                                                color = ink,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.widthIn(max = 140.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        // Izin blokir hanya diminta di sini, saat pengguna
                        // sudah memilih aplikasi yang diblokir — bukan di
                        // onboarding. Tanpa keduanya sesi tetap jalan,
                        // aplikasi pilihan saja yang tidak terblokir penuh.
                        if ((!accessibilityGranted || !overlayGranted) &&
                            lockedApps.isNotEmpty() &&
                            !accessibilityCardDismissed &&
                            (state == FocusUiState.NotStarted || state == FocusUiState.Running)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.fillMaxWidth().padding(top = 12.dp)
                            ) {
                                Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                                    Text(
                                        "Blokir aplikasi butuh dua akses. Tanpa itu sesi tetap " +
                                            "bisa jalan, tapi aplikasi pilihan tidak akan terblokir.",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    if (!accessibilityGranted) {
                                        Text(
                                            "• Aksesibilitas Kadan — mengenali aplikasi yang " +
                                                "sedang dibuka (nama paket saja, isi layar tidak dibaca).",
                                            style = MaterialTheme.typography.bodySmall,
                                            modifier = Modifier.padding(top = 6.dp)
                                        )
                                    }
                                    if (!overlayGranted) {
                                        Text(
                                            "• Tampil di atas aplikasi lain — menutupi aplikasi " +
                                                "pilihan selama sesi fokus.",
                                            style = MaterialTheme.typography.bodySmall,
                                            modifier = Modifier.padding(top = 4.dp)
                                        )
                                    }
                                    if (!accessibilityGranted) {
                                        Text(
                                            "Di Xiaomi/HyperOS, APK dari luar Play Store bisa " +
                                                "ditolak aksesibilitasnya (‘Dikontrol oleh Setelan " +
                                                "Terbatas’): buka Info aplikasi Kadan → menu tiga " +
                                                "titik → Izinkan setelan terbatas, lalu aktifkan " +
                                                "Fokus Kadan lagi. Kalau toggle nyala tapi tertulis " +
                                                "‘Layanan ini tidak berfungsi’, matikan lalu nyalakan lagi.",
                                            style = MaterialTheme.typography.bodySmall,
                                            modifier = Modifier.padding(top = 6.dp)
                                        )
                                    }
                                    Row {
                                        if (!accessibilityGranted) {
                                            TextButton(onClick = onOpenAccessibilitySettings) {
                                                Text("Atur aksesibilitas")
                                            }
                                        }
                                        if (!overlayGranted) {
                                            TextButton(onClick = onOpenOverlaySettings) {
                                                Text("Atur tampil di atas")
                                            }
                                        }
                                    }
                                    Row {
                                        if (!accessibilityGranted) {
                                            TextButton(onClick = onOpenAppInfo) {
                                                Text("Info aplikasi Kadan")
                                            }
                                        }
                                        TextButton(onClick = { accessibilityCardDismissed = true }) {
                                            Text("Nanti saja")
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Aksi: utama kontekstual, akhiri terpisah + konfirmasi
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp, bottom = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 360.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(56.dp)
                                    .graphicsLayer {
                                        val value = startScale.value
                                        scaleX = value
                                        scaleY = value
                                    }
                                    .shadow(
                                        elevation = 12.dp,
                                        shape = RoundedCornerShape(percent = 50),
                                        ambientColor = DashboardOcean,
                                        spotColor = DashboardOcean
                                    )
                                    .clip(RoundedCornerShape(percent = 50))
                                    .background(
                                        brush = Brush.linearGradient(
                                            listOf(DashboardOceanButton, DashboardDeepOcean)
                                        )
                                    )
                                    .clickable(
                                        interactionSource = startInteraction,
                                        indication = null,
                                        onClick = {
                                            when (state) {
                                                FocusUiState.NotStarted -> onStartFocus()
                                                FocusUiState.Running -> onPauseFocus()
                                                FocusUiState.Paused -> onResumeFocus()
                                                FocusUiState.Finished ->
                                                    if (task != null && !task.isDone) {
                                                        onCompleteTask(task)
                                                    } else {
                                                        onEndFocus()
                                                    }
                                            }
                                        }
                                    )
                                    .semantics { contentDescription = primaryLabel },
                                contentAlignment = Alignment.Center
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    when (state) {
                                        FocusUiState.Running -> PauseIcon(
                                            modifier = Modifier.size(20.dp),
                                            tint = DashboardIce
                                        )
                                        FocusUiState.Finished -> CheckIcon(
                                            modifier = Modifier.size(20.dp),
                                            tint = DashboardIce
                                        )
                                        else -> PlayIcon(
                                            modifier = Modifier.size(22.dp),
                                            tint = DashboardIce
                                        )
                                    }
                                    Text(
                                        text = primaryLabel,
                                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = focusFont),
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = DashboardIce,
                                        maxLines = 1
                                    )
                                }
                            }

                            if (canSnooze) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .graphicsLayer {
                                            val value = snoozeScale.value
                                            scaleX = value
                                            scaleY = value
                                        }
                                        .clip(CircleShape)
                                        .background(focusColors.panel.copy(alpha = 0.65f))
                                        .border(1.dp, focusColors.divider, CircleShape)
                                        .clickable(
                                            interactionSource = snoozeInteraction,
                                            indication = null,
                                            onClick = { onSnooze(10) }
                                        )
                                        .semantics { contentDescription = "Tunda 10 Menit" },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Text(
                                            text = "10m",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = ink,
                                            lineHeight = 13.sp
                                        )
                                        Text(
                                            text = "TUNDA",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontSize = 8.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = muted,
                                            lineHeight = 9.sp
                                        )
                                    }
                                }
                            }
                        }

                        if (state == FocusUiState.Running || state == FocusUiState.Paused) {
                            TextButton(
                                onClick = { showEndConfirm = true },
                                modifier = Modifier
                                    .padding(top = 6.dp)
                                    .heightIn(min = 44.dp)
                            ) {
                                Text(
                                    text = "Akhiri sesi",
                                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = focusFont),
                                    fontWeight = FontWeight.SemiBold,
                                    color = muted
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEndConfirm) {
        AlertDialog(
            onDismissRequest = { showEndConfirm = false },
            title = { Text("Akhiri sesi sekarang?") },
            text = {
                Text(
                    "Sisa waktu ${countdownLabel(remainingSeconds)} akan hangus dan " +
                        "aplikasi yang terkunci bisa dibuka lagi."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showEndConfirm = false
                        onEndFocus()
                    }
                ) {
                    Text("Akhiri sesi", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEndConfirm = false }) {
                    Text("Tetap fokus")
                }
            }
        )
    }
}

@Composable
fun PauseIcon(
    modifier: Modifier = Modifier,
    tint: Color
) {
    Canvas(modifier = modifier) {
        val s = size.minDimension / 24f
        val barWidth = 4.4f * s
        drawRoundRect(
            color = tint,
            topLeft = Offset(6.4f * s, 5f * s),
            size = Size(barWidth, 14f * s),
            cornerRadius = CornerRadius(1.6f * s, 1.6f * s)
        )
        drawRoundRect(
            color = tint,
            topLeft = Offset(13.2f * s, 5f * s),
            size = Size(barWidth, 14f * s),
            cornerRadius = CornerRadius(1.6f * s, 1.6f * s)
        )
    }
}

// -------------------------------------------------------------
// Vector Illustrations & Icons (Exact replicas of design mockup)
// -------------------------------------------------------------

@Composable
fun TaskListIcon(
    modifier: Modifier = Modifier,
    tint: Color
) {
    Canvas(modifier = modifier) {
        val s = size.minDimension / 24f
        val stroke = 1.8f.dp.toPx()
        // Line 1
        drawCircle(color = tint, radius = 1.5f * s, center = Offset(5f * s, 6.5f * s))
        drawLine(color = tint, start = Offset(9f * s, 6.5f * s), end = Offset(20f * s, 6.5f * s), strokeWidth = stroke, cap = StrokeCap.Round)
        // Line 2
        drawCircle(color = tint, radius = 1.5f * s, center = Offset(5f * s, 12f * s))
        drawLine(color = tint, start = Offset(9f * s, 12f * s), end = Offset(20f * s, 12f * s), strokeWidth = stroke, cap = StrokeCap.Round)
        // Line 3
        drawCircle(color = tint, radius = 1.5f * s, center = Offset(5f * s, 17.5f * s))
        drawLine(color = tint, start = Offset(9f * s, 17.5f * s), end = Offset(16f * s, 17.5f * s), strokeWidth = stroke, cap = StrokeCap.Round)
    }
}

@Composable
fun AddPlusIcon(
    modifier: Modifier = Modifier,
    tint: Color
) {
    Canvas(modifier = modifier) {
        val s = size.minDimension / 24f
        val stroke = 2.2f.dp.toPx()
        drawLine(color = tint, start = Offset(12f * s, 4.5f * s), end = Offset(12f * s, 19.5f * s), strokeWidth = stroke, cap = StrokeCap.Round)
        drawLine(color = tint, start = Offset(4.5f * s, 12f * s), end = Offset(19.5f * s, 12f * s), strokeWidth = stroke, cap = StrokeCap.Round)
    }
}

@Composable
fun PlayIcon(
    modifier: Modifier = Modifier,
    tint: Color
) {
    Canvas(modifier = modifier) {
        val s = size.minDimension / 24f
        val path = Path().apply {
            moveTo(8.5f * s, 5f * s)
            lineTo(19f * s, 12f * s)
            lineTo(8.5f * s, 19f * s)
            close()
        }
        drawPath(path = path, color = tint)
    }
}

@Composable
fun CheckIcon(
    modifier: Modifier = Modifier,
    tint: Color
) {
    Canvas(modifier = modifier) {
        val s = size.minDimension / 24f
        val stroke = 2.4f.dp.toPx()
        val path = Path().apply {
            moveTo(5f * s, 12f * s)
            lineTo(10f * s, 17f * s)
            lineTo(19f * s, 7f * s)
        }
        drawPath(path = path, color = tint, style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
fun LockIcon(
    modifier: Modifier = Modifier,
    tint: Color
) {
    Canvas(modifier = modifier) {
        val s = size.minDimension / 24f
        val stroke = 1.6f.dp.toPx()
        val shackle = Path().apply {
            moveTo(8f * s, 11f * s)
            lineTo(8f * s, 7.5f * s)
            cubicTo(8f * s, 5f * s, 16f * s, 5f * s, 16f * s, 7.5f * s)
            lineTo(16f * s, 11f * s)
        }
        drawPath(shackle, color = tint, style = Stroke(width = stroke, cap = StrokeCap.Round))
        drawRoundRect(
            color = tint,
            topLeft = Offset(6f * s, 11f * s),
            size = Size(12f * s, 9f * s),
            cornerRadius = CornerRadius(2.5f * s, 2.5f * s),
            style = Stroke(width = stroke)
        )
    }
}

@Composable
fun SilentDndIcon(
    modifier: Modifier = Modifier,
    tint: Color
) {
    Canvas(modifier = modifier) {
        val s = size.minDimension / 24f
        val stroke = 1.6f.dp.toPx()
        drawCircle(
            color = tint,
            radius = 8f * s,
            center = Offset(12f * s, 12f * s),
            style = Stroke(width = stroke)
        )
        drawLine(
            color = tint,
            start = Offset(8f * s, 12f * s),
            end = Offset(16f * s, 12f * s),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
    }
}

@Composable
fun PriorityHighIcon(
    modifier: Modifier = Modifier,
    tint: Color
) {
    Canvas(modifier = modifier) {
        val s = size.minDimension / 24f
        val stroke = 2f.dp.toPx()
        drawLine(
            color = tint,
            start = Offset(12f * s, 5.5f * s),
            end = Offset(12f * s, 13.5f * s),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
        drawCircle(
            color = tint,
            radius = 1.3f * s,
            center = Offset(12f * s, 17f * s)
        )
    }
}

@Composable
fun ScheduleIcon(
    modifier: Modifier = Modifier,
    tint: Color
) {
    Canvas(modifier = modifier) {
        val s = size.minDimension / 24f
        val stroke = 1.6f.dp.toPx()
        drawCircle(
            color = tint,
            radius = 8f * s,
            center = Offset(12f * s, 12f * s),
            style = Stroke(width = stroke)
        )
        drawLine(
            color = tint,
            start = Offset(12f * s, 7f * s),
            end = Offset(12f * s, 12f * s),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
        drawLine(
            color = tint,
            start = Offset(12f * s, 12f * s),
            end = Offset(15.5f * s, 14f * s),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
    }
}

@Preview
@Composable
fun FocusSessionPreview() {
    KadanTheme(darkTheme = true) {
        FocusSessionScreen(
            task = Task(
                id = 1,
                title = "Review draft kontrak klien baru",
                category = "Kerja",
                dueDate = 20000,
                dueTimeMinutes = 9 * 60
            )
        )
    }
}

@Preview
@Composable
fun FocusSessionRunningPreview() {
    KadanTheme(darkTheme = true) {
        FocusSessionScreen(
            task = Task(
                id = 1,
                title = "Review draft kontrak klien baru",
                category = "Kerja",
                dueDate = 20000,
                dueTimeMinutes = 9 * 60
            ),
            remainingSeconds = 754,
            totalSeconds = 1800,
            endsAtMillis = System.currentTimeMillis() + 754_000L
        )
    }
}
