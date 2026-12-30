package com.azerostudio.kadan.ui.settings

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.azerostudio.kadan.BuildConfig
import com.azerostudio.kadan.R
import com.azerostudio.kadan.ui.theme.LocalAppearance

/*
 * Halaman Tentang Kadan (v3.2.3-snapshot.2).
 *
 * Semua isi di sini berasal dari fakta yang bisa dicek di repo:
 * README (tujuan produk, arsitektur), CHANGELOG.md (versi), dan
 * git history. Tidak ada sejarah, klaim, atau info developer yang
 * dikarang. Kalau sebuah fakta belum ada di repo, tidak ditulis.
 */
@Composable
internal fun AboutKadanPage(onBack: () -> Unit) {
    SettingsSubpage(title = "Tentang Kadan", onBack = onBack) {
        IdentityCard()

        SettingsGroupLabel("Filosofi")
        SettingsGroup {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Kadan dibuat untuk satu masalah: lupa apa yang harus " +
                        "dikerjakan hari itu. Bukan daftar tugas pasif yang harus " +
                        "dibuka dulu baru ingat, tapi pengingat yang datang sendiri.",
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    "Karena itu semuanya lokal: tanpa login, tanpa sinkronisasi, " +
                        "tanpa iklan. Data tugas dan knote tidak meninggalkan perangkat.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        SettingsGroupLabel("Sejarah pengembangan")
        SettingsGroup {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                TimelineItem("25 Okt 2026", "Kadan dimulai sebagai Disela, 100% Kotlin + Jetpack Compose.")
                TimelineItem("1 Nov 2026", "Terpasang di perangkat nyata; tema mulai dirombak.")
                TimelineItem("23 Des 2026", "Nama menjadi Kadan, paket com.azerostudio.kadan.")
                TimelineItem("28 Des 2026", "Ember Polish: tipografi, Font Awesome, koreksi warna, splash.")
            }
        }

        SettingsGroupLabel("Fitur utama")
        SettingsGroup {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                FeatureLine("Pengingat tugas dengan alarm atau notifikasi")
                FeatureLine("Sesi fokus + blokir aplikasi pilihan")
                FeatureLine("Knote markdown dengan wikilink [[…]] dan lampiran")
                FeatureLine("Streak harian dengan freeze dan heatmap")
                FeatureLine("Widget layar utama tanpa backend")
            }
        }

        SettingsGroupLabel("Developer")
        SettingsGroup {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("AzeroStudio", fontWeight = FontWeight.Bold)
                Text(
                    "Paket com.azerostudio.kadan · 100% Kotlin · Repo publik di GitHub",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        SettingsGroupLabel("Changelog")
        SettingsGroup {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ChangelogLine("3.2.3-snapshot", "Ember Polish: splash, pengaturan, knote ringkas, api evolusi.")
                ChangelogLine("3.2.2", "Navigasi pager satu sumber state, Room 7→8 lampiran knote.")
                ChangelogLine("3.2.1", "Koreksi palet Ember, brown tint dibuang.")
                ChangelogLine("3.2.0", "Timeline + bento, editor minimal, maskot baru.")
                Text(
                    "Riwayat lengkap ada di CHANGELOG.md pada repo.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        SettingsGroupLabel("Tautan")
        SettingsGroup {
            SettingsNavRow(
                icon = R.drawable.fa_link_solid,
                title = "GitHub Kadan",
                subtitle = "github.com/azerodesign/kadan",
                onClick = { onBack() }
            )
        }
        Text(
            "Versi ${BuildConfig.VERSION_NAME} · build ${BuildConfig.VERSION_CODE}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
        )
    }
}

@Composable
private fun IdentityCard() {
    val palette = LocalAppearance.current

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                Modifier.size(92.dp).clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            listOf(
                                palette.Accent.copy(alpha = 0.30f),
                                MaterialTheme.colorScheme.surfaceContainer
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    colorFilter = palette.artFilter,
                painter = painterResource(R.drawable.kadan_logo_mark),
                    contentDescription = "Logo Kadan",
                    modifier = Modifier.size(62.dp)
                )
            }
            Text("Kadan", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold)
            Text(
                "Pengingat tugas & sesi fokus",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
            ) {
                Text(
                    "v${BuildConfig.VERSION_NAME}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Image(
                    colorFilter = palette.artFilter,
                painter = painterResource(R.drawable.kadan_pose_waving),
                    contentDescription = "Maskot Kadan",
                    modifier = Modifier.size(56.dp).clip(RoundedCornerShape(14.dp))
                )
                Text(
                    "Maskot Kadan menemani empty state, onboarding, dan perayaan — bukan menghiasi setiap baris tugas.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun TimelineItem(date: String, text: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            date,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.width(86.dp)
        )
        Text(text, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun FeatureLine(text: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("•", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
        Text(text, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun ChangelogLine(version: String, text: String) {
    Column {
        Text(version, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        Text(
            text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
