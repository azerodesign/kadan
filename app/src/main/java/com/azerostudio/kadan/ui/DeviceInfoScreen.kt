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
import android.view.WindowManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.material3.LinearProgressIndicator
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
import java.util.TimeZone
import kotlinx.coroutines.delay
import com.azerostudio.kadan.ui.theme.KadanIcons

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
    val battery = batteryInfo(context)
    val uptime = uptimeLabel()
    @Suppress("DEPRECATION")
    val refreshRate = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        context.display?.refreshRate?.takeIf { it > 0f }
    } else {
        val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager
        windowManager?.defaultDisplay?.refreshRate?.takeIf { it > 0f }
    }
    val timeZone = TimeZone.getDefault()
    val timeZoneLabel = "${timeZone.id} (${timeZone.getDisplayName(false, TimeZone.SHORT)})"
    val locale = Locale.getDefault()
    val languageLabel = "${locale.getDisplayLanguage(locale)} (${locale.toLanguageTag()})"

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
        appendLine("Baterai: ${battery.summary}")
        appendLine("Waktu nyala: $uptime")
        appendLine("Zona waktu: $timeZoneLabel")
        appendLine("Bahasa: $languageLabel")
        appendLine("Resolusi: ${display.widthPixels} × ${display.heightPixels} piksel")
        appendLine("Kerapatan: ${display.densityDpi} dpi")
        if (refreshRate != null) appendLine("Refresh rate: ${"%.0f".format(refreshRate)} Hz")
        appendLine("Penyimpanan internal: ${Formatter.formatFileSize(context, storageUsed)} terpakai dari ${Formatter.formatFileSize(context, storage.totalBytes)}")
    }.trim()

    Dialog(onDismissRequest = onBack, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(
                modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.size(48.dp).semantics { contentDescription = "Kembali" }
                    ) {
                        Icon(painterResource(KadanIcons.ArrowLeft.solid), contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
                    }
                    Column(Modifier.weight(1f).padding(start = 4.dp)) {
                        Text("Info device", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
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
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    Modifier.size(44.dp).clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.18f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        painterResource(R.drawable.ic_kadan_smartphone), null,
                                        Modifier.size(24.dp),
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
                                HeroChip("RAM ${Formatter.formatFileSize(context, memory.totalMem)}")
                                HeroChip("Sisa ${Formatter.formatFileSize(context, storage.availableBytes)}")
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                HeroChip("${display.widthPixels} × ${display.heightPixels}")
                                HeroChip(chipset)
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.25f))
                            UsageBar(
                                label = "RAM terpakai",
                                fraction = ramFraction,
                                detail = "${Formatter.formatFileSize(context, ramUsed)} dari ${Formatter.formatFileSize(context, memory.totalMem)} · tersedia ${Formatter.formatFileSize(context, memory.availMem)}"
                            )
                            UsageBar(
                                label = "Penyimpanan terpakai",
                                fraction = storageFraction,
                                detail = "${Formatter.formatFileSize(context, storageUsed)} dari ${Formatter.formatFileSize(context, storage.totalBytes)} · tersedia ${Formatter.formatFileSize(context, storage.availableBytes)}"
                            )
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
                    modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(painterResource(R.drawable.ic_dev_copy), null, Modifier.size(20.dp))
                    Spacer(Modifier.size(8.dp))
                    Text(
                        if (copied) "Tersalin" else "Salin spesifikasi",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                AnimatedVisibility(visible = entered, enter = statEnterTransition(80)) {
                    InfoSection(
                        "Perangkat", R.drawable.ic_kadan_smartphone,
                        listOf(
                            InfoItem(R.drawable.ic_dev_brand, "Merek", manufacturer),
                            InfoItem(R.drawable.ic_dev_model, "Model", clean(Build.MODEL)),
                            InfoItem(R.drawable.ic_dev_name, "Nama perangkat", clean(Build.DEVICE)),
                            InfoItem(R.drawable.ic_dev_board, "Board", clean(Build.BOARD))
                        )
                    )
                }
                AnimatedVisibility(visible = entered, enter = statEnterTransition(160)) {
                    InfoSection(
                        "Sistem", R.drawable.ic_dev_system,
                        buildList {
                            add(InfoItem(R.drawable.ic_dev_android, "Android", "${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})"))
                            add(InfoItem(R.drawable.ic_dev_shield, "Patch keamanan", clean(Build.VERSION.SECURITY_PATCH)))
                            add(InfoItem(R.drawable.ic_dev_build, "Build", clean(Build.DISPLAY)))
                            add(InfoItem(R.drawable.ic_dev_system, "Kernel", clean(System.getProperty("os.version"))))
                            add(InfoItem(R.drawable.ic_dev_arch, "Arsitektur", Build.SUPPORTED_ABIS.joinToString(" · ")))
                            add(InfoItem(KadanIcons.Session.solid, "Waktu nyala", uptime))
                            add(InfoItem(R.drawable.ic_dev_arch, "Zona waktu", timeZoneLabel))
                            add(InfoItem(R.drawable.ic_dev_name, "Bahasa", languageLabel))
                        }
                    )
                }
                AnimatedVisibility(visible = entered, enter = statEnterTransition(240)) {
                    InfoSection(
                        "Performa", R.drawable.ic_dev_perf,
                        buildList {
                            add(InfoItem(R.drawable.ic_dev_chip, "Chipset", chipset))
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                add(InfoItem(R.drawable.ic_dev_factory, "Produsen chipset", clean(Build.SOC_MANUFACTURER)))
                            }
                            add(InfoItem(R.drawable.ic_dev_cpu, "Prosesor", "${Runtime.getRuntime().availableProcessors()} core tersedia"))
                            add(InfoItem(R.drawable.ic_dev_ram, "RAM total", Formatter.formatFileSize(context, memory.totalMem)))
                            add(InfoItem(R.drawable.ic_dev_ram, "RAM terpakai", "${Formatter.formatFileSize(context, ramUsed)} (${percent(ramFraction)})"))
                            add(InfoItem(R.drawable.ic_dev_ram, "RAM tersedia", Formatter.formatFileSize(context, memory.availMem)))
                        }
                    )
                }
                AnimatedVisibility(visible = entered, enter = statEnterTransition(320)) {
                    InfoSection(
                        "Baterai", R.drawable.ic_dev_battery,
                        buildList {
                            add(InfoItem(R.drawable.ic_dev_battery, "Level", battery.level))
                            add(InfoItem(R.drawable.ic_dev_plug, "Status", battery.status))
                            if (battery.plugged != null) {
                                add(InfoItem(R.drawable.ic_dev_plug, "Sumber daya", battery.plugged))
                            }
                            add(InfoItem(R.drawable.ic_dev_shield, "Kesehatan", battery.health))
                            add(InfoItem(R.drawable.ic_dev_temp, "Suhu", battery.temperature))
                            add(InfoItem(R.drawable.ic_dev_perf, "Tegangan", battery.voltage))
                        }
                    ) {
                        if (battery.levelFraction != null) {
                            LinearProgressIndicator(
                                progress = { battery.levelFraction },
                                modifier = Modifier.fillMaxWidth().height(10.dp)
                                    .clip(RoundedCornerShape(999.dp)),
                                color = MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
                            )
                        }
                    }
                }
                AnimatedVisibility(visible = entered, enter = statEnterTransition(400)) {
                    InfoSection(
                        "Layar & penyimpanan", R.drawable.ic_dev_screen,
                        buildList {
                            add(InfoItem(R.drawable.ic_dev_screen, "Resolusi", "${display.widthPixels} × ${display.heightPixels} piksel"))
                            add(InfoItem(R.drawable.ic_dev_density, "Kerapatan", "${display.densityDpi} dpi · ${"%.1f".format(display.density)}×"))
                            add(
                                InfoItem(
                                    R.drawable.ic_dev_screen, "Refresh rate",
                                    refreshRate?.let { "${"%.0f".format(it)} Hz" } ?: "Tidak tersedia"
                                )
                            )
                            add(InfoItem(R.drawable.ic_dev_storage, "Penyimpanan internal", Formatter.formatFileSize(context, storage.totalBytes)))
                            add(InfoItem(R.drawable.ic_dev_storage, "Terpakai", "${Formatter.formatFileSize(context, storageUsed)} (${percent(storageFraction)})"))
                            add(InfoItem(R.drawable.ic_dev_storage, "Tersedia", Formatter.formatFileSize(context, storage.availableBytes)))
                        }
                    )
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
private fun UsageBar(label: String, fraction: Float, detail: String) {
    val animated by animateFloatAsState(
        targetValue = fraction.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 400),
        label = "usageBar"
    )
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                label,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                percent(fraction),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.End
            )
        }
        LinearProgressIndicator(
            progress = { animated },
            modifier = Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(999.dp)),
            color = MaterialTheme.colorScheme.onPrimary,
            trackColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.25f)
        )
        Text(
            detail,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
        )
    }
}

