package com.azerostudio.kadan.ui.notes

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.input.*
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.sp
import com.azerostudio.kadan.ui.theme.KadanFonts

/** The persisted document is the original Markdown. The editor only projects
 * styles onto it. Unsupported syntax and exact whitespace survive untouched. */
internal class RichDocument(private val accent: Color, private val raised: Color) : VisualTransformation {
    companion object {
        private val marks = Regex("""`[^`\n]+`|\*\*\*[^*\n]+\*\*\*|\*\*[^*\n]+\*\*|~~[^~\n]+~~|<u>[^\n<]+</u>|\*[^*\n]+\*|\[[^\]\n]+\]\(https?://[^\s)]+\)""")
        private val heading = Regex("^#{1,3} ")
        private val check = Regex("^- \\[[ xX]\\] ")
        private val separator = Regex("^\\|(?: *:?-{3,}:? *\\|)+$")
    }

    override fun filter(text: AnnotatedString): TransformedText {
        val source = text.text
        val front = IntArray(source.length + 1)
        val back = IntArray(source.length + 1)
        val out = AnnotatedString.Builder()
        var cursor = 0
        fun push(end: Int, hide: Boolean = false, replacement: Char? = null) {
            while (cursor < end) {
                if (!hide) out.append(replacement ?: source[cursor])
                front[++cursor] = out.length
                if (!hide) back[out.length] = cursor
            }
        }
        fun style(start: Int, value: SpanStyle) {
            if (out.length > start) out.addStyle(value, start, out.length)
        }
        val code = SpanStyle(fontFamily = FontFamily.Monospace, background = raised)
        var fenced = false
        while (cursor < source.length) {
            val end = source.indexOf('\n',cursor).let { if (it < 0) source.length else it }
            val base = cursor
            val line = source.substring(base,end)
            val start = out.length
            fun prefix(n: Int, glyph: Char? = null) {
                if (glyph != null) push(cursor+1,replacement = glyph)
                push(base+n,true)
                back[out.length] = cursor
            }
            when {
                line.startsWith("```") -> { fenced = !fenced; prefix(line.length,'─'); style(start,code) }
                fenced -> { push(end); style(start,code) }
                line == "---" -> { push(end,replacement = '━'); style(start,SpanStyle(color = accent)) }
                separator.matches(line) -> { push(end,replacement = '─'); style(start,code) }
                else -> {
                    val h = heading.find(line)?.value?.lastIndex ?: 0
                    val table = line.startsWith('|') && line.endsWith('|') && line.length > 1
                    when {
                        h > 0 -> prefix(h+1)
                        check.containsMatchIn(line) -> prefix(5, if (line[3]==' ') '☐' else '☑')
                        line.startsWith("- ") || line.startsWith("* ") -> prefix(1,'•')
                        line.startsWith("> ") -> prefix(1,'┃')
                    }
                    for (match in marks.findAll(line,cursor-base)) {
                        val m = match.value
                        val left = when { m.startsWith("<u>") || m.startsWith("***") -> 3; m.startsWith("**") || m.startsWith("~~") -> 2; else -> 1 }
                        val right = when (m.first()) {
                            '[' -> m.length - m.indexOf("](")
                            '<' -> 4
                            else -> left
                        }
                        push(base+match.range.first)
                        val offset = out.length
                        push(cursor+left,true)
                        back[offset] = cursor
                        push(base+match.range.last+1-right)
                        val span = when {
                            m.startsWith("***") -> SpanStyle(fontWeight=FontWeight.Bold,fontStyle=FontStyle.Italic)
                            m.startsWith("**") -> SpanStyle(fontWeight = FontWeight.Bold)
                            m.startsWith("*") -> SpanStyle(fontStyle = FontStyle.Italic)
                            m.startsWith("~~") -> SpanStyle(textDecoration = TextDecoration.LineThrough)
                            m.startsWith("`") -> code
                            else -> SpanStyle(textDecoration = TextDecoration.Underline, color = if(m.startsWith("[")) accent else Color.Unspecified)
                        }
                        style(offset,span)
                        push(cursor+right,true)
                    }
                    push(end)
                    when {
                        h > 0 -> style(start,SpanStyle(fontSize = (30-3*h).sp, fontFamily = KadanFonts.Fredoka, fontWeight = FontWeight.Medium))
                        table -> style(start,SpanStyle(fontFamily = FontFamily.Monospace, background = raised, fontSize = 15.sp))
                        line.startsWith("> ") -> style(start,SpanStyle(fontStyle = FontStyle.Italic, color = accent))
                        line.startsWith("- [x] ",true) -> style(start,SpanStyle(textDecoration = TextDecoration.LineThrough))
                    }
                }
            }
            if (cursor < source.length) push(cursor+1)
        }
        return TransformedText(out.toAnnotatedString(), object : OffsetMapping {
            override fun originalToTransformed(offset: Int) = front[offset]
            override fun transformedToOriginal(offset: Int) = back[offset]
        })
    }
}

internal class EditHistory {
    private val past = ArrayDeque<TextFieldValue>()
    private val future = ArrayDeque<TextFieldValue>()
    fun record(old: TextFieldValue, next: TextFieldValue) {
        if (old.text == next.text) return
        past.addLast(old.copy(composition=null))
        while (past.size > 60 || past.size > 1 && past.sumOf { it.text.length } > 1_000_000) past.removeFirst()
        future.clear()
    }
    fun undo(current: TextFieldValue): TextFieldValue =
        past.removeLastOrNull()?.also { future.addLast(current.copy(composition=null)) } ?: current
    fun redo(current: TextFieldValue): TextFieldValue =
        future.removeLastOrNull()?.also { past.addLast(current.copy(composition=null)) } ?: current
}

internal fun insertText(value: TextFieldValue, insert: String): TextFieldValue {
    val range = value.selection
    return TextFieldValue(value.text.replaceRange(range.min,range.max,insert), TextRange(range.min+insert.length))
}
