package com.azerostudio.kadan.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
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
            DownsampledImage(
                resId = R.drawable.kadan_brand_logo,
                contentDescription = "Logo Kadan Ember",
                modifier = Modifier.size(52.dp).clip(RoundedCornerShape(14.dp)),
                targetPx = 192
            )
        },
        title = { Text("Kadan v${BuildConfig.VERSION_NAME}", fontWeight = FontWeight.ExtraBold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Ember Refinement: Home lebih ringkas, swipe antarhalaman mengikuti jari, dan Mode Chat makin natural — tetap offline.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                UpdateRow(
                    R.drawable.ic_kadan_checklist,
                    "Home 3 bagian",
                    "Ringkasan hari ini, tugas berikutnya, dan timeline kronologis dengan checkbox. Tidak ada info berulang; statistik Knote pindah ke halaman Knote."
                )
                UpdateRow(R.drawable.ic_kadan_chat, "Swipe fluid + Mode Chat", "Geser Home, Semua tugas, Kalender, Knote, dan Sesi fokus mengikuti jari. Mode Chat offline rule-based: draft interaktif, klarifikasi jam ambigu (pagi/malam), riwayat lokal.")
                UpdateRow(R.drawable.ic_kadan_flame, "Streak konsisten", "Indikator streak Home dan kartu streak memakai satu sumber kebenaran yang sama. Data lama tetap utuh, update tanpa uninstall.")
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