private data class InfoItem(val iconRes: Int, val label: String, val value: String)

@Composable
private fun InfoSection(
    title: String,
    iconRes: Int,
    rows: List<InfoItem>,
    headerExtra: @Composable () -> Unit = {}
) {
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
            headerExtra()
            rows.forEachIndexed { index, item ->
                if (index > 0) {
                    HorizontalDivider(
                        modifier = Modifier.padding(start = 42.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                    )
                }
                InfoRow(item.iconRes, item.label, item.value)
            }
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

private data class BatteryInfo(
    val level: String,
    val levelFraction: Float?,
    val status: String,
    val plugged: String?,
    val health: String,
    val temperature: String,
    val voltage: String,
    val summary: String
)

private fun batteryInfo(context: Context): BatteryInfo {
    val unavailable = BatteryInfo(
        "Tidak tersedia", null, "Tidak tersedia", null,
        "Tidak tersedia", "Tidak tersedia", "Tidak tersedia", "Tidak tersedia"
    )
    val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        ?: return unavailable
    val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
    val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
    val pct = if (level >= 0 && scale > 0) level * 100 / scale else null
    val status = when (intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)) {
        BatteryManager.BATTERY_STATUS_CHARGING -> "Mengisi daya"
        BatteryManager.BATTERY_STATUS_FULL -> "Penuh"
        BatteryManager.BATTERY_STATUS_DISCHARGING -> "Memakai daya"
        BatteryManager.BATTERY_STATUS_NOT_CHARGING -> "Tidak mengisi daya"
        else -> "Tidak tersedia"
    }
    val plugged = when (intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0)) {
        BatteryManager.BATTERY_PLUGGED_AC -> "Adaptor AC"
        BatteryManager.BATTERY_PLUGGED_USB -> "USB"
        BatteryManager.BATTERY_PLUGGED_WIRELESS -> "Nirkabel"
        else -> null
    }
    val health = when (intent.getIntExtra(BatteryManager.EXTRA_HEALTH, -1)) {
        BatteryManager.BATTERY_HEALTH_GOOD -> "Baik"
        BatteryManager.BATTERY_HEALTH_OVERHEAT -> "Terlalu panas"
        BatteryManager.BATTERY_HEALTH_DEAD -> "Mati"
        BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE -> "Tegangan berlebih"
        BatteryManager.BATTERY_HEALTH_COLD -> "Terlalu dingin"
        BatteryManager.BATTERY_HEALTH_UNSPECIFIED_FAILURE -> "Bermasalah"
        else -> "Tidak tersedia"
    }
    val tempTenths = intent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Int.MIN_VALUE)
    val temperature = if (tempTenths != Int.MIN_VALUE) {
        "${"%.1f".format(tempTenths / 10f)}°C"
    } else {
        "Tidak tersedia"
    }
    val voltageMv = intent.getIntExtra(BatteryManager.EXTRA_VOLTAGE, -1)
    val voltage = if (voltageMv > 0) "${"%.2f".format(voltageMv / 1000f)} V" else "Tidak tersedia"
    val levelLabel = pct?.let { "$it%" } ?: "Tidak tersedia"
    val summary = buildString {
        append(levelLabel)
        if (status != "Tidak tersedia") append(" ($status)")
        if (temperature != "Tidak tersedia") append(" · $temperature")
    }
    return BatteryInfo(
        level = levelLabel,
        levelFraction = pct?.let { (it / 100f).coerceIn(0f, 1f) },
        status = status,
        plugged = plugged,
        health = health,
        temperature = temperature,
        voltage = voltage,
        summary = summary
    )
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
