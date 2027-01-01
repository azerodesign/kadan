package com.azerostudio.kadan.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import com.azerostudio.kadan.data.Task
import com.azerostudio.kadan.ecosystem.IdentityClient
import com.azerostudio.kadan.experience.*
import com.azerostudio.kadan.ui.theme.*
import java.time.LocalDate

@Composable
internal fun ProfileShortcut(open:()->Unit) {
    val ctx=LocalContext.current
    val data by produceState<org.json.JSONObject?>(null,ctx){value=IdentityClient(ctx).request("read")}
    val p=data?.optJSONObject("profile")
    val c=MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp))
        .background(Brush.horizontalGradient(listOf(c.primary.copy(alpha=.09f),c.surfaceContainerLow)))
        .clickable(role=Role.Button,onClick=open).padding(14.dp),
        verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){
        CompanionView(Mood.entries.find{"mascot."+it.asset==p?.optString("avatar")}?:Mood.CALM,Modifier.size(60.dp),reduce=true)
        Column(Modifier.weight(1f)){
            Text(p?.optString("display_name")?.ifBlank{null}?:"Akun",fontFamily=KadanFonts.Fredoka,style=MaterialTheme.typography.titleLarge)
            Text(when {
                data==null -> "Memuat profil…"
                data?.has("error")==true -> "Profil belum tersedia"
                p?.has("id")==true -> "@"+p.optString("username")+" · Aktif"
                else -> "Masuk atau buat profil"
            },style=MaterialTheme.typography.bodySmall,color=c.onSurfaceVariant)
        }
        Icon(painterResource(KadanIcons.ChevronRight.solid),null,Modifier.size(16.dp))
    }
}

@Composable
internal fun LocalOverview(tasks:List<Task>){
    val ctx=LocalContext.current
    val prefs by remember(ctx){StreakPreferences.flow(ctx)}.collectAsState(initial=StreakPrefs())
    val today=LocalDate.now(StreakZone)
    val info=remember(tasks,prefs,today){computeStreak(tasks,prefs,today)}
    val done=tasks.count{it.isDone}
    val c=MaterialTheme.colorScheme
    Text("Aktivitas perangkat ini",style=MaterialTheme.typography.titleMedium)
    if(info.doneDays.isEmpty() && done==0){
        Text("Selesaikan tugas pertama untuk melihat pola aktivitasmu.",color=c.onSurfaceVariant)
        return
    }
    Row(horizontalArrangement=Arrangement.spacedBy(6.dp)){
        listOf("Streak" to info.current,"Rekor" to info.best,"Selesai" to done).forEach{(label,n)->
            Column(Modifier.weight(1f).background(c.surfaceContainerHigh,RoundedCornerShape(16.dp)).padding(10.dp)){
                Text(n.toString(),fontFamily=KadanFonts.Fredoka,style=MaterialTheme.typography.headlineSmall)
                Text(label,style=MaterialTheme.typography.labelSmall)
            }
        }
    }
    val end=today.toEpochDay()
    val days=info.doneDays.count{it in end-83..end}
    Text("$days hari aktif dalam 12 minggu terakhir",style=MaterialTheme.typography.bodySmall)
    Row(Modifier.fillMaxWidth().clearAndSetSemantics{},horizontalArrangement=Arrangement.spacedBy(4.dp)){
        repeat(12){week->
            Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(4.dp)){
                repeat(7){day->
                    Box(Modifier.fillMaxWidth().height(9.dp).background(
                        if(end-83+week*7+day in info.doneDays)c.primary else c.surfaceContainerHighest,RoundedCornerShape(3.dp)))
                }
            }
        }
    }
}


@Composable
internal fun ProfileBanner(mood:Mood,name:String,username:String,art:String) {
    val c=MaterialTheme.colorScheme
    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp))
        .background(Brush.linearGradient(listOf(c.primary.copy(alpha=.15f),c.surfaceContainerHigh,c.surface)))) {
        Mood.entries.find{it.asset==art}?.let{
            Image(painterResource(it.res),null,Modifier.align(Alignment.BottomEnd).size(142.dp),
                alpha=.10f,colorFilter=LocalAppearance.current.artFilter)
        }
        Row(Modifier.align(Alignment.CenterStart).padding(14.dp),verticalAlignment=Alignment.CenterVertically,
            horizontalArrangement=Arrangement.spacedBy(12.dp)){
            CompanionView(mood,Modifier.size(86.dp),reduce=true)
            Column(Modifier.weight(1f)) {
                Text(name,fontFamily=KadanFonts.Fredoka,style=MaterialTheme.typography.headlineSmall)
                Text("@$username",color=c.onSurfaceVariant)
            }
        }
    }
}
