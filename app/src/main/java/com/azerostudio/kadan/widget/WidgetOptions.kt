package com.azerostudio.kadan.widget

import android.appwidget.*
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.semantics.*
import com.azerostudio.kadan.ui.KadanChoice
import android.content.*
import androidx.compose.runtime.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.azerostudio.kadan.ui.theme.appearancePrefs

internal class WidgetContext(base: Context,val widgetId: Int): ContextWrapper(base) {
    val height = AppWidgetManager.getInstance(base).getAppWidgetOptions(widgetId)
        .getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 160)
    fun option(name: String) = appearancePrefs().getString("$name.$widgetId",null)
}

internal fun Context.widgetOption(name: String): String? =
    (this as? WidgetContext)?.option(name) ?: appearancePrefs().getString(name,null)

abstract class InstanceProvider : AppWidgetProvider() {
    override fun onDeleted(context: Context, ids: IntArray) {
        val edit = context.appearancePrefs().edit()
        for (id in ids) edit.remove("style.$id").remove("widgetTheme.$id")
        edit.apply()
    }
    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, id: Int, options: android.os.Bundle) {
        onUpdate(context, manager, intArrayOf(id))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun WidgetOverrides() {
    val context = LocalContext.current
    val manager = AppWidgetManager.getInstance(context)
    val prefs = context.appearancePrefs()
    val widgets = remember(context) { KadanWidgets.ALL.flatMap { provider ->
        manager.getAppWidgetIds(ComponentName(context,provider)).map { id ->
            Triple(id,manager.getAppWidgetInfo(id)?.loadLabel(context.packageManager).orEmpty(),provider)
        }
    } }
    var expanded by remember { mutableIntStateOf(-1) }
    Column(Modifier.padding(horizontal=16.dp,vertical=8.dp)) {
        Text("Widget terpasang",style=MaterialTheme.typography.titleSmall)
        if(widgets.isEmpty()) Text("Tambahkan widget dari layar utama untuk mengatur tiap widget.",style=MaterialTheme.typography.bodySmall)
        widgets.forEachIndexed { index,(id,label,provider) ->
            KadanChoice("${label.ifBlank{"Widget"}} · ${index+1}",expanded==id,Modifier.fillMaxWidth()){expanded=if(expanded==id) -1 else id}
            if(expanded==id) {
                val instance=remember(id){WidgetContext(context,id)}
                val source=remember(provider){galleryProviders().first { it.second.javaClass == provider }.second}
                Preview(source,instance,id)
                @Composable fun choices(key:String,options:List<Pair<String?,String>>) {
                    var current by remember(id,key){mutableStateOf(prefs.getString("$key.$id",null))}
                    FlowRow(horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                        options.forEach { (value,title) ->
                            KadanChoice(title,current==value){
                                prefs.edit().putString("$key.$id",value).apply()
                                current=value
                                KadanWidgetProvider.requestUpdate(context)
                            }
                        }
                    }
                }
                choices("style",listOf(null to "Gaya umum","glow" to "Glow","pixel" to "Pixel"))
                choices("widgetTheme",listOf(null to "Tema umum","APP" to "Ikuti aplikasi","LIGHT" to "Terang","DARK" to "Gelap","MONOCHROME" to "Monokrom"))
            }
        }
    }
}

private fun galleryProviders(): List<Pair<String,InstanceProvider>> =
listOf("Hari ini" to KadanWidgetProvider(),"Streak" to StreakWidgetProvider(),
            "Minggu" to StreakWeekWidgetProvider(),"Kalender" to StreakCalendarWidgetProvider(),
            "Pengingat" to NextReminderWidgetProvider(),"Tugas" to TodayTasksWidgetProvider(),
            "Aksi cepat" to QuickActionsWidgetProvider(),"Knote" to KnoteWidgetProvider(),
            "Ringkasan" to ProgressWidgetProvider(),"Kontribusi" to HeatmapWidgetProvider(),
            "Fokus" to FocusTimerWidgetProvider())

@Composable
internal fun WidgetGallery(pixel:Boolean) {
    val context=LocalContext.current
    var index by androidx.compose.runtime.saveable.rememberSaveable { mutableIntStateOf(0) }
    val entries=remember { galleryProviders() }
    Column(Modifier.fillMaxWidth().padding(16.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
        Text("Galeri widget",style=MaterialTheme.typography.titleMedium)
        Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(6.dp)){
            entries.forEachIndexed { i,(label,_)-> KadanChoice(label,index==i){index=i} }
        }
        Preview(entries[index].second,context,pixel)
        Text("Pratinjau data lokal. Ukuran mengikuti peluncur layar utama.",style=MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun Preview(provider: InstanceProvider,context: Context,refresh:Any) {
    val prefs=context.appearancePrefs()
    var tick by remember { mutableIntStateOf(0) }
    DisposableEffect(prefs){
        val listener=SharedPreferences.OnSharedPreferenceChangeListener{_,_->tick++}
        prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose {prefs.unregisterOnSharedPreferenceChangeListener(listener)}
    }
    key(provider,refresh,tick){
        var error by remember { mutableStateOf(false) }
        val result by produceState<android.widget.RemoteViews?>(null) {
            try {
                value=kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    when(provider){
                        is KadanBaseWidget -> provider.previewViews(context)
                        is KadanWidgetProvider -> provider.buildViews(context)
                        else -> error("Widget tidak tersedia")
                    }
                }
            } catch(e:kotlinx.coroutines.CancellationException){throw e}
            catch(_:Exception){error=true}
        }
        val views=result
        when{
            error -> KadanChoice("Muat ulang pratinjau",false){tick++}
            views==null -> LinearProgressIndicator(Modifier.fillMaxWidth())
            else -> {
                val info=remember(provider){AppWidgetManager.getInstance(context).installedProviders.firstOrNull{
                    it.provider.className==provider.javaClass.name
                }}
                val w=if(android.os.Build.VERSION.SDK_INT>=31) info?.targetCellWidth?:4 else 4
                val h=if(android.os.Build.VERSION.SDK_INT>=31) info?.targetCellHeight?:2 else 2
                val height=when(h){1->98;4->318;else->180}
                androidx.compose.ui.viewinterop.AndroidView(
                    modifier=Modifier.fillMaxWidth(if(w==2).68f else 1f).height(height.dp).clearAndSetSemantics {
                        contentDescription="Pratinjau widget"
                    },
                    factory={ctx->object:android.widget.FrameLayout(ctx){
                        override fun onInterceptTouchEvent(ev:android.view.MotionEvent)=true
                    }.apply {
                        descendantFocusability=android.view.ViewGroup.FOCUS_BLOCK_DESCENDANTS
                        try { addView(views.apply(context,this),android.widget.FrameLayout.LayoutParams(-1,-1)) }
                        catch(_:Exception){post{error=true}}
                    }}
                )
                if(android.os.Build.VERSION.SDK_INT>=31 && info!=null && w>0 && h>0)
                    Text("$w × $h",style=MaterialTheme.typography.labelSmall)
            }
        }
    }
}
