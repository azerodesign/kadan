package com.azerostudio.kadan.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.azerostudio.kadan.R

@Composable
internal fun AccessOnboarding(
    notificationsGranted: Boolean,
    exactAlarmGranted: Boolean,
    overlayGranted: Boolean,
    accessibilityGranted: Boolean,
    onNotifications: () -> Unit,
    onExactAlarm: () -> Unit,
    onOverlay: () -> Unit,
    onAccessibility: () -> Unit,
    onOpenAppInfo: () -> Unit,
    onContinue: () -> Unit
) {
    val allGranted = notificationsGranted && exactAlarmGranted && overlayGranted && accessibilityGranted
    Surface(color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Text("Siapkan Kadan", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Text(
                "Aktifkan akses ini agar pengingat tepat waktu dan aplikasi pilihanmu diblokir selama sesi fokus. " +
                    "Aksesibilitas hanya untuk blokir aplikasi saat Fokus — tanpa itu pun Kadan tetap bisa dipakai, " +
                    "dan kamu selalu bisa lanjut sekarang lalu mengaturnya nanti di Pengaturan.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(16.dp))
    AccessStep(R.drawable.ic_kadan_notifications, "Notifikasi", "Menampilkan pengingat dan tanda sesi selesai.", notificationsGranted, onNotifications)
    AccessStep(R.drawable.ic_kadan_alarm, "Alarm & pengingat", "Menjadwalkan pengingat tugas dan akhir sesi tepat waktu.", exactAlarmGranted, onExactAlarm)
    AccessStep(R.drawable.ic_kadan_layers, "Tampil di atas aplikasi lain", "Menutupi aplikasi yang kamu pilih saat sesi fokus.", overlayGranted, onOverlay)
    AccessStep(R.drawable.ic_kadan_accessibility, "Aksesibilitas Kadan", "Mengenali nama paket aplikasi yang sedang dibuka. Kadan tidak membaca isi layar.", accessibilityGranted, onAccessibility)
            if (!accessibilityGranted) {
                Card(
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
                ) {
                    Column(Modifier.padding(12.dp)) {
                        Text(
                            "Xiaomi/HyperOS dapat membatasi aksesibilitas untuk APK yang dipasang dari luar Play Store. Jika muncul ‘Aplikasi ditolak aksesnya’ atau ‘Dikontrol oleh Setelan Terbatas’, buka Info aplikasi Kadan, tekan menu tiga titik, lalu pilih Izinkan setelan terbatas. Setelah itu, coba aktifkan Fokus Kadan lagi. Kalau toggle sudah nyala tapi tertulis ‘Layanan ini tidak berfungsi’, matikan toggle Fokus Kadan lalu nyalakan lagi — itu yang mengikat ulang layanannya setelah update APK.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        TextButton(onClick = onOpenAppInfo) { Text("Buka Info aplikasi Kadan") }
                    }
                }
            }
            if (!notificationsGranted || !exactAlarmGranted) {
                Card(
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                ) {
                    Text(
                        "Notifikasi/Alarm belum aktif: pengingat mungkin tidak muncul atau tidak tepat waktu. " +
                            "Kamu tetap bisa lanjut sekarang dan mengaktifkannya nanti di Pengaturan.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            // Selalu bisa ditekan: setup tidak pernah mengunci user di layar
            // ini, termasuk saat HyperOS menolak aksesibilitas. Pilihan
            // lanjut disimpan pemanggil (SharedPreferences), jadi layar ini
            // hanya muncul sekali, bukan tiap aplikasi dibuka.
            Button(onClick = onContinue, modifier = Modifier.fillMaxWidth()) {
                Text(
                    when {
                        allGranted -> "Mulai"
                        !accessibilityGranted -> "Lanjut tanpa aksesibilitas"
                        else -> "Lanjut"
                    }
                )
            }
            if (!allGranted) {
                TextButton(onClick = onContinue, modifier = Modifier.fillMaxWidth()) {
                    Text("Nanti saja")
                }
            }
        }
    }
}

@Composable
private fun AccessStep(icon: Int, title: String, description: String, granted: Boolean, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 12.dp, top = 10.dp, end = 4.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier.size(36.dp).clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painterResource(icon), null,
                    Modifier.size(20.dp),
                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
            Column(Modifier.weight(1f).padding(start = 10.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(3.dp))
                Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (granted) {
                Icon(
                    painterResource(R.drawable.ic_dashboard_check),
                    contentDescription = "Aktif",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp).padding(end = 2.dp)
                )
            }
            TextButton(onClick = onClick) { Text(if (granted) "Aktif" else "Atur") }
        }
    }
}
