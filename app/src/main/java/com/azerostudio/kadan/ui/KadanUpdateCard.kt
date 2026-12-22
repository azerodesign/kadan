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
                    "Editor Knote dibersihkan: Properti tidak lagi " +
                        "nyampur di atas editor.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                UpdateRow(R.drawable.ic_kadan_info, "Properti Knote jadi bottom sheet", "Editor sekarang langsung judul, meta, isi, dan toolbar. Ketuk ikon info di header buat warna, ikon cover, label, pengingat, gambar, dan metadata — muncul sebagai sheet terpisah, tutup pakai swipe/Selesai/back, isi tidak bergeser")
                UpdateRow(R.drawable.ic_kadan_text, "Tambah tugas mode Teks tetap ada", "Switch Biasa | Teks di atas form Tambah tugas. Tulis \"PR matematika besok jam 7 malam prioritas tinggi\" — tanggal, jam, prioritas, kategori, dan ulangi dibaca otomatis, tampil sebagai chip, dan tetap bisa diubah sebelum Simpan")
                UpdateRow(R.drawable.ic_kadan_focus, "Layar kunci fokus tidak glitch", "Overlay blokir naik dan stabil sebelum aplikasi pilihan kebuka penuh, tanpa kedip launcher dan tanpa naik lagi sesudah kamu menekan tombol keluar")
                UpdateRow(R.drawable.ic_dashboard_timer, "Lebih ringan", "Animasi pulse dan countdown tidak lagi menggambar ulang seluruh layar tiap frame/detik; scroll Knote dan daftar tugas lebih mulus")
                UpdateRow(R.drawable.ic_kadan_notifications, "Mode teks pengingat tetap ada", "Pengingat layar teks penuh senyap dari v2.0.3 tidak berubah — beda dari mode Teks untuk menambah tugas di atas")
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
