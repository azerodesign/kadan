package com.azerostudio.kadan.ui

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import android.os.StatFs
import android.text.format.Formatter
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.azerostudio.kadan.R
import java.util.Locale

@Composable
internal fun DeviceInfoScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val display = context.resources.displayMetrics
    val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
    val memory = ActivityManager.MemoryInfo().also(activityManager::getMemoryInfo)
    val storage = StatFs(context.filesDir.absolutePath)
    val chipset = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) Build.SOC_MODEL else Build.HARDWARE
    val manufacturer = Build.MANUFACTURER.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString() }

    Dialog(onDismissRequest = onBack, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(
                modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    IconButton(onClick = onBack) {
                        Text("‹", style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.primary)
                    }
                    Icon(painterResource(R.drawable.ic_kadan_smartphone), null, Modifier.size(36.dp), tint = MaterialTheme.colorScheme.primary)
                    Column(Modifier.padding(start = 8.dp)) {
                        Text("Info device", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold)
                        Text("Spesifikasi perangkat", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                InfoSection("Perangkat") {
                    InfoRow("Merek", manufacturer)
                    InfoRow("Model", Build.MODEL)
                    InfoRow("Nama perangkat", Build.DEVICE)
                    InfoRow("Board", Build.BOARD)
                }
                InfoSection("Sistem") {
                    InfoRow("Android", "${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
                    InfoRow("Patch keamanan", Build.VERSION.SECURITY_PATCH)
                    InfoRow("Build", Build.DISPLAY)
                    InfoRow("Arsitektur", Build.SUPPORTED_ABIS.joinToString(" · "))
                }
                InfoSection("Performa") {
                    InfoRow("Chipset", chipset.ifBlank { Build.HARDWARE })
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) InfoRow("Produsen chipset", Build.SOC_MANUFACTURER)
                    InfoRow("Prosesor", "${Runtime.getRuntime().availableProcessors()} core tersedia")
                    InfoRow("RAM total", Formatter.formatFileSize(context, memory.totalMem))
                    InfoRow("RAM tersedia", Formatter.formatFileSize(context, memory.availMem))
                }
                InfoSection("Layar & penyimpanan") {
                    InfoRow("Resolusi", "${display.widthPixels} × ${display.heightPixels} piksel")
                    InfoRow("Kerapatan", "${display.densityDpi} dpi · ${"%.1f".format(display.density)}×")
                    InfoRow("Penyimpanan total", Formatter.formatFileSize(context, storage.totalBytes))
                    InfoRow("Penyimpanan tersedia", Formatter.formatFileSize(context, storage.availableBytes))
                }
            }
        }
    }
}

@Composable
private fun InfoSection(title: String, content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            content()
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        Text(label, modifier = Modifier.weight(0.9f), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
        Text(value.ifBlank { "Tidak tersedia" }, modifier = Modifier.weight(1.1f), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
    }
}
