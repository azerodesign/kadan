package com.azerostudio.kadan.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.azerostudio.kadan.R
import com.azerostudio.kadan.BuildConfig

@Composable
internal fun KadanUpdateCard(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Box(
                Modifier.size(46.dp).clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_kadan_notifications),
                    contentDescription = null,
                    modifier = Modifier.size(26.dp),
                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        },
        title = { Text("Kadan v${BuildConfig.VERSION_NAME}", fontWeight = FontWeight.ExtraBold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Mode pengingat sekarang tiga: Notifikasi saja, Mode teks " +
                        "(layar teks penuh senyap), dan Alarm suara.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                UpdateRow(R.drawable.ic_kadan_text, "Mode teks", "Pilih di Tambah/edit tugas: saat jatuh tempo tampil teks layar penuh (judul besar + catatan) tanpa suara alarm, tombol Selesai dan Tunda 5/10 menit")
                UpdateRow(R.drawable.ic_kadan_alarm, "Alarm suara", "Mode pengingat baru per tugas: layar alarm penuh + bunyi berulang, tombol Selesai dan Tunda 5/10 menit. Default tetap notifikasi biasa")
                UpdateRow(R.drawable.ic_cat_grid, "Kategori lebih banyak", "Client, Pribadi, Kesehatan, Ibadah, Belanja, dan Lainnya — masing-masing ikon vektor + warna aksen")
                UpdateRow(R.drawable.ic_cat_repeat, "Ulangi lebih variatif", "Hari kerja (Sen-Jum), tiap 2 hari, tiap 3 hari, dan bulanan, selain harian/mingguan")
                UpdateRow(R.drawable.ic_dashboard_timer, "Set jam pengingat jelas", "Jam terpilih tampil sebagai jam WIB, bisa diganti atau dihapus; pilih Alarm suara langsung membuka pemilih jam")
                UpdateRow(R.drawable.ic_kadan_visibility, "Animasi lebih ringan", "Durasi transisi dipendekkan supaya tidak terasa lag; toggle Kurangi animasi tetap dihormati")
            }
        },
        confirmButton = {
            Button(onClick = onDismiss, modifier = Modifier.fillMaxWidth().heightIn(min = 40.dp)) {
                Text("Mulai pakai Kadan")
            }
        },
        shape = RoundedCornerShape(24.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    )
}

@Composable
private fun UpdateRow(icon: Int, title: String, subtitle: String) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier.size(34.dp).clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painterResource(icon),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(19.dp)
                )
            }
            Column(Modifier.padding(start = 10.dp)) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
