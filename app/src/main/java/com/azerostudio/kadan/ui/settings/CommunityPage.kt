package com.azerostudio.kadan.ui.settings

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Slider
import java.time.OffsetDateTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt
import org.json.JSONObject
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Switch
import androidx.compose.material3.TextButton
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.azerostudio.kadan.community.Telemetry
import com.azerostudio.kadan.community.CommunityReport
import com.azerostudio.kadan.community.Consent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.azerostudio.kadan.R
import com.azerostudio.kadan.community.CommunityStats
import com.azerostudio.kadan.community.CommunityStatsRepository
import com.azerostudio.kadan.ui.theme.KadanIcons
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.launch

@Composable
internal fun CommunityPage(onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var state by remember { mutableStateOf<CommunityStats?>(null) }
    var refreshing by remember { mutableStateOf(false) }

    var report by remember { mutableStateOf(CommunityReport("Memuat aktivitas…")) }
    var consent by remember { mutableStateOf(Consent()) }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }

    fun change(value: Boolean?) {
        busy = true
        scope.launch {
            message = try {
                Telemetry.change(context, value, eraseData = value == null)
                if (value == null) "Data instalasi dihapus." else ""
            } catch (_: Exception) {
                "Permintaan gagal. Coba lagi setelah terhubung."
            }
            runCatching { Telemetry.consent(context) }.onSuccess { consent = it }
            busy = false
            if (value == null) report = Telemetry.report(context, true)
        }
    }

    suspend fun load(force: Boolean) {
        refreshing = true
        runCatching { Telemetry.consent(context) }.onSuccess { consent = it }
        try {
            kotlinx.coroutines.coroutineScope {
                launch { report = Telemetry.report(context, force) }
                launch { state = CommunityStatsRepository.load(context, forceRefresh = force) }
            }
        } finally { refreshing = false }
    }

    LaunchedEffect(Unit) { load(false) }

    val ready = state as? CommunityStats.Ready
    val unavailable = state as? CommunityStats.Unavailable

    SettingsSubpage(title = "Statistik Komunitas", onBack = onBack) {
        SettingsGroupLabel("Unduhan")
        SettingsGroup {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                when {
                    state == null -> com.azerostudio.kadan.experience.LoadingRows("Memuat statistik")
                    ready != null -> {
                        Text(
                            NumberFormat.getIntegerInstance(Locale("id", "ID"))
                                .format(ready.downloads.totalDownloads),
                            style = MaterialTheme.typography.displaySmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            "total unduhan APK dari GitHub Releases " +
                                "(${ready.downloads.releasesCounted} rilis · Stable, RC dan Snapshot)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            "Diperbarui ${formatTimestamp(ready.downloads.updatedAtMillis)}" +
                                if (ready.downloads.fromCache) " · dari cache" else "",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    else -> Text(
                        unavailable?.reason ?: "Data belum tersedia",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        SettingsGroupLabel("Aktivitas komunitas")
        SettingsGroup {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (refreshing && report.data == null) com.azerostudio.kadan.experience.LoadingRows("Memuat aktivitas",4) else Text(report.status, fontWeight = FontWeight.Bold)
                Text("Unduhan berbeda dari pengguna aktif. Aktivitas hanya menghitung instalasi yang ikut serta, berdasarkan hari UTC.",
                    style = MaterialTheme.typography.bodySmall)
                report.data?.let { CommunityActivity(it) }
            }
        }
        SettingsGroupLabel("Privasi")
        SettingsGroup {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Bagikan aktivitas", Modifier.weight(1f))
                    Switch(checked = consent.enabled, enabled = !busy && (Telemetry.configured || consent.enabled),
                        modifier = Modifier.semantics { contentDescription = "Bagikan aktivitas" },
                        onCheckedChange = { change(it) })
                }
                Text("Saat dipakai, Kadan mengirim ID acak, bukti instalasi, versi dan kanal aplikasi maksimal sekali per hari ke layanan statistik. Isi tugas dan Knote tetap lokal. Riwayat harian disimpan 30 hari, instalasi hingga 90 hari tanpa aktivitas.",
                    style = MaterialTheme.typography.bodySmall)
                if (consent.canErase) {
                    TextButton(enabled = !busy, onClick = { change(null) }) {
                        Text("Nonaktifkan dan hapus data aktivitas")
                    }
                }
                if (message.isNotBlank()) Text(message)
            }
        }

        SettingsGroupLabel("Sumber data")
        SettingsGroup {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    "Angka unduhan dibaca dari GitHub dan disimpan selama 6 jam " +
                        "supaya halaman ini tidak memanggil API setiap kali dibuka.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Surface(
                    onClick = { scope.launch { load(true) } },
                    enabled = !refreshing,
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        if (refreshing) "Memuat ulang…" else "Muat ulang statistik",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)
                    )
                }
            }
        }
    }
}

