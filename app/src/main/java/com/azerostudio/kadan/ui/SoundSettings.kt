package com.azerostudio.kadan.ui

import android.content.Intent
import android.media.RingtoneManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.azerostudio.kadan.data.Category
import com.azerostudio.kadan.data.Task
import com.azerostudio.kadan.notifications.SoundProfile
import kotlinx.coroutines.delay

@Composable
internal fun SoundSettings(tasks:List<Task>) {
    val context=LocalContext.current
    var key by remember { mutableStateOf("") }
    var cfg by remember(key) { mutableStateOf(SoundProfile.load(context,key)) }
    var menu by remember { mutableStateOf(false) }
    var alarm by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf("") }
    var playing by remember { mutableStateOf<android.media.Ringtone?>(null) }
    fun stop() { playing?.stop();playing=null }
    DisposableEffect(Unit) { onDispose { playing?.stop() } }
    LaunchedEffect(playing) { if(playing!=null){ delay(5000);stop() } }
    fun update(value:SoundProfile) {
        stop()
        cfg=value
        value.save(context,key)
    }
    fun select(uri:android.net.Uri?) {
        if(uri?.scheme!="content") { error="Pilih audio dari perangkat.";return }
        update(if(alarm)cfg.copy(alarm=uri.toString()) else cfg.copy(notification=uri.toString()))
        error=""
    }
    val file=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if(uri!=null) runCatching {
            require(context.contentResolver.getType(uri)?.startsWith("audio/")==true)
            context.contentResolver.takePersistableUriPermission(uri,Intent.FLAG_GRANT_READ_URI_PERMISSION)
            select(uri)
        }.onFailure { error="Berkas tidak bisa digunakan. Pilih audio yang tersimpan lokal." }
    }
    val builtIn=rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if(result.resultCode==android.app.Activity.RESULT_OK)
            select(result.data?.getParcelableExtra<android.net.Uri>(RingtoneManager.EXTRA_RINGTONE_PICKED_URI))
    }
    Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
        Box {
            OutlinedButton({menu=true}) { Text(key.ifEmpty { "Semua kategori" }) }
            DropdownMenu(menu,{menu=false}) {
                (listOf("")+Category.entries.map{it.label}+tasks.map{it.category}).distinct().forEach { name ->
                    DropdownMenuItem({Text(name.ifEmpty{"Semua kategori"})},{stop();key=name;menu=false})
                }
            }
        }
        Row {
            FilterChip(alarm,{stop();alarm=true},{Text("Alarm")})
            Spacer(Modifier.width(8.dp))
            FilterChip(!alarm,{stop();alarm=false},{Text("Notifikasi")})
        }
        Text(if((if(alarm)cfg.alarm else cfg.notification).isEmpty())"Suara sistem" else "Suara pilihan")
        Row {
            TextButton({
                runCatching { builtIn.launch(Intent(RingtoneManager.ACTION_RINGTONE_PICKER)
                    .putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE,if(alarm) RingtoneManager.TYPE_ALARM else RingtoneManager.TYPE_NOTIFICATION)
                    .putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT,false)) }.onFailure { error="Pemilih sistem tidak tersedia." }
            }){ Text("Bawaan") }
            TextButton({file.launch(arrayOf("audio/*"))}) { Text("Impor") }
            TextButton({
                if(playing!=null) stop() else runCatching {
                    playing=requireNotNull(RingtoneManager.getRingtone(context,cfg.uri(alarm))).apply {
                        if(alarm && android.os.Build.VERSION.SDK_INT>=28) volume=cfg.volume/100f
                        play()
                    }
                }.onFailure { error="Audio tidak tersedia." }
            }) {Text(if(playing==null)"Coba" else "Stop")}
        }
        if(alarm) {
            if(android.os.Build.VERSION.SDK_INT>=28) {
                Text("Volume alarm · ${cfg.volume}%")
                Slider(cfg.volume.toFloat(), {update(cfg.copy(volume=it.toInt()))},valueRange=0f..100f)
            }
            Text("Durasi alarm · ${cfg.seconds} detik")
            Slider(cfg.seconds.toFloat(),{update(cfg.copy(seconds=it.toInt()))},valueRange=5f..120f)
        }
        Row(verticalAlignment=androidx.compose.ui.Alignment.CenterVertically) {
            Text("Getaran",Modifier.weight(1f))
            Switch(cfg.vibrate,{update(cfg.copy(vibrate=it))})
        }
        TextButton({
            stop()
            SoundProfile.prefs(context).edit().remove("$key.custom").apply()
            if(key.isEmpty()) update(SoundProfile()) else cfg=SoundProfile.load(context,key)
        }) { Text(if(key.isEmpty()) "Pulihkan bawaan" else "Ikuti semua kategori") }
        val allowed=androidx.core.app.NotificationManagerCompat.from(context).areNotificationsEnabled()
        Text("Volume dan izin saluran notifikasi dikelola Android.",style=MaterialTheme.typography.bodySmall)
        OutlinedButton({context.startActivity(Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS)
            .putExtra(android.provider.Settings.EXTRA_APP_PACKAGE,context.packageName))}) {
            Text(if(allowed)"Kelola notifikasi" else "Aktifkan notifikasi")
        }
        if(error.isNotEmpty())Text(error,color=MaterialTheme.colorScheme.error)
    }
}
