package com.azerostudio.kadan.ui

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.*
import androidx.compose.ui.window.*
import com.azerostudio.kadan.ecosystem.*
import com.azerostudio.kadan.experience.*
import com.azerostudio.kadan.ui.theme.*
import org.json.*
import kotlin.math.*
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val names=listOf("Spark","Ember","Blaze","Inferno","Nova","Eternal")
private val badges=listOf(com.azerostudio.kadan.R.drawable.league_spark, com.azerostudio.kadan.R.drawable.league_ember, com.azerostudio.kadan.R.drawable.league_blaze, com.azerostudio.kadan.R.drawable.league_inferno, com.azerostudio.kadan.R.drawable.league_nova, com.azerostudio.kadan.R.drawable.league_eternal)
private fun JSONObject.rankName()=names[getInt("tier")-1]
private fun JSONObject.progress()=((getLong("xp")-getLong("floor")).toFloat()/(getLong("next")-getLong("floor"))).coerceIn(0f,1f)

// Geometric rank fallback. Artwork still awaits owner review.
@Composable private fun Medal(tier:Int,side:Int,still:Boolean){

    val phase=remember(tier){Animatable(if(still)1f else 0f)}
    LaunchedEffect(tier,still){if(still)phase.snapTo(1f) else phase.animateTo(1f,spring(.74f,270f))}
    Box(Modifier.size(side.dp).semantics{contentDescription=names[tier-1]}.graphicsLayer{
        val t=phase.value
        alpha=t.coerceIn(0f,1f)
        when(tier){
            1->translationY=(1-t)*size.height*.22f
            2->rotationY=70*(1-t)
            3->rotationZ=-50*(1-t)
            4->{scaleX=.5f+.5f*t;scaleY=scaleX}
            5->rotationX=75*(1-t)
            6->{rotationZ=15*(1-t);translationY=(t-1)*size.height*.35f}
        }
    },contentAlignment=Alignment.Center){
        Image(painterResource(badges[tier-1]),null,Modifier.fillMaxSize(),colorFilter=LocalAppearance.current.artFilter)
    }
}

@Composable internal fun LeaguePreview(still:Boolean){
    var tier by remember { mutableIntStateOf(1) }
    Column(Modifier.fillMaxWidth().padding(12.dp),horizontalAlignment=Alignment.CenterHorizontally){
        Text("Demo promosi · "+names[tier-1],fontFamily=KadanFonts.Fredoka,fontSize=21.sp)
        Row(verticalAlignment=Alignment.CenterVertically){
            Medal(tier,96,still)
            key(tier){CompanionView(Mood.TARGET,Modifier.size(88.dp),reduce=still)}
        }
        KadanButton("Pratinjau rank berikutnya"){tier=tier%6+1}
    }
}

