package com.azerostudio.kadan.widget

import android.appwidget.*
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
            id to manager.getAppWidgetInfo(id)?.loadLabel(context.packageManager).orEmpty()
        }
    } }
    var expanded by remember { mutableIntStateOf(-1) }
    Column(Modifier.padding(horizontal=16.dp,vertical=8.dp)) {
        Text("Widget terpasang",style=MaterialTheme.typography.titleSmall)
        if(widgets.isEmpty()) Text("Tambahkan widget dari layar utama untuk mengatur tiap widget.",style=MaterialTheme.typography.bodySmall)
        widgets.forEach { (id,label) ->
            TextButton({expanded=if(expanded==id) -1 else id}) { Text("$label · #$id") }
            if(expanded==id) {
                @Composable fun choices(key:String,options:List<Pair<String?,String>>) {
                    var current by remember(id,key){mutableStateOf(prefs.getString("$key.$id",null))}
                    FlowRow(horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                        options.forEach { (value,title) ->
                            FilterChip(current==value,{
                                prefs.edit().putString("$key.$id",value).apply()
                                current=value
                                KadanWidgetProvider.requestUpdate(context)
                            }, { Text(title) })
                        }
                    }
                }
                choices("style",listOf(null to "Gaya umum","glow" to "Glow","pixel" to "Pixel"))
                choices("widgetTheme",listOf(null to "Tema umum","APP" to "Ikuti aplikasi","LIGHT" to "Terang","DARK" to "Gelap","MONOCHROME" to "Monokrom"))
            }
        }
    }
}
