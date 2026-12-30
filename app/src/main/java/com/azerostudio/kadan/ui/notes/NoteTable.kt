package com.azerostudio.kadan.ui.notes

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp

/** Edit only the rectangular subset emitted here. Preserve arbitrary Markdown tables verbatim. */
internal data class NoteTable(val start:Int, val end:Int, val rows:List<List<String>>) {
    fun applyTo(value:TextFieldValue):TextFieldValue {
        require(rows.size>=2 && rows.all { it.size==rows.first().size })
        fun row(cells:List<String>)=cells.joinToString(" | ","| "," |")
        val text=(listOf(row(rows.first()),row(rows.first().map{"---"}))+rows.drop(1).map(::row)).joinToString("\n")
        val block=if(start==end) "\n$text\n" else text
        return TextFieldValue(value.text.replaceRange(start,end,block),TextRange(start+block.length))
    }
}

internal fun tableAt(value:TextFieldValue):NoteTable {
    val text=value.text
    val cursor=value.selection.min
    var start=text.lastIndexOf('\n',cursor-1)+1
    fun endOf(pos:Int)=text.indexOf('\n',pos).let{if(it<0) text.length else it}
    var end=endOf(start)
    if(text.startsWith("| ",start)) {
        while(start>0) {
            val prev=text.lastIndexOf('\n',start-2)+1
            if(!text.startsWith("| ",prev)) break
            start=prev
        }
        while(text.startsWith("| ",end+1)) end=endOf(end+1)
        val lines=text.substring(start,end).lines()
        if(lines.size in 3..41 && lines.all { it.length>=4 && it.endsWith(" |") }) {
            val rows=lines.map { it.substring(2,it.length-2).split(" | ") }
            if(rows.first().size in 1..8 && rows.all { it.size==rows.first().size && it.none { cell -> '|' in cell } }
                && rows[1].all{it=="---"}) return NoteTable(start,end,rows.filterIndexed { index,_ -> index!=1 })
        }
    }
    return NoteTable(cursor,cursor,List(3){listOf("","")})
}

@Composable
internal fun TableDialog(value:TextFieldValue,dismiss:()->Unit,save:(TextFieldValue)->Unit) {
    val table=remember(value){ tableAt(value) }
    var rows by remember(table) { mutableStateOf(table.rows) }
    AlertDialog(onDismissRequest=dismiss,title={Text("Tabel")},text={
        Column(Modifier.verticalScroll(rememberScrollState())) {
            Text("Baris pertama menjadi judul kolom.",style=MaterialTheme.typography.bodySmall)
            Column(Modifier.horizontalScroll(rememberScrollState())) {
                rows.forEachIndexed { r,cells ->
                    Row {
                        cells.forEachIndexed { c,cell ->
                            OutlinedTextField(cell,{ input ->
                                if(input.none { it=='|' || it=='\n' || it=='\r' }) {
                                    rows=rows.mapIndexed { i,row -> if(i!=r) row else row.mapIndexed { j,old -> if(j==c) input else old } }
                                }
                            },Modifier.width(136.dp).padding(2.dp),singleLine=true,
                                label={Text(if(r==0)"Kolom ${c+1}" else "$r · ${c+1}")})
                        }
                    }
                }
            }
            Row {
                TextButton({ rows=rows+listOf(rows.first().map{""}) },enabled=rows.size<40){Text("+ Baris")}
                TextButton({ rows=rows.map { it+"" } },enabled=rows.first().size<8){Text("+ Kolom")}
            }
        }
    },confirmButton={TextButton({ save(table.copy(rows=rows).applyTo(value)) }){Text("Terapkan")}},
        dismissButton={TextButton(dismiss){Text("Batal")}})
}
