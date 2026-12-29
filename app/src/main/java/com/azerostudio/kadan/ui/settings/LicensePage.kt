package com.azerostudio.kadan.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/*
 * Halaman Lisensi (v3.2.3-snapshot.2).
 *
 * Lisensi aplikasi diambil dari LICENSE di repo (MIT, copyright
 * Azero A.K.A aztors). Third-party licenses dibaca dari
 * assets/licenses, yang memang sudah dibundel untuk font dan
 * Font Awesome Free. Tidak ada lisensi yang ditetapkan sendiri
 * di sini — kalau owner memutuskan lain, cukup ganti LICENSE
 * dan halaman ini mengikuti teks yang sama.
 */
@Composable
internal fun LicensePage(onBack: () -> Unit) {
    SettingsSubpage(title = "Lisensi", onBack = onBack) {
        SettingsGroupLabel("Lisensi aplikasi")
        SettingsGroup {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("MIT License", fontWeight = FontWeight.Bold)
                Text(
                    "Copyright (c) 2026 Azero A.K.A aztors",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    "Izin diberikan gratis kepada siapa pun yang memperoleh salinan " +
                        "perangkat lunak ini untuk menggunakan, menyalin, memodifikasi, " +
                        "menggabungkan, menerbitkan, mendistribusikan, mensublisensikan, " +
                        "dan/atau menjual salinannya, dengan syarat pemberitahuan hak cipta " +
                        "dan izin ini disertakan pada semua salinan.",
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    "Teks lengkap: LICENSE pada repo.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        SettingsGroupLabel("Third-party")
        SettingsGroup {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                LicenseEntry(
                    "Flame animation · Vladimir Gashenko",
                    "Lottie Simple License (FL 9.13.21) · LottieFiles. Animasi dan adaptasi warna menggunakan lisensi yang sama. Teks lengkap tersedia di assets/licenses/Flame-Lottie.txt."
                )
                LicenseEntry(
                    "Font Awesome Free 6.7.2",
                    "Ikon solid dan regular. Lisensi CC BY 4.0 (ikon), SIL OFL 1.1 (font), MIT (kode)."
                )
                LicenseEntry(
                    "Fredoka",
                    "Tipografi heading dan angka besar. SIL Open Font License 1.1."
                )
                LicenseEntry(
                    "Manrope",
                    "Tipografi antarmuka. SIL Open Font License 1.1."
                )
                LicenseEntry(
                    "Sentient",
                    "Tipografi editor dan bacaan Knote. Fontshare Free Font License."
                )
                LicenseEntry(
                    "Jetpack Compose, Room, DataStore",
                    "AndroidX, lisensi Apache License 2.0."
                )
                Text(
                    "Teks lisensi lengkap dibundel di assets/licenses dalam aplikasi.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun LicenseEntry(name: String, detail: String) {
    Column {
        Text(name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
        Text(
            detail,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.fillMaxWidth()
        )
    }
}
