package com.azerostudio.kadan.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.windowInsetsPadding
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

/*
 * Onboarding instalasi baru: hanya dua izin yang menentukan pengingat
 * pertama benar-benar muncul — notifikasi + alarm tepat waktu.
 * Aksesibilitas + tampil di atas aplikasi lain TIDAK diminta di sini;
 * keduanya diminta saat pengguna memilih blokir aplikasi di Fokus
 * (FocusSessionScreen / FocusSettings), lengkap dengan panduan HyperOS
 * di langkah itu.
 *
 * Tombol Lanjut menempel di footer bawah (di luar area scroll), jadi
 * selalu terlihat pada tampilan awal tanpa scroll, termasuk font besar.
 */
@Composable
internal fun AccessOnboarding(
    notificationsGranted: Boolean,
    exactAlarmGranted: Boolean,
    onNotifications: () -> Unit,
    onExactAlarm: () -> Unit,
    onContinue: () -> Unit
) {
    val allGranted = notificationsGranted && exactAlarmGranted
    Surface(color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier.fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 16.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(top = 20.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    "Siapkan Kadan",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "Dua izin ini yang bikin pengingat pertamamu benar-benar muncul. " +
                        "Sisanya — blokir aplikasi saat Fokus — diminta nanti, " +
                        "pas kamu memilih fitur itu.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(16.dp))
                AccessStep(
                    R.drawable.ic_kadan_notifications,
                    "Notifikasi",
                    "Supaya pengingat tampil di HP kamu. Tanpa ini, pengingat tersimpan tapi tidak muncul.",
                    notificationsGranted,
                    onNotifications
                )
                AccessStep(
                    R.drawable.ic_kadan_alarm,
                    "Alarm tepat waktu",
                    "Supaya pengingat bunyi pas jamnya. Tanpa ini, pengingat bisa muncul terlambat.",
                    exactAlarmGranted,
                    onExactAlarm
                )
                if (!allGranted) {
                    Card(
                        modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer
                        )
                    ) {
                        Text(
                            "Belum aktif pun kamu tetap bisa lanjut dan pasang pengingat " +
                                "pertama — Kadan akan bilang terus terang kalau pengingatnya " +
                                "belum siap muncul, dan izinnya bisa diaktifkan kapan saja " +
                                "di Pengaturan.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }
            // Footer tetap: Lanjut selalu terlihat tanpa scroll dan
            // selalu bisa ditekan — setup tidak pernah mengunci
            // pengguna di layar ini. Pilihan lanjut disimpan pemanggil
            // (SharedPreferences), jadi layar ini hanya muncul sekali.
            Column(Modifier.padding(bottom = 16.dp)) {
                Button(
                    onClick = onContinue,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)
                ) {
                    Text(if (allGranted) "Mulai" else "Lanjut")
                }
                if (!allGranted) {
                    TextButton(
                        onClick = onContinue,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Text("Nanti saja")
                    }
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
            TextButton(onClick = onClick, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(if (granted) "Aktif" else "Atur")
            }
        }
    }
}
