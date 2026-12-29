package com.azerostudio.kadan.ui.settings

import androidx.compose.foundation.Canvas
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

/*
 * Halaman Statistik Komunitas (v3.2.3-snapshot.2).
 *
 * Yang ditampilkan hanya angka yang benar-benar bisa diukur dari
 * sumber publik: jumlah unduhan APK di GitHub Releases. Active
 * users (MAU) TIDAK ditampilkan sebagai angka karena belum ada
 * backend analytics opt-in; statusnya "belum tersedia" beserta
 * catatan kebutuhan backend. Tidak ada angka palsu.
 */
@Composable
internal fun CommunityPage(onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var state by remember { mutableStateOf<CommunityStats?>(null) }
    var refreshing by remember { mutableStateOf(false) }

    var report by remember { mutableStateOf(CommunityReport("Memeriksa Supabase…")) }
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
        scope.launch { report = Telemetry.report(context, force) }
        state = CommunityStatsRepository.load(context, forceRefresh = force)
        refreshing = false
    }

    LaunchedEffect(Unit) { load(false) }

    val ready = state as? CommunityStats.Ready
    val unavailable = state as? CommunityStats.Unavailable

    SettingsSubpage(title = "Statistik Komunitas", onBack = onBack) {
        SettingsGroupLabel("Unduhan")
        SettingsGroup {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                when {
                    state == null -> Text("Memuat…", style = MaterialTheme.typography.bodyMedium)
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
                Text(report.status, fontWeight = FontWeight.Bold)
                Text("Unduhan berbeda dari pengguna aktif. Aktivitas hanya menghitung instalasi yang ikut serta, berdasarkan hari UTC.",
                    style = MaterialTheme.typography.bodySmall)
                report.data?.let { data ->
                    listOf("dau" to "Hari ini · DAU", "wau" to "7 hari · WAU",
                        "mau" to "30 hari · MAU", "unique90" to "Instalasi unik · 90 hari"
                    ).forEach { (key, label) ->
                        Row(Modifier.fillMaxWidth()) {
                            Text(label, Modifier.weight(1f))
                            Text(data.optString(key, "—"), fontWeight = FontWeight.Bold)
                        }
                    }
                    val days = data.optJSONArray("days")
                    if (days != null && days.length() == 30) {
                        val values = List(30) { days.optInt(it) }
                        val peak = values.maxOrNull() ?: 0
                        val accent = MaterialTheme.colorScheme.primary
                        Text("30 hari terakhir · puncak $peak")
                        Canvas(Modifier.fillMaxWidth().height(92.dp).semantics {
                            contentDescription = "Instalasi aktif per hari, terlama ke terbaru: " + values.joinToString()
                        }) {
                            val step = size.width / values.size
                            values.forEachIndexed { i, v ->
                                val h = size.height * v / peak.coerceAtLeast(1)
                                drawRect(accent, Offset(i * step, size.height - h), Size(step * .74f, h))
                            }
                        }
                    }
                    data.optJSONArray("distribution")?.let { rows ->
                        for (i in 0 until minOf(rows.length(), 20)) {
                            val row = rows.optJSONObject(i) ?: continue
                            Text(row.optString("version") + " · " + row.optString("channel") +
                                " · " + row.optString("total") + " instalasi", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    Text("Pembaruan " + data.optString("as_of"), style = MaterialTheme.typography.labelSmall)
                }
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
                Text("Saat dipakai, Kadan mengirim ID acak, bukti instalasi, versi dan kanal aplikasi maksimal sekali per hari ke Supabase. Isi tugas dan Knote tetap lokal. Riwayat harian disimpan 30 hari, instalasi hingga 90 hari tanpa aktivitas.",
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
                    "Angka unduhan dibaca dari endpoint publik GitHub, di-cache 6 jam " +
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
