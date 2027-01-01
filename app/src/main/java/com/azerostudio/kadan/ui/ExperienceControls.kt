package com.azerostudio.kadan.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.azerostudio.kadan.ui.theme.*

@Composable
internal fun KadanButton(label:String, primary:Boolean=false, enabled:Boolean=true,
                         danger:Boolean=false, click:()->Unit) {
    val c=MaterialTheme.colorScheme
    val bg=when { danger->c.errorContainer;primary->c.primary;else->c.surfaceContainerHigh }
    val fg=when { danger->c.onErrorContainer;primary->c.onPrimary;else->c.onSurface }
    Row(Modifier.fillMaxWidth().heightIn(min=48.dp).clip(RoundedCornerShape(16.dp))
        .background(if(enabled) bg else c.surfaceContainer)
        .clickable(enabled=enabled,role=Role.Button,onClick=click).padding(horizontal=16.dp,vertical=10.dp),
        verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.Center) {
        Text(label,if(primary)Modifier else Modifier.weight(1f),style=MaterialTheme.typography.labelLarge,
            color=if(enabled) fg else c.onSurfaceVariant)
        if(!primary) Icon(painterResource(KadanIcons.ChevronRight.solid),null,Modifier.size(14.dp),tint=fg)
    }
}

@Composable
internal fun KadanBadge(label:String) {
    val c=MaterialTheme.colorScheme
    Text(label,Modifier.background(c.surfaceContainerHighest,CircleShape).padding(12.dp,6.dp),
        style=MaterialTheme.typography.labelMedium,color=c.onSurface)
}

@Composable
internal fun KadanTopBar(title:String,back:()->Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical=8.dp),verticalAlignment=Alignment.CenterVertically) {
        IconButton(back,Modifier.size(48.dp).background(MaterialTheme.colorScheme.surfaceContainer,CircleShape)){
            Icon(painterResource(KadanIcons.ArrowLeft.solid),"Kembali",Modifier.size(18.dp))
        }
        Text(title,Modifier.padding(start=12.dp),fontFamily=KadanFonts.Fredoka,
            style=MaterialTheme.typography.headlineSmall)
    }
}

@Composable
internal fun KadanChoice(label:String,selected:Boolean,modifier:Modifier=Modifier,onSelect:()->Unit) {
    val c=MaterialTheme.colorScheme
    Row(modifier.heightIn(min=48.dp).clip(RoundedCornerShape(14.dp))
        .background(if(selected)c.surfaceContainerHighest else c.surfaceContainerLow)
        .selectable(selected,role=Role.RadioButton,onClick=onSelect).padding(10.dp),
        verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){
        SelectionMark(selected)
        Text(label,style=MaterialTheme.typography.labelLarge)
    }
}

@Composable
internal fun SelectionMark(selected:Boolean) {
    val c=MaterialTheme.colorScheme
    Box(Modifier.size(17.dp).border(1.dp,if(selected)c.primary else c.outline,CircleShape)
        .padding(4.dp).background(if(selected)c.primary else Color.Transparent,CircleShape))
}
