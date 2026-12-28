package com.azerostudio.kadan.ui.settings

import androidx.compose.foundation.layout.Arrangement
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

    suspend fun load(force: Boolean) {
        refreshing = true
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
                                "(${ready.downloads.releasesCounted} rilis berisi APK)",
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

        SettingsGroupLabel("Pengguna aktif")
        SettingsGroup {
            Row(
                Modifier.fillMaxWidth().padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    painterResource(KadanIcons.Info.solid),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Belum tersedia", fontWeight = FontWeight.SemiBold)
                    Text(
                        "Kadan belum punya backend analytics. Untuk menghitung pengguna " +
                            "aktif bulanan dibutuhkan backend anonim dengan opt-in eksplisit. " +
                            "Yang akan dikirim hanya sinyal aktivitas minimal — bukan isi task, " +
                            "isi Knote, identitas pribadi, atau device fingerprint. " +
                            "Jumlah unduhan tidak sama dengan jumlah pengguna aktif.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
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
                        if (refreshing) "Memuat ulang…" else "Muat ulang dari GitHub",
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
