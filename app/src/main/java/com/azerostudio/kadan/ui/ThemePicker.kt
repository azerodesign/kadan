package com.azerostudio.kadan.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.azerostudio.kadan.ui.theme.*
import com.azerostudio.kadan.widget.KadanWidgetProvider

@Composable
internal fun ThemePicker(mode: ThemeMode, change: (ThemeMode) -> Unit, reduceMotion: Boolean) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        val reveal = remember { androidx.compose.animation.core.Animatable(1f) }
        LaunchedEffect(mode, reduceMotion) {
            if (reduceMotion) reveal.snapTo(1f) else {
                reveal.snapTo(.82f)
                reveal.animateTo(1f, androidx.compose.animation.core.tween(160))
            }
        }
        LuminousCard(Modifier.fillMaxWidth().graphicsLayer { alpha = reveal.value }) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(when(mode) {
                    ThemeMode.MONOCHROME -> "Silver Edition"
                    ThemeMode.SYSTEM -> "Mengikuti perangkat"
                    ThemeMode.DARK -> "Ember Dark"
                    ThemeMode.LIGHT -> "Ember Light"
                }, style = MaterialTheme.typography.titleLarge)
                Text("Hari ini · 2 dari 3 tugas", style = MaterialTheme.typography.bodyMedium)
                LinearProgressIndicator(progress = { 2f / 3 }, modifier = Modifier.fillMaxWidth())
                Row(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainerHigh,
                    CircleShape).padding(6.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                    listOf(KadanIcons.Check.solid, KadanIcons.Plus.solid, KadanIcons.Flame.solid).forEachIndexed { i, icon ->
                        Icon(painterResource(icon), null, Modifier.size(32.dp)
                            .background(if (i == 0) MaterialTheme.colorScheme.primary else androidx.compose.ui.graphics.Color.Transparent, CircleShape)
                            .padding(7.dp), tint = if (i == 0) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
        }
        ThemeChoices(mode.name, false) { change(ThemeMode.valueOf(it)) }
    }
}

@Composable
internal fun WidgetThemePicker() {
    val context = LocalContext.current
    val prefs = remember(context) { context.appearancePrefs() }
    var widget by remember { mutableStateOf(prefs.getString("widgetTheme", null)) }
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        Text("Tema widget", style = MaterialTheme.typography.titleSmall)
        ThemeChoices(widget ?: "SYSTEM", true) {
            widget = it.takeUnless { name -> name == "SYSTEM" }
            prefs.edit().putString("widgetTheme", widget).apply()
            KadanWidgetProvider.requestUpdate(context)
        }
    }
}

@Composable
private fun ThemeChoices(current: String, widget: Boolean, select: (String) -> Unit) {
    val night=androidx.compose.foundation.isSystemInDarkTheme()
    ThemeMode.entries.chunked(2).forEach { pair ->
        Row(Modifier.fillMaxWidth().padding(vertical=5.dp),horizontalArrangement=Arrangement.spacedBy(10.dp)){
            pair.forEach { mode ->
                val chosen=current==mode.name
                val c=when(mode) {
                    ThemeMode.LIGHT -> LightColorScheme
                    ThemeMode.DARK -> DarkColorScheme
                    ThemeMode.MONOCHROME -> SilverScheme
                    ThemeMode.SYSTEM -> if(widget)MaterialTheme.colorScheme else if(night) DarkColorScheme else LightColorScheme
                }
                val label=when(mode) {
                    ThemeMode.LIGHT -> "Terang"
                    ThemeMode.DARK -> "Ember Dark"
                    ThemeMode.MONOCHROME -> "Monokrom"
                    ThemeMode.SYSTEM -> if(widget)"Ikuti aplikasi" else "Sistem"
                }
                Column(Modifier.weight(1f).clip(RoundedCornerShape(18.dp)).background(c.background)
                    .selectable(chosen,role=androidx.compose.ui.semantics.Role.RadioButton){select(mode.name)}
                    .padding(12.dp),verticalArrangement=Arrangement.spacedBy(9.dp)){
                    Text("Hari ini",color=c.onBackground,fontFamily=KadanFonts.Fredoka,style=MaterialTheme.typography.titleMedium)
                    Column(Modifier.fillMaxWidth().background(c.surfaceContainerHigh,RoundedCornerShape(12.dp)).padding(9.dp)){
                        Text("Tugas",color=c.onSurface,style=MaterialTheme.typography.labelMedium)
                        Spacer(Modifier.height(5.dp))
                        LinearProgressIndicator({.62f},Modifier.fillMaxWidth(),c.primary,c.outlineVariant)
                    }
                    Row(Modifier.fillMaxWidth().background(c.surface,CircleShape).padding(7.dp),horizontalArrangement=Arrangement.SpaceAround){
                        listOf(KadanIcons.Check,KadanIcons.Note,KadanIcons.Session).forEachIndexed { i,icon ->
                            Icon(painterResource(icon.solid),null,Modifier.size(14.dp),tint=if(i==0)c.primary else c.onSurfaceVariant)
                        }
                    }
                    Row(verticalAlignment=androidx.compose.ui.Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp)){
                        MaterialTheme(colorScheme=c){SelectionMark(chosen)}
                        Text(label,color=c.onBackground,style=MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}