private fun formatTimestamp(millis: Long): String {
    if (millis <= 0L) return "belum pernah"
    val fmt = SimpleDateFormat("d MMM yyyy HH:mm", Locale("id", "ID"))
    return fmt.format(Date(millis))
}

@Composable
private fun CommunityActivity(data: JSONObject) {
    val stamp = runCatching { OffsetDateTime.parse(data.getString("as_of")).toInstant() }.getOrNull()
    val numbers = NumberFormat.getIntegerInstance(Locale("id", "ID"))
    val metrics = listOf(
        "dau" to "Hari ini · DAU", "wau" to "7 hari · WAU",
        "mau" to "30 hari · MAU", "unique90" to "Instalasi unik · 90 hari"
    )
    metrics.chunked(2).forEach { pair ->
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            pair.forEach { (key, title) ->
                Surface(Modifier.weight(1f), shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                    Column(Modifier.padding(12.dp)) {
                        Text(title, style = MaterialTheme.typography.labelMedium)
                        Text(if (data.isNull(key)) "—" else numbers.format(data.optLong(key)),
                            style = MaterialTheme.typography.displaySmall)
                    }
                }
            }
        }
    }
    val days = data.optJSONArray("days")
    if (days != null && days.length() == 30 && stamp != null) {
        var window by remember { mutableStateOf(7) }
        var selected by remember(window, stamp) { mutableStateOf(window - 1) }
        val values = List(window) { days.getInt(30 - window + it) }
        val peak = (values.maxOrNull() ?: 0).coerceAtLeast(1)
        val accent = MaterialTheme.colorScheme.primary
        val muted = MaterialTheme.colorScheme.onSurfaceVariant
        val end = stamp.atOffset(ZoneOffset.UTC).toLocalDate()
        val formatter = DateTimeFormatter.ofPattern("d MMM", Locale("id", "ID"))
        fun date(i: Int) = end.minusDays((window - 1 - i).toLong()).format(formatter)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(7, 30).forEach { n ->
                FilterChip(window == n, { window = n }, { Text("$n hari") })
            }
        }
        val reading = date(selected) + " UTC · " + numbers.format(values[selected]) + " aktif"
        Text(reading, fontWeight = FontWeight.Bold)
        Text(numbers.format(peak), style = MaterialTheme.typography.labelSmall)
        Canvas(Modifier.fillMaxWidth().height(96.dp).semantics { contentDescription = reading }
            .pointerInput(window) {
                detectTapGestures { point ->
                    selected = (point.x / size.width * window).toInt().coerceIn(0, window - 1)
                }
            }) {
            val step = size.width / window
            for (i in 0..2) {
                val y = size.height * i / 2
                drawLine(muted.copy(alpha = .24f), Offset(0f, y), Offset(size.width, y))
            }
            values.forEachIndexed { i, count ->
                val h = size.height * count / peak
                drawRect(if (i == selected) accent else muted,
                    Offset((i + .16f) * step, size.height - h), Size(step * .68f, h))
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("0 · " + date(0), style = MaterialTheme.typography.labelSmall)
            Text(date(window - 1), style = MaterialTheme.typography.labelSmall)
        }
        Slider(selected.toFloat(), { selected = it.roundToInt() },
            modifier = Modifier.semantics { contentDescription = reading },
            valueRange = 0f..(window - 1).toFloat(), steps = window - 2)
    }
    data.optJSONArray("distribution")?.let { rows ->
        Text("Versi & kanal · 90 hari", fontWeight = FontWeight.Bold)
        if (rows.length() == 0) Text("Belum ada instalasi yang berpartisipasi.")
        var expanded by remember { mutableStateOf(false) }
        for (index in 0 until if (expanded) rows.length() else minOf(4, rows.length())) {
            val item = rows.optJSONObject(index) ?: continue
            Row(Modifier.fillMaxWidth()) {
                Column(Modifier.weight(1f)) {
                    Text(item.optString("version"))
                    Text(item.optString("channel").uppercase(), style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(numbers.format(item.optLong("total")), style = MaterialTheme.typography.titleMedium)
            }
        }
        if (rows.length() > 4) TextButton(onClick = { expanded = !expanded }) {
            Text(if (expanded) "Ringkas" else "Semua versi")
        }
    }
    stamp?.let { Text("Diperbarui " + formatTimestamp(it.toEpochMilli()), style = MaterialTheme.typography.labelSmall) }
}