@Composable internal fun LeagueEntry(user:String?=null,login:(()->Unit)?=null){
    if(!Features.league)return
    val c=MaterialTheme.colorScheme
    val ctx=LocalContext.current
    var open by remember(user){mutableStateOf(false)}
    var cached by remember(user){mutableStateOf<JSONObject?>(null)}

    var attempt by remember{mutableIntStateOf(0)}
    var action by remember{mutableStateOf("read")}
    var period by remember{mutableStateOf("week")}
    var offset by remember{mutableIntStateOf(0)}
    var busy by remember{mutableStateOf(false)}
    var problem by remember{mutableStateOf(false)}
    var notice by remember(user){mutableStateOf<String?>(null)}
    fun submit(op:String="read"){if(!busy){action=op;attempt++}}
    val revision by LeagueClient.revisions.collectAsState()
    LaunchedEffect(revision) {
        if(LeagueClient.owner(ctx)==null) {cached=null;notice=null}
        else if(revision>0 && !busy && cached!=null)submit()
    }
    LaunchedEffect(attempt,user){
        if(attempt==0 && user==null && LeagueClient.owner(ctx)==null)return@LaunchedEffect
        busy=true
        try {
            val id=user?:IdentityClient(ctx).request("read").optJSONObject("profile")?.optString("id")
            if(id.isNullOrBlank()){
                cached=null;problem=true
                return@LaunchedEffect
            }
            if(LeagueClient.owner(ctx)!=id)cached=null

            val request=JSONObject().put("period",period).put("offset",offset)
            if(action=="visibility")request.put("listed",cached?.optBoolean("listed")!=true)
            val answer=LeagueClient.load(ctx,id,action,request)
            problem=!answer.has("active")
            if(!problem){
                val old=cached
                if(old?.optBoolean("active")==true && answer.optBoolean("active")){
                    val xp=answer.getInt("xp")-old.getInt("xp")
                    val sp=answer.getInt("sparks")-old.getInt("sparks")
                    if(xp>0)notice=when{
                        answer.getInt("tier")>old.getInt("tier")->"Naik rank · "+answer.rankName()
                        answer.getInt("level")>old.getInt("level")->"Level "+answer.getInt("level")
                        else->"+$xp XP"+if(sp>0)" · +$sp SP" else ""
                    }
                }
                cached=answer
            }
        } finally {busy=false;action="read"}
    }
    val data=cached?.takeIf{it.optBoolean("active")}
    Row(Modifier.fillMaxWidth().heightIn(min=48.dp).clip(RoundedCornerShape(16.dp))
        .clickable { open=true;submit() }.padding(horizontal=10.dp),verticalAlignment=Alignment.CenterVertically,
        horizontalArrangement=Arrangement.spacedBy(8.dp)){
        Icon(painterResource(KadanIcons.Trophy.solid),null,Modifier.size(18.dp),tint=c.primary)
        Text(if(data==null)"Kadan League" else data.rankName()+" · Lv "+data.getInt("level"),Modifier.weight(1f),fontFamily=KadanFonts.Fredoka)
        if(data!=null)Column(Modifier.widthIn(max=134.dp)){
            Text("${data.getInt("xp")} XP · ${data.getInt("sparks")} SP",style=MaterialTheme.typography.labelMedium)
            LinearProgressIndicator(progress={data.progress()},modifier=Modifier.fillMaxWidth())
        }
        Icon(painterResource(KadanIcons.ChevronRight.solid),null,Modifier.size(16.dp))
    }
    if(notice!=null && !open) {
        val focus by com.azerostudio.kadan.focus.FocusSessions.get(ctx).session.collectAsState()
        if(focus==null)TextButton({notice=null}){Text(notice!!)}
    }
    if(!open)return
    val reduce by ThemePreferences.reduceMotionFlow(ctx).collectAsState(initial=true)
    Dialog({open=false},properties=DialogProperties(usePlatformDefaultWidth=false,decorFitsSystemWindows=false)){
        Surface(Modifier.fillMaxSize(),color=c.background){
            Column(Modifier.safeDrawingPadding().verticalScroll(rememberScrollState()).padding(18.dp),
                verticalArrangement=Arrangement.spacedBy(14.dp)){
                Row(verticalAlignment=Alignment.CenterVertically){
                    Text("Kadan League",Modifier.weight(1f),fontFamily=KadanFonts.Fredoka,fontSize=26.sp)
                    TextButton({open=false}){Text("Tutup")}
                }
                when {
                    busy->LinearProgressIndicator(Modifier.fillMaxWidth())
                    problem->{
                        Text("Periksa koneksi dan pastikan profil aktif. Data lokal tetap tersedia.")
                        KadanButton("Coba lagi"){submit()}
                        if(login!=null)KadanButton("Buka profil"){open=false;login()}
                    }
                    data==null->{
                        CompanionView(Mood.HAPPY,Modifier.size(104.dp).align(Alignment.CenterHorizontally),reduce=reduce)
                        Text("Bertumbuh dengan ritmemu.",style=MaterialTheme.typography.headlineSmall)
                        Text("League opsional. Dapatkan XP untuk tugas terbuka yang disinkronkan minimal 2 menit sebelum selesai, atau sesi fokus 30 menit yang dimulai online. Tiga aktivitas per hari memberi bonus. Istirahat tidak menghapus progres.")
                        Text("Server menyimpan aktivitas yang memenuhi syarat dan riwayat poin. Bergabung tidak mengaktifkan Cloud Sync atau menampilkan profil di papan peringkat.")
                        KadanButton("Gabung secara privat",true){submit("join")}
                    }
                    else->{
                        LeagueHero(data,reduce)
                        notice?.let { message ->
                            Row(verticalAlignment=Alignment.CenterVertically){
                                CompanionView(Mood.TARGET,Modifier.size(62.dp),reduce=reduce)
                                KadanButton(message+" · Tutup"){notice=null}
                            }
                        }
                        if(LeagueClient.pending(ctx))Text("Sesi fokus menunggu verifikasi. Muat ulang untuk mencoba lagi.")
                        KadanButton("Muat ulang"){submit()}
                        Text("Papan peringkat",style=MaterialTheme.typography.titleLarge)
                        Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
                            listOf("week","month").forEach{v->Box(Modifier.weight(1f)){
                                KadanButton(if(v=="week")"Mingguan" else "Bulanan",period==v){period=v;offset=0;submit()}
                            }}
                        }
                        Text("Periode UTC · ${data.getInt("periodXP")} XP · "+if(data.isNull("position"))"Belum berperingkat" else "Posisi #"+data.getInt("position"))
                        val board=data.getJSONArray("board")
                        if(board.length()==0)Text(if(offset==0)"Belum ada peserta dengan XP pada periode ini." else "Akhir peringkat.")
                        if(offset==0 && board.length()>0)Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.Bottom){
                            for(i in listOf(1,0,2)){
                                val entry=board.optJSONObject(i)
                                Column(Modifier.weight(1f),horizontalAlignment=Alignment.CenterHorizontally){
                                    if(entry!=null){
                                        val mood=Mood.entries.find{"mascot."+it.asset==entry.optString("avatar")}?:Mood.CALM
                                        CompanionView(mood,Modifier.size(60.dp),reduce=reduce||i!=0)
                                        Text("@"+entry.getString("username"),style=MaterialTheme.typography.labelSmall)
                                        Text("${entry.getInt("xp")} XP",fontFamily=KadanFonts.Fredoka)
                                        Box(Modifier.fillMaxWidth().height((92-i*16).dp).padding(3.dp).background(c.surfaceContainerHigh,RoundedCornerShape(14.dp)),contentAlignment=Alignment.Center){
                                            Medal(entry.getInt("tier"),46,reduce)
                                        }
                                    }
                                }
                            }
                        }
                        repeat(board.length()){i->
                            val e=board.getJSONObject(i)
                            Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){
                                Text("#${offset+i+1}")
                                Medal(e.getInt("tier"),32,true)
                                Text("@"+e.getString("username")+" · "+e.rankName(),Modifier.weight(1f),color=if(e.getBoolean("me"))c.primary else c.onSurface)
                                Text("${e.getInt("xp")} XP",fontFamily=KadanFonts.Fredoka)
                            }
                        }
                        if(offset>0)KadanButton("Sebelumnya"){offset-=20;submit()}
                        if(board.length()==20 && offset<10000)KadanButton("Berikutnya"){offset+=20;submit()}
                        Text("Jika ikut, peserta lain melihat username, avatar, rank dan XP periode ini. Email dan isi catatan tetap privat.")
                        KadanButton(if(data.getBoolean("listed"))"Keluar dari peringkat" else "Ikut papan peringkat"){offset=0;submit("visibility")}
                        Text("Perjalanan rank",style=MaterialTheme.typography.titleLarge)
                        repeat(6){i->
                            val t=data.getJSONArray("tiers").getJSONObject(i)
                            Row(verticalAlignment=Alignment.CenterVertically){
                                Medal(i+1,44,true)
                                Text(t.getString("name"),Modifier.weight(1f),color=if(i<data.getInt("tier"))c.primary else c.onSurface)
                                Text("${t.getInt("need_xp")} XP · ${t.getInt("need_days")} hari",style=MaterialTheme.typography.labelSmall)
                            }
                        }
                        Text("Riwayat terbaru",style=MaterialTheme.typography.titleLarge)
                        val events=data.getJSONArray("events")
                        if(events.length()==0)Text("Belum ada hadiah. Selesaikan satu aktivitas yang memenuhi syarat.")
                        repeat(events.length()){i->
                            val e=events.getJSONObject(i)
                            val time=Instant.parse(e.getString("recorded")).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("dd MMM · HH:mm"))
                            val label=mapOf("task" to "Tugas","focus" to "Fokus","goal" to "Target harian","day7" to "7 hari","day30" to "30 hari")[e.getString("kind")]
                            Text("$time  ·  $label  +${e.getInt("xp")} XP"+if(e.getInt("sparks")>0)"  +${e.getInt("sparks")} SP" else "")
                        }
                        KadanButton("Jeda League · simpan progres"){offset=0;submit("leave")}
                    }
                }
            }
        }
    }
}

