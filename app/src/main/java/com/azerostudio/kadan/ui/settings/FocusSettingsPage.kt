package com.azerostudio.kadan.ui.settings

import androidx.compose.runtime.Composable
import com.azerostudio.kadan.focus.FocusSessions
import com.azerostudio.kadan.ui.FocusSettings

/*
 * Halaman Sesi Fokus (v3.2.3-snapshot.2).
 *
 * Isi sama dengan yang dulu menumpuk di dalam sheet Pengaturan
 * (FocusSettings: aplikasi yang dijeda, akses, mode ketat, dll).
 * Dipindah ke subpage penuh supaya sheet utama ringkas dan
 * pengaturan akses punya ruang baca yang layak.
 */
@Composable
internal fun FocusSettingsPage(
    sessions: FocusSessions,
    exactAlarmGranted: Boolean,
    onOpenExactAlarmSettings: () -> Unit,
    onOpenNotificationSettings: () -> Unit,
    onBack: () -> Unit
) {
    SettingsSubpage(
        title = "Sesi Fokus",
        subtitle = "Aplikasi yang dijeda dan akses yang dibutuhkan",
        onBack = onBack
    ) {
        FocusSettings(
            sessions = sessions,
            exactAlarmGranted = exactAlarmGranted,
            onOpenExactAlarmSettings = onOpenExactAlarmSettings,
            onOpenNotificationSettings = onOpenNotificationSettings
        )
    }
}
