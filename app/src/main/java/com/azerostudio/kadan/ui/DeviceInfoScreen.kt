package com.azerostudio.kadan.ui

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import android.os.StatFs
import android.os.SystemClock
import android.text.format.Formatter
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.azerostudio.kadan.R
import com.azerostudio.kadan.ui.theme.HeroEnterTransition
import com.azerostudio.kadan.ui.theme.statEnterTransition
import java.util.Locale
import kotlinx.coroutines.delay

/*
 * Info device v1.5.8 — poles dari v1.5.7 (yang baru berikon).
 * Semua angka dibaca langsung dari sistem saat layar dibuka / tombol
 * Perbarui ditekan: ActivityManager (RAM), StatFs partisi internal
 * (storage), sticky intent baterai, SystemClock (uptime). Nilai yang
 * sistem laporkan kosong/"unknown" ditampilkan jujur sebagai
 * "Tidak tersedia", tidak pernah dikarang.
 */
@Composable
internal fun DeviceInfoScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    // Naik tiap Perbarui ditekan -> semua bacaan sistem di bawah dihitung ulang.
    var refreshTick by remember { mutableIntStateOf(0) }
    var copied by remember { mutableStateOf(false) }
    var entered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { entered = true }
    LaunchedEffect(copied) {
        if (copied) {
            delay(2000)
            copied = false
        }
    }

    @Suppress("UNUSED_EXPRESSION")
    refreshTick // dibaca supaya recompose saat Perbarui ditekan

    val display = context.resources.displayMetrics
    val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
    val memory = ActivityManager.MemoryInfo().also(activityManager::getMemoryInfo)
    val storage = StatFs(context.filesDir.absolutePath)
    val chipsetRaw = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) Build.SOC_MODEL else Build.HARDWARE
    val chipset = clean(chipsetRaw).takeIf { it != "Tidak tersedia" } ?: clean(Build.HARDWARE)
    val manufacturer = Build.MANUFACTURER.replaceFirstChar {
        if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString()
    }
    val androidLabel = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})"
    val ramUsed = (memory.totalMem - memory.availMem).coerceAtLeast(0)
    val storageUsed = (storage.totalBytes - storage.availableBytes).coerceAtLeast(0)
    val ramFraction = fraction(ramUsed, memory.totalMem)
    val storageFraction = fraction(storageUsed, storage.totalBytes)
    val battery = batteryLabel(context)
    val uptime = uptimeLabel()
    val refreshRate = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        context.display?.refreshRate?.takeIf { it > 0f }
    } else {
        null
    }

    val specText = buildString {
        appendLine("Info device — Kadan")
        appendLine("Merek: $manufacturer")
        appendLine("Model: ${clean(Build.MODEL)}")
        appendLine("Nama perangkat: ${clean(Build.DEVICE)}")
        appendLine("Board: ${clean(Build.BOARD)}")
        appendLine("Sistem: $androidLabel")
        appendLine("Patch keamanan: ${clean(Build.VERSION.SECURITY_PATCH)}")
        appendLine("Build: ${clean(Build.DISPLAY)}")
        appendLine("Kernel: ${clean(System.getProperty("os.version"))}")
        appendLine("Arsitektur: ${Build.SUPPORTED_ABIS.joinToString(" · ")}")
        appendLine("Chipset: $chipset")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            appendLine("Produsen chipset: ${clean(Build.SOC_MANUFACTURER)}")
        }
        appendLine("Prosesor: ${Runtime.getRuntime().availableProcessors()} core tersedia")
        appendLine("RAM: ${Formatter.formatFileSize(context, ramUsed)} terpakai dari ${Formatter.formatFileSize(context, memory.totalMem)}")
        appendLine("Baterai: $battery")
        appendLine("Waktu nyala: $uptime")
        appendLine("Resolusi: ${display.widthPixels} × ${display.heightPixels} piksel")
        appendLine("Kerapatan: ${display.densityDpi} dpi")
        if (refreshRate != null) appendLine("Refresh rate: ${"%.0f".format(refreshRate)} Hz")
        appendLine("Penyimpanan internal: ${Formatter.formatFileSize(context, storageUsed)} terpakai dari ${Formatter.formatFileSize(context, storage.totalBytes)}")
    }.trim()

    Dialog(onDismissRequest = onBack, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(
                modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.size(48.dp).semantics { contentDescription = "Kembali" }
                    ) {
                        Text("‹", style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.primary)
                    }
                    Column(Modifier.weight(1f).padding(start = 4.dp)) {
                        Text("Info device", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold)
                        Text("Spesifikasi perangkat", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    TextButton(
                        onClick = { refreshTick++ },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Perbarui", fontWeight = FontWeight.Bold)
                    }
                }

                AnimatedVisibility(visible = entered, enter = HeroEnterTransition) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(26.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    Modifier.size(54.dp).clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.18f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        painterResource(R.drawable.ic_kadan_smartphone), null,
                                        Modifier.size(30.dp),
                                        tint = MaterialTheme.colorScheme.onPrimary
                                    )
                                }
                                Column(Modifier.weight(1f).padding(start = 14.dp)) {
                                    Text(
                                        clean(Build.MODEL),
                                        style = MaterialTheme.typography.headlineSmall,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Text(
                                        "$manufacturer · $androidLabel",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                HeroChip(chipset)
                                HeroChip("RAM ${Formatter.formatFileSize(context, memory.totalMem)}")
                                HeroChip(Formatter.formatFileSize(context, storage.totalBytes))
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.25f))
                            Row(Modifier.fillMaxWidth()) {
                                UsageRing(
                                    label = "RAM terpakai",
                                    fraction = ramFraction,
                                    detail = "${Formatter.formatFileSize(context, ramUsed)} dari ${Formatter.formatFileSize(context, memory.totalMem)}",
                                    modifier = Modifier.weight(1f)
                                )
                                UsageRing(
                                    label = "Storage terpakai",
                                    fraction = storageFraction,
                                    detail = "${Formatter.formatFileSize(context, storageUsed)} dari ${Formatter.formatFileSize(context, storage.totalBytes)}",
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Text(
                                "Dibaca langsung dari sistem — tekan Perbarui buat angka terbaru.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f)
                            )
                        }
                    }
                }

                Button(
                    onClick = {
                        clipboard.setText(AnnotatedString(specText))
                        copied = true
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text(
                        if (copied) "Tersalin ✓" else "Salin spek",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                AnimatedVisibility(visible = entered, enter = statEnterTransition(80)) {
                    InfoSection("Perangkat", R.drawable.ic_kadan_smartphone) {
                        InfoRow(R.drawable.ic_dev_brand, "Merek", manufacturer)
                        InfoRow(R.drawable.ic_dev_model, "Model", clean(Build.MODEL))
                        InfoRow(R.drawable.ic_dev_name, "Nama perangkat", clean(Build.DEVICE))
                        InfoRow(R.drawable.ic_dev_board, "Board", clean(Build.BOARD))
                    }
                }
                AnimatedVisibility(visible = entered, enter = statEnterTransition(160)) {
                    InfoSection("Sistem", R.drawable.ic_dev_system) {
                        InfoRow(R.drawable.ic_dev_android, "Android", "${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
                        InfoRow(R.drawable.ic_dev_shield, "Patch keamanan", clean(Build.VERSION.SECURITY_PATCH))
                        InfoRow(R.drawable.ic_dev_build, "Build", clean(Build.DISPLAY))
                        InfoRow(R.drawable.ic_dev_system, "Kernel", clean(System.getProperty("os.version")))
                        InfoRow(R.drawable.ic_dev_arch, "Arsitektur", Build.SUPPORTED_ABIS.joinToString(" · "))
                        InfoRow(R.drawable.ic_dev_perf, "Waktu nyala", uptime)
                    }
                }
                AnimatedVisibility(visible = entered, enter = statEnterTransition(240)) {
                    InfoSection("Performa", R.drawable.ic_dev_perf) {
                        InfoRow(R.drawable.ic_dev_chip, "Chipset", chipset)
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            InfoRow(R.drawable.ic_dev_factory, "Produsen chipset", clean(Build.SOC_MANUFACTURER))
                        }
                        InfoRow(R.drawable.ic_dev_cpu, "Prosesor", "${Runtime.getRuntime().availableProcessors()} core tersedia")
                        InfoRow(R.drawable.ic_dev_ram, "RAM total", Formatter.formatFileSize(context, memory.totalMem))
                        InfoRow(R.drawable.ic_dev_ram, "RAM terpakai", "${Formatter.formatFileSize(context, ramUsed)} (${percent(ramFraction)})")
                        InfoRow(R.drawable.ic_dev_ram, "RAM tersedia", Formatter.formatFileSize(context, memory.availMem))
                        InfoRow(R.drawable.ic_dev_perf, "Baterai", battery)
                    }
                }
                AnimatedVisibility(visible = entered, enter = statEnterTransition(320)) {
                    InfoSection("Layar & penyimpanan", R.drawable.ic_dev_screen) {
                        InfoRow(R.drawable.ic_dev_screen, "Resolusi", "${display.widthPixels} × ${display.heightPixels} piksel")
                        InfoRow(R.drawable.ic_dev_density, "Kerapatan", "${display.densityDpi} dpi · ${"%.1f".format(display.density)}×")
                        if (refreshRate != null) {
                            InfoRow(R.drawable.ic_dev_screen, "Refresh rate", "${"%.0f".format(refreshRate)} Hz")
                        }
                        InfoRow(R.drawable.ic_dev_storage, "Penyimpanan internal", Formatter.formatFileSize(context, storage.totalBytes))
                        InfoRow(R.drawable.ic_dev_storage, "Terpakai", "${Formatter.formatFileSize(context, storageUsed)} (${percent(storageFraction)})")
                        InfoRow(R.drawable.ic_dev_storage, "Tersedia", Formatter.formatFileSize(context, storage.availableBytes))
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun HeroChip(text: String) {
    Box(
        Modifier.clip(RoundedCornerShape(999.dp))
            .background(MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.18f))
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Text(text, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun UsageRing(label: String, fraction: Float, detail: String, modifier: Modifier = Modifier) {
    val animated by animateFloatAsState(
        targetValue = fraction.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 800),
        label = "usageRing"
    )
    val track = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.25f)
    val arc = MaterialTheme.colorScheme.onPrimary
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(92.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val stroke = 9.dp.toPx()
                val inset = stroke / 2f
                val arcSize = Size(size.width - stroke, size.height - stroke)
                drawArc(
                    color = track,
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
                if (animated > 0f) {
                    drawArc(
                        color = arc,
                        startAngle = -90f,
                        sweepAngle = 360f * animated,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                }
            }
            Text(
                percent(fraction),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        Text(
            detail,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f),
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun InfoSection(title: String, iconRes: Int, content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(34.dp).clip(RoundedCornerShape(11.dp))
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(painterResource(iconRes), null, Modifier.size(19.dp), tint = MaterialTheme.colorScheme.primary)
                }
                Text(
                    title,
                    modifier = Modifier.padding(start = 10.dp),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            content()
        }
    }
}

@Composable
private fun InfoRow(iconRes: Int, label: String, value: String) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 40.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(32.dp).clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHighest),
            contentAlignment = Alignment.Center
        ) {
            Icon(painterResource(iconRes), null, Modifier.size(17.dp), tint = MaterialTheme.colorScheme.primary)
        }
        Text(
            label,
            modifier = Modifier.weight(0.9f).padding(start = 10.dp, end = 8.dp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium
        )
        Text(
            value.ifBlank { "Tidak tersedia" },
            modifier = Modifier.weight(1.1f),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.End
        )
    }
}

private fun clean(value: String?): String {
    val trimmed = value?.trim().orEmpty()
    return if (trimmed.isEmpty() || trimmed.equals("unknown", ignoreCase = true)) {
        "Tidak tersedia"
    } else {
        trimmed
    }
}

private fun fraction(used: Long, total: Long): Float =
    if (total > 0) (used.toFloat() / total.toFloat()).coerceIn(0f, 1f) else 0f

private fun percent(fraction: Float): String = "${(fraction * 100).toInt()}%"

private fun batteryLabel(context: Context): String {
    val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        ?: return "Tidak tersedia"
    val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
    val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
    if (level < 0 || scale <= 0) return "Tidak tersedia"
    val pct = level * 100 / scale
    val status = when (intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)) {
        BatteryManager.BATTERY_STATUS_CHARGING -> "mengisi daya"
        BatteryManager.BATTERY_STATUS_FULL -> "penuh"
        BatteryManager.BATTERY_STATUS_DISCHARGING -> "memakai daya"
        BatteryManager.BATTERY_STATUS_NOT_CHARGING -> "tidak mengisi daya"
        else -> null
    }
    val tempTenths = intent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Int.MIN_VALUE)
    val temp = if (tempTenths != Int.MIN_VALUE) " · ${"%.1f".format(tempTenths / 10f)}°C" else ""
    return if (status != null) "$pct% ($status)$temp" else "$pct%$temp"
}

private fun uptimeLabel(): String {
    val totalMinutes = SystemClock.elapsedRealtime() / 60_000
    val days = totalMinutes / (24 * 60)
    val hours = (totalMinutes % (24 * 60)) / 60
    val minutes = totalMinutes % 60
    return when {
        days > 0 -> "$days hari $hours jam"
        hours > 0 -> "$hours jam $minutes menit"
        else -> "$minutes menit"
    }
}