@Composable private fun LeagueHero(data:JSONObject,still:Boolean){
    val c=MaterialTheme.colorScheme
    val tier=data.getInt("tier")
    val anim=remember{Animatable(0f)}
    LaunchedEffect(data,still){if(still)anim.snapTo(data.progress()) else anim.animateTo(data.progress(),spring(.87f,110f))}
    Column(Modifier.fillMaxWidth().background(Brush.radialGradient(listOf(c.primary.copy(alpha=.11f),c.surfaceContainer)),RoundedCornerShape(26.dp)).padding(18.dp),
        verticalArrangement=Arrangement.spacedBy(9.dp)){
        Row(verticalAlignment=Alignment.CenterVertically){
            Medal(tier,96,still)
            Spacer(Modifier.weight(1f))
            CompanionView(Mood.HAPPY,Modifier.size(82.dp),reduce=still)
        }
        Text(data.rankName()+" · Level "+data.getInt("level"),fontSize=30.sp,fontFamily=KadanFonts.Fredoka)
        LinearProgressIndicator(progress={anim.value},modifier=Modifier.fillMaxWidth())
        Row(verticalAlignment=Alignment.CenterVertically){
        Text("${data.getInt("xp")} / ${data.getInt("next")} XP · ${data.getInt("sparks")} Sparks") }
        Text("${data.getInt("days")} hari aktif · progres permanen",style=MaterialTheme.typography.bodySmall)
        data.getJSONArray("tiers").optJSONObject(tier)?.let{t->
            Text("Berikutnya · ${t.getString("name")} pada ${t.getInt("need_xp")} XP dan ${t.getInt("need_days")} hari")
        }
    }
}
