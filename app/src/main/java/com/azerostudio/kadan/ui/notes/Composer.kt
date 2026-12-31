package com.azerostudio.kadan.ui.notes

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText

internal enum class Mark(val start:String,val end:String=start) {
    BOLD("**"), ITALIC("*"), UNDERLINE("<u>","</u>"), STRIKETHROUGH("~~"), CODE("`")
}

private fun TextRange.mapRange(f:(Int)->Int) = TextRange(f(start),f(end))

/**
 * The IME edits a styled document in visible offsets. Reconcile the changed
 * range only. Unchanged source, including unsupported Markdown, stays verbatim.
 */
internal class Composer(private val source:String, renderer:RichDocument) {
    private val projection:TransformedText = renderer.filter(AnnotatedString(source))
    private val map=projection.offsetMapping
    private val visible=projection.text.text
    fun display(value:TextFieldValue)=TextFieldValue(projection.text,
        value.selection.mapRange(map::originalToTransformed),
        value.composition?.mapRange(map::originalToTransformed))

    fun change(old:TextFieldValue,input:TextFieldValue,marks:Set<Mark>):TextFieldValue {
        val before=display(old)
        if(input.text==visible) {
            val selection=input.selection.mapRange(map::transformedToOriginal)
            val cursor=input.selection.min
            if(input.selection.collapsed && before.selection!=input.selection &&
                (visible.getOrNull(cursor) in listOf('☐','☑') ||
                    (cursor>0 && visible[cursor-1] in listOf('☐','☑')))) {
                val at=source.lastIndexOf('\n',selection.min-1)+1
                if(source.startsWith("- [ ] ",at)||source.startsWith("- [x] ",at,true)) {
                    val check=if(source[at+3]==' ') "x" else " "
                    return TextFieldValue(source.replaceRange(at+3,at+4,check),TextRange(at+6))
                }
            }
            return old.copy(selection=selection,composition=input.composition?.mapRange(map::transformedToOriginal))
        }
        var a=0
        val limit=minOf(before.selection.min,input.selection.min,visible.length,input.text.length)
        while(a<limit && visible[a]==input.text[a]) a++
        var b=visible.length
        var c=input.text.length
        while(b>a && c>a && visible[b-1]==input.text[c-1]) { b--;c-- }
        var left=map.transformedToOriginal(a)
        var right=map.transformedToOriginal(b)
        if(a==b && before.selection.collapsed && before.selection.start==a) {
            left=old.selection.start
            right=left
        }
        var insert=input.text.substring(a,c)
        var offset=0
        if(a==0 && b==visible.length && a!=b) {
            left=0;right=source.length
        }
        if(insert=="\n" && left==right) {
            val line=source.substring(source.lastIndexOf('\n',left-1)+1,left)
            val prefix=Regex("""^(- \[[xX ]\] |[-*>] |\d{1,8}\. )""").find(line)?.value
            if(prefix!=null) {
                if(line==prefix) return TextFieldValue(source.removeRange(left-prefix.length,left),TextRange(left-prefix.length))
                insert+=when {
                    prefix.startsWith("- [") -> "- [ ] "
                    prefix.first().isDigit() -> "${prefix.substringBefore('.').toInt()+1}. "
                    else -> prefix
                }
            }
        }
        // Removing a complete formatted run also removes its delimiters.
        if(insert.isEmpty() && a!=b) {
            for(m in Mark.entries.reversed()) {
                if(source.startsWith(m.start,left-m.start.length) && source.startsWith(m.end,right)) {
                    left-=m.start.length
                    right+=m.end.length
                }
            }
        }
        val newMarks=marks.sortedBy { it.ordinal }.filterNot { m ->
            source.startsWith(m.end,right) && source.lastIndexOf(m.start,left-m.start.length)>=0
        }
        if(insert.isNotEmpty() && '\n' !in insert && newMarks.isNotEmpty()) {
            val open=newMarks.joinToString(""){it.start}
            insert=open+insert+newMarks.reversed().joinToString(""){it.end}
            offset=open.length
        }
        fun index(i:Int)=when {
            i<a -> map.transformedToOriginal(i)
            i>c -> map.transformedToOriginal((b+i-c).coerceAtMost(visible.length))+insert.length-(right-left)
            insert.startsWith("\n") && i==c -> left+insert.length
            else -> left+offset+i-a
        }
        return TextFieldValue(source.replaceRange(left,right,insert),input.selection.mapRange(::index),
            input.composition?.mapRange(::index))
    }
}

internal fun blockFormat(value:TextFieldValue,prefix:String):TextFieldValue {
    val a=value.text.lastIndexOf('\n',value.selection.min-1)+1
    val b=value.text.indexOf('\n',maxOf(value.selection.min,value.selection.max-1)).let{if(it<0)value.text.length else it}
    val lines=value.text.substring(a,b).split('\n')
    val pattern=Regex("""^(#{1,3} |[-*] \[[ xX]\] |[-*>] |\d+\. )""")
    val remove=prefix.isBlank() || lines.all { pattern.find(it)?.value==prefix }
    val changed=lines.mapIndexed { i,line ->
        val head=if(remove) "" else if(prefix=="1. ") "${i+1}. " else prefix
        head+line.replaceFirst(pattern,"")
    }.joinToString("\n")
    val selection=if(value.selection.collapsed) TextRange((value.selection.start+changed.length-(b-a)).coerceIn(a,a+changed.length))
        else TextRange(a,a+changed.length)
    return TextFieldValue(value.text.replaceRange(a,b,changed),selection)
}
