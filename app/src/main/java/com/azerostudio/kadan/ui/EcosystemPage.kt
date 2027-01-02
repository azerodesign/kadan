package com.azerostudio.kadan.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.azerostudio.kadan.ecosystem.*
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.*
import org.json.JSONObject

private fun localTime(value:String)=runCatching{Instant.parse(value).atZone(ZoneId.systemDefault())
    .format(DateTimeFormatter.ofPattern("dd MMM yyyy · HH:mm"))}.getOrDefault("Belum pernah")

@Composable
internal fun EcosystemPage(page:String){
    val ctx=LocalContext.current.applicationContext
    val scope=rememberCoroutineScope()
    var client by remember{mutableStateOf<CloudClient?>(null)}
    var info by remember{mutableStateOf(JSONObject())}
    var busy by remember{mutableStateOf(false)}
    var status by remember{mutableStateOf("")}
    var conflict by remember{mutableStateOf(false)}
    var enabled by remember{mutableStateOf(false)}
    var preview by remember{mutableStateOf<Pair<Int,Long>?>(null)}
    var recovery by remember{mutableStateOf<JSONObject?>(null)}
    var target by remember{mutableStateOf<JSONObject?>(null)}
    var confirmation by remember{mutableStateOf("")}
    var rename by remember{mutableStateOf("")}
    val job=if(page=="Cloud Sync")CloudJob.SYNC else CloudJob.BACKUP
    var scheduled by remember{mutableStateOf(false)}
    fun run(operation:suspend ()->Unit){
        if(busy)return
        busy=true
        status=""
        scope.launch{
            try {operation()}
            catch(e:CancellationException){throw e}
            catch(_:Conflict){conflict=true;status="Konflik. Perubahan lokal dipertahankan."}
            catch(_:AccountMismatch){status="Data lokal terhubung ke akun lain. Unggahan dihentikan."}
            catch(_:AttachmentRequired){status="Lampiran belum dapat dipindahkan dengan aman. Proses dihentikan."}
            catch(_:InvalidSnapshot){status="Cadangan tidak valid. Tidak ada data yang diganti."}
            catch(e:CloudFailure){
                status=when(e.reason){
                    "not_connected"->"Hubungkan perangkat untuk melanjutkan."
                    "quota"->"Kuota tidak mencukupi."
                    "expired"->"Sesi berakhir. Masuk kembali."
                    "pending"->"Masih ada perubahan tertunda. Coba lagi."
                    "limit"->"Tunggu sebentar sebelum mencoba lagi."
                    else->"Layanan tidak tersedia. Periksa koneksi lalu coba lagi."
                }
                if(e.reason in listOf("expired","not_connected")){info=JSONObject();target=null}
            }
            catch(_:Exception){status="Proses gagal. Periksa koneksi atau kapasitas perangkat."}
            finally{busy=false}
        }
    }
    suspend fun refresh(c:CloudClient) {
        scheduled=CloudJob.active(ctx,c.owner,job)
        if(page=="Backup & Restore")recovery=c.engine.recoveryPoint()
        info=c.call(if(page=="Backup & Restore")"history" else "devices")
        if(page=="Cloud Sync")enabled=c.engine.enabled()
    }
    fun load()=run{
        val r=IdentityClient(ctx).request("read")
        val id=r.optJSONObject("profile")?.optString("id").orEmpty()
        if(id.isEmpty())status=if(r.has("error"))"Periksa koneksi akun." else "Masuk melalui Pengaturan Akun."
        else{
            val c=CloudClient(ctx,id)
            client=c
            refresh(c)
        }
    }
    LaunchedEffect(Unit){load()}
    Column(Modifier.fillMaxWidth().padding(16.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
        if(busy)LinearProgressIndicator(Modifier.fillMaxWidth())
        if(status.isNotEmpty())Text(status)
        val c=client
        if(c!=null && page=="Backup & Restore")recovery?.let{point->
            val time=localTime(Instant.ofEpochMilli(point.getLong("time")).toString())
            KadanButton("Titik pemulihan lokal · $time",enabled=!busy){run{
                val count=c.engine.restore(point.getString("id"),point.getString("hash"),false,true)
                target=point
                confirmation="Tambahkan $count entri dari titik pemulihan lokal? Data saat ini menjadi titik pemulihan berikutnya."
            }}
        }
        if(c==null)KadanButton("Coba lagi",enabled=!busy){load()}
        else if(!info.has("used")){
            Text("Hubungkan sesi ini untuk mengelola perangkat. Sinkronisasi dan cadangan tetap opsional.")
            KadanButton("Hubungkan Android",true,!busy){run{c.connect();refresh(c)}}
        }else{
            Text("${info.getLong("used")/1024} / ${info.getLong("quota")/1024} KiB",style=MaterialTheme.typography.titleMedium)
            when(page){
                "Cloud Sync"->{
                    Text("Gabungkan tugas, status selesai, kategori, Knote, foto, hari aktif dan tema. Tema cloud diterapkan saat penggabungan pertama. Perubahan dan penghapusan dapat berlaku pada perangkat lain. Cadangan lokal dibuat sebelum penggabungan pertama.")
                    KadanBadge(if(enabled)"Aktif" else "Belum aktif")
                    if(!enabled){
                        KadanButton("Periksa data",enabled=!busy){run{preview=c.engine.review()}}
                        preview?.let{(count,rev)->
                            Text("$count entri lokal · revisi cloud $rev")
                            KadanButton("Setujui penggabungan",true,!busy){run{
                                c.engine.enable();enabled=true;c.engine.sync();com.azerostudio.kadan.ecosystem.LeagueClient.refresh(ctx);refresh(c);status="Tersinkronisasi"
                            }}
                        }
                    }else{
                        KadanButton("Sinkronkan sekarang",true,!busy){run{c.engine.sync();com.azerostudio.kadan.ecosystem.LeagueClient.refresh(ctx);refresh(c);status="Tersinkronisasi"}}
                        if(conflict){
                            Text("Pertahankan kedua versi dengan menyalin tugas atau Knote lokal yang bertentangan. Jika versi lokal dihapus, versi cloud kembali. Salinan ikut disinkronkan.")
                            KadanButton("Simpan kedua versi",enabled=!busy){run{
                                c.engine.sync(preserveBoth=true);com.azerostudio.kadan.ecosystem.LeagueClient.refresh(ctx);conflict=false;refresh(c);status="Tersinkronisasi"
                            }}
                        }
                        KadanButton("Nonaktifkan",enabled=!busy){run{
                            CloudJob.schedule(ctx,c.owner,job,false);c.engine.disable();enabled=false;scheduled=false;preview=null
                        }}
                    }
                }
                "Backup & Restore"->{
                    Text("Cadangan mencakup tugas, kategori, Knote, foto, hari aktif dan tema. Tema yang sudah dipilih tetap dipakai saat pemulihan. Pemulihan hanya menambahkan entri yang belum ada.")
                    KadanButton("Cadangkan sekarang",true,!busy){run{info=c.engine.backup()}}
                    info.getJSONArray("history").objects().forEach{point->
                        KadanButton(localTime(point.getString("created"))+" · "+point.getInt("bytes")+" B",enabled=!busy){run{
                            val count=c.engine.restore(point.getString("id"),point.getString("hash"),false)
                            target=point
                            confirmation="Tambahkan $count entri dari cadangan versi ${point.getInt("version")}?"
                        }}
                    }
                }
                else->info.getJSONArray("devices").objects().forEach{device->
                    val label=device.getString("label")
                    Text(label,style=MaterialTheme.typography.titleMedium)
                    Text(device.getString("platform")+" · "+device.getString("build")+" · "+localTime(device.optString("seen")))
                    Text("Sinkron terakhir · "+localTime(device.optString("synced")))
                    if(device.getBoolean("current"))KadanBadge("Perangkat ini")
                    KadanButton("Ganti nama",enabled=!busy){target=device;rename=label;confirmation="Nama perangkat"}
                    if(!device.getBoolean("current"))KadanButton("Putuskan",enabled=!busy,danger=true){
                        target=device;rename="";confirmation="Cabut sesi $label?"
                    }
                }
            }
            if(page=="Backup & Restore" || page=="Cloud Sync" && enabled){
                KadanChoice(if(job==CloudJob.BACKUP)"Cadangan harian di jaringan tanpa kuota" else "Sinkron otomatis",scheduled){
                    if(!busy)run{CloudJob.schedule(ctx,c.owner,job,!scheduled);scheduled=!scheduled}
                }
            }
            KadanButton("Muat ulang",enabled=!busy){run{refresh(c)}}
        }
        val selected=target
        if(c!=null && selected!=null){
            val editing=confirmation=="Nama perangkat"
            AlertDialog(onDismissRequest={target=null},title={Text(confirmation)},
                text={if(editing)OutlinedTextField(rename,{rename=it.take(48)},singleLine=true)},
                confirmButton={TextButton(enabled=!editing||rename.isNotBlank(),onClick={
                    target=null
                    run{
                        val id=selected.getString("id")
                        if(page=="Backup & Restore"){
                            val n=c.engine.restore(id,selected.getString("hash"),true,selected.optBoolean("local"))
                            status="$n entri dipulihkan."
                        }else c.call(if(editing)"rename" else "disconnect",JSONObject().put("id",id).put("label",rename))
                        refresh(c)
                    }
                }){Text("Konfirmasi")}},
                dismissButton={TextButton({target=null}){Text("Batal")}})
        }
    }
}
