package com.azerostudio.kadan.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.azerostudio.kadan.BuildConfig
import com.azerostudio.kadan.ui.UpdateSection
import com.azerostudio.kadan.ui.theme.KadanIcons
import com.azerostudio.kadan.update.ReleaseChannel

@Composable
internal fun UpdatePage(onBack: () -> Unit) {
    val context = LocalContext.current
    var channel by remember { mutableStateOf(ReleaseChannel.read(context)) }
    var automaticChecks by remember { mutableStateOf(ReleaseChannel.automaticChecksEnabled(context)) }
    SettingsSubpage(
        title = "Pembaruan Kadan",
        subtitle = "Versi terpasang ${BuildConfig.VERSION_NAME} · build ${BuildConfig.VERSION_CODE}",
        onBack = onBack
    ) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SettingsGroupLabel("Release channel")
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ReleaseChannel.entries.forEach { option ->
                    FilterChip(
                        selected = channel == option,
                        onClick = {
                            channel = option
                            ReleaseChannel.save(context, option)
                        },
                        label = { Text(option.label) }
                    )
                }
            }
            Text(
                when (channel) {
                    ReleaseChannel.STABLE -> "Stable adalah channel bawaan. Hanya rilis stabil yang akan ditawarkan."
                    ReleaseChannel.RC -> "Release Candidate menyertakan RC yang lebih baru dan rilis Stable."
                    ReleaseChannel.SNAPSHOT -> "Snapshot menyertakan build eksperimen, RC, dan Stable."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            SettingsGroupLabel("Pemeriksaan otomatis")
            SettingsGroup {
                SettingsToggleRow(
                    icon = KadanIcons.Info.solid,
                    title = "Periksa update di latar belakang",
                    subtitle = "Cek berkala sekitar setiap 6 jam pada channel yang dipilih.",
                    checked = automaticChecks,
                    onCheckedChange = { enabled ->
                        automaticChecks = enabled
                        ReleaseChannel.saveAutomaticChecks(context, enabled)
                    }
                )
            }
            SettingsGroupLabel("Pemeriksaan dan instalasi")
            androidx.compose.runtime.key(channel) { UpdateSection(channel) }
            Text(
                "APK diperiksa package ID, versi, versionCode, dan sertifikat sebelum installer Android dibuka. Android meminta konfirmasi instalasi.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
