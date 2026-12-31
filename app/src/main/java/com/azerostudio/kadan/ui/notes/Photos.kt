package com.azerostudio.kadan.ui.notes

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import com.azerostudio.kadan.data.*

@Composable
internal fun NotePhoto(photo:NoteAttachment, compact:Boolean=false, onSelect:()->Unit) {
    val image=rememberNoteBitmap(photo.fileName,1024)
    Column(Modifier.fillMaxWidth(),horizontalAlignment=when(photo.align) {
        PhotoAlign.START -> Alignment.Start
        PhotoAlign.CENTER -> Alignment.CenterHorizontally
        PhotoAlign.END -> Alignment.End
    }) {
        if(image!=null) Image(image,photo.caption.ifBlank{"Gambar lampiran knote"},
            Modifier.fillMaxWidth(photo.width.fraction).then(if(compact) Modifier.height(120.dp) else Modifier.aspectRatio(image.width.toFloat()/image.height))
                .clip(RoundedCornerShape(12.dp)).clickable(onClick=onSelect),contentScale=ContentScale.Fit)
        else TextButton(onSelect) { Text("Buka lampiran") }
        if(photo.caption.isNotEmpty()) Text(photo.caption,style=MaterialTheme.typography.bodySmall,
            color=MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PhotoControls(original:NoteAttachment,dismiss:()->Unit,zoom:()->Unit,replace:()->Unit,
    save:(NoteAttachment?)->Unit) {
    var photo by remember(original){mutableStateOf(original)}
    var remove by remember{mutableStateOf(false)}
    androidx.compose.ui.window.Dialog(onDismissRequest=dismiss,
        properties=androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth=false)) {
     Box(Modifier.fillMaxSize().imePadding().padding(16.dp),contentAlignment=Alignment.Center) {
      Surface(Modifier.widthIn(max=420.dp).fillMaxWidth(),shape=MaterialTheme.shapes.extraLarge,
          color=MaterialTheme.colorScheme.surfaceContainerHigh) {
       Column(Modifier.padding(16.dp)) {
        Text(if(remove)"Lepas gambar?" else "Gambar",style=MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(8.dp))
        if(remove) Text("Gambar dilepas dari catatan ini. Berkas asli tetap tersimpan.")
        else Column(Modifier.weight(1f,fill=false).fillMaxWidth().verticalScroll(rememberScrollState())) {
            Box(Modifier.fillMaxWidth().height(120.dp)) { NotePhoto(photo.copy(caption=""),compact=true,onSelect=zoom) }
            FlowRow(horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                PhotoWidth.entries.forEach { size ->
                    FilterChip(photo.width==size,{photo=photo.copy(width=size,half=size==PhotoWidth.MEDIUM)},{Text(size.label)})
                }
            }
            FlowRow(horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                PhotoAlign.entries.forEachIndexed { index,align ->
                    FilterChip(photo.align==align,{photo=photo.copy(align=align)},{Text(listOf("Kiri","Tengah","Kanan")[index])})
                }
            }
            OutlinedTextField(photo.caption,{if(it.length<=400)photo=photo.copy(caption=it)},label={Text("Keterangan")},maxLines=4)
            FlowRow {
                TextButton(zoom){Text("Perbesar")}
                TextButton(replace){Text("Ganti")}
                TextButton({remove=true}){Text("Lepas",color=MaterialTheme.colorScheme.error)}
            }
        }
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.End) {
            TextButton({if(remove)remove=false else dismiss()}){Text("Batal")}
            TextButton({save(if(remove)null else photo)}){Text(if(remove)"Lepas" else "Simpan")}
        }
       }
      }
     }
    }
}
