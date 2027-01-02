package com.azerostudio.kadan.ui

import androidx.compose.foundation.*
import androidx.core.net.toUri
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.azerostudio.kadan.ecosystem.IdentityClient
import com.azerostudio.kadan.experience.*
import com.azerostudio.kadan.ui.theme.*
import kotlinx.coroutines.*
import org.json.JSONObject

private val choices=listOf(Mood.CALM,Mood.HAPPY,Mood.EXCITED,Mood.SLEEPY)
private const val fallback="mascot.expression.calm"

@Composable
@OptIn(ExperimentalLayoutApi::class)
internal fun IdentityPanel(start:String="start", initial:String="",restore:Boolean=true, tasks:List<com.azerostudio.kadan.data.Task> = emptyList(), admin:Boolean=false) {
    val context=LocalContext.current
    val client=remember { IdentityClient(context) }
    val scope=rememberCoroutineScope()
    val palette=LocalAppearance.current
    val scheme=MaterialTheme.colorScheme
    var page by remember { mutableStateOf(start) }
    var signup by remember { mutableStateOf(initial=="signup") }
    var busy by remember { mutableStateOf(false) }
    var email by remember { mutableStateOf("") }
    var current by remember { mutableStateOf("") }
    var pending by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("") }
    var other by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var bio by remember { mutableStateOf("") }
    var avatar by remember { mutableStateOf(fallback) }
    var badges by remember { mutableStateOf(true) }
    var profile by remember { mutableStateOf<JSONObject?>(null) }
    var message by remember { mutableStateOf("") }
    var cooldown by remember { mutableIntStateOf(0) }
    LaunchedEffect(cooldown) { if(cooldown>0){delay(1000);cooldown--} }
    fun reset(){
        profile=null;current="";pending="";email="";code="";other="";confirm=""
        username="";name="";bio="";avatar=fallback;badges=true;page="start"
    }
    fun request(op:String,body:JSONObject=JSONObject()) {
        if(busy)return
        busy=true;message=""
        scope.launch {
            val r=client.request(op,body)
            busy=false
            code="";other="";confirm=""
            if(r.has("error")){
                message=when(r.optString("error")){
                    "expired"->{reset();"Sesi berakhir. Silakan masuk lagi."}
                    "limit"->"Terlalu banyak percobaan. Coba lagi nanti."
                    "email"->"Periksa alamat email."
                    "code"->"Kode tidak valid atau kedaluwarsa."
                    "invalid_username"->"Username tidak tersedia."
                    "username_taken"->"Username sudah dipakai."
                    "rename_limit"->"Username hanya bisa diganti sekali sehari."
                    "invalid"->"Periksa isianmu."
                    "reauth_required"->"Minta kode baru untuk konfirmasi."
                    "unavailable"->"Layanan akun belum dibuka."
                    else->"Layanan tidak terjangkau. Periksa koneksi. Data lokal tetap tersedia."
                }
                return@launch
            }
            pending=r.optString("pending")
            when(op) {
                "send"->{cooldown=60;page=if(current.isEmpty())"verify" else "delete"}
                "change"->page="confirm"
                "delete"->{reset();page="deleted"}
                "logout","revoke"->reset()
                "cancel"->page=if(current.isEmpty())"start" else "profile"
                else->{
                    current=r.optString("email")
                    profile=r.optJSONObject("profile")
                    username=profile?.optString("username").orEmpty()
                    name=profile?.optString("display_name").orEmpty()
                    avatar=profile?.optString("avatar",fallback)?:fallback
                    bio=profile?.optString("bio").orEmpty()
                    badges=profile?.optBoolean("show_badges",true)?:true
                    page=when{
                        current.isEmpty()->if(pending.isBlank())"start" else "verify"
                        username.isEmpty()->"edit"
                        admin->"security"
                        else->"profile"
                    }
                }
            }
        }
    }
    LaunchedEffect(Unit) {if(restore)request("read")}
    androidx.activity.compose.BackHandler(current.isNotBlank() && !busy && (page=="security" && !admin || page in listOf("change","warning") || page=="edit" && profile?.has("id")==true)) {
        if(page=="security") page="profile" else if(page=="edit") request("read") else page="security"
    }
    fun send()=request("send",JSONObject().put("email",current.ifBlank{email.ifBlank{pending}})
        .put("signup",signup).put("reauth",current.isNotEmpty()))
    @Composable fun action(label:String,primary:Boolean=false,enabled:Boolean=true,click:()->Unit) {
        KadanButton(label,primary,enabled&&!busy,label.startsWith("Hapus"),click)
    }
    @Composable fun field(label:String,value:String,type:KeyboardType=KeyboardType.Text,set:(String)->Unit) {
        OutlinedTextField(value,set,Modifier.fillMaxWidth(),enabled=!busy,label={Text(label)},
            singleLine=label!="Bio",keyboardOptions=KeyboardOptions(keyboardType=type))
    }
    Column(Modifier.imePadding().padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
        val mood=choices.find{"mascot."+it.asset==avatar}?:Mood.CALM
        val hero=page=="profile"
        val owner=profile?.optString("id").orEmpty()
        val styles=remember(context){context.getSharedPreferences("profile_visual",0)}
        var art by remember(owner){mutableStateOf(styles.getString(owner,"").orEmpty())}
        if(hero)ProfileBanner(mood,name,username,art)
        else Row(Modifier,verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(14.dp)) {
            CompanionView(mood,Modifier.size(60.dp),reduce=true)
            Column(Modifier.weight(1f)){
                Text(when(page){
                    "security"->"Akun & keamanan"
                    "edit"->"Profil kamu"
                    "verify","confirm"->"Periksa email"
                    "delete","warning"->"Hapus akun"
                    "change"->"Ubah email"
                    "deleted"->"Akun dihapus"
                    else->"Kadan Identity"
                },style=MaterialTheme.typography.headlineSmall,fontFamily=KadanFonts.Fredoka)
                Text("Akun pribadi · Opsional",color=scheme.onSurfaceVariant)
            }
        }
        if(busy) LinearProgressIndicator(Modifier.fillMaxWidth())
        if(message.isNotEmpty()) {
            Text(message,color=scheme.error)
            action("Muat ulang sesi"){request("read")}
        }
        when(page) {
            "start"->{
                Text("Satu profil untuk Android dan web. Data tetap lokal hingga kamu memilih sinkronisasi atau pencadangan.")
                field("Email",email,KeyboardType.Email){email=it.trim().take(254)}
                action(if(signup)"Buat akun · Kirim kode" else "Masuk · Kirim kode",true,
                    android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()){send()}
                action(if(signup)"Sudah punya akun? Masuk" else "Buat akun"){signup=!signup}
            }
            "edit"->{
                field("Username",username){username=it.removePrefix("@").lowercase().take(24)}
                Text("3–24 karakter. Awali dengan huruf, gunakan huruf, angka atau garis bawah.",style=MaterialTheme.typography.bodySmall)
                field("Nama tampilan",name){name=it.take(50)}
                field("Bio",bio){bio=it.take(240)}
                Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(6.dp)){
                    choices.forEach { option->
                        val id="mascot."+option.asset
                        val res=kit.resolve(id,"default",if(palette.mono)ThemeMode.MONOCHROME else if(palette.light)ThemeMode.LIGHT else ThemeMode.DARK)
                        IconToggleButton(avatar==id,{avatar=id},Modifier.size(58.dp)
                            .border(2.dp,if(avatar==id) scheme.primary else scheme.outlineVariant,CircleShape)){
                            Image(painterResource(res?.resource?:Mood.CALM.res),option.label,Modifier.size(46.dp),colorFilter=palette.artFilter)
                        }
                    }
                }
                if(owner.isNotBlank()){
                    Text("Latar profil di perangkat ini",style=MaterialTheme.typography.titleSmall)
                    Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(6.dp)){
                        listOf(null,Mood.WORK,Mood.STUDY,Mood.SIT).forEach { option->
                            val key=option?.asset.orEmpty()
                            KadanChoice(option?.label?:"Polos",art==key){
                                art=key
                                styles.edit().putString(owner,key).apply()
                            }
                        }
                    }
                }
                Row(verticalAlignment=Alignment.CenterVertically) {
                    Checkbox(badges,{badges=it});Text("Lihat lencana di profil privat")
                }
                action("Simpan profil",true,name.isNotBlank()&&username.length>=3){
                    request("save",JSONObject().put("fields",JSONObject().put("username",username).put("display_name",name.trim())
                        .put("avatar",avatar).put("show_badges",badges).put("bio",bio)))
                }
            }
            "profile"->{
                FlowRow(horizontalArrangement=Arrangement.spacedBy(6.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){
                    profile?.optString("role")?.takeIf{it.isNotBlank()}?.let{KadanBadge(it.replaceFirstChar{c->c.uppercase()})}
                    if(badges) profile?.optJSONArray("badges")?.let{items->repeat(items.length()){KadanBadge(items.getString(it))}}
                }
                if(bio.isNotBlank())Text(bio)
                Text("Bergabung "+profile?.optString("created")?.take(10),style=MaterialTheme.typography.bodySmall)
                action("Edit profil",true){page="edit"}
                if(owner.isNotBlank())LeagueEntry(owner)
                LocalOverview(tasks)
                action("Muat ulang profil"){request("read")}
                action("Pengaturan Akun"){page="security"}
            }
            "security"->{
                Text("Email terverifikasi",style=MaterialTheme.typography.labelMedium)
                Text(current)
                Text("Sesi aktif di perangkat ini",color=scheme.onSurfaceVariant)
                action("Ubah email"){email="";page="change"}
                if(pending.isNotBlank())action("Lanjut verifikasi"){page=if(current==pending)"delete" else "confirm"}
                action("Keluar dari semua perangkat"){request("revoke")}
                action("Hapus akun…"){page="warning"}
            }
            "change"->{
                field("Email baru",email,KeyboardType.Email){email=it.trim().take(254)}
                action("Kirim kode ke dua alamat",true,email.isNotBlank()){request("change",JSONObject().put("email",email))}
            }
            "warning"->{
                Text("Profil, lencana, sesi, data tersinkron dan cadangan cloud akan dihapus permanen. Tugas dan Knote lokal, statistik sukarela dan tautan berbagi dikelola terpisah.")
                action("Minta kode penghapusan",true){send()}
            }
            "delete","confirm","verify"->{
                Text("Jika memenuhi syarat, kode dikirim ke $pending.")
                field(if(page=="confirm")"Kode email lama" else "Kode email",code,KeyboardType.NumberPassword){code=it.filter(Char::isDigit).take(8)}
                if(page=="confirm")field("Kode email baru",other,KeyboardType.NumberPassword){other=it.filter(Char::isDigit).take(8)}
                if(page=="delete")field("Ketik DELETE",confirm){confirm=it.take(6)}
                action(if(page=="delete")"Hapus permanen" else "Verifikasi",true,
                    code.length==8&&(page!="confirm"||other.length==8)&&(page!="delete"||confirm=="DELETE")){
                    request(page,JSONObject().put("code",code).put("newCode",other).put("confirm",confirm))
                }
                if(page!="confirm")action(if(cooldown>0)"Kirim ulang · $cooldown dtk" else "Kirim ulang",enabled=cooldown==0){send()}
                action("Batalkan"){request("cancel")}
            }
            "deleted"->{
                Text("Data lokal tetap ada. Menghapus penyimpanan aplikasi juga menghapus tugas dan Knote. Cadangkan dahulu.")
                action("Pertahankan data lokal"){reset()}
                action("Kelola penyimpanan di Android"){
                    context.startActivity(android.content.Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        ("package:"+context.packageName).toUri()))
                }
            }
        }
        if(current.isNotBlank()){
            if(page in listOf("warning","change","edit")&&profile?.has("id")==true)action("Kembali ke profil"){request("read")}
            if(page=="security"){
                action("Keluar"){request("logout")}
                action("Kembali ke profil"){page="profile"}
            }
        }
    }
}
