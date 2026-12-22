package com.azerostudio.kadan.ui.notes

import com.azerostudio.kadan.data.Note

/*
 * Markdown + wikilink engine for Kadan notes (v1.6.0), Obsidian-style.
 *
 * Deliberately a small, honest subset — not a full CommonMark parser:
 *  Blocks : # / ## / ### heading, paragraph, - bullet, 1. numbered,
 *           - [ ] / - [x] checkbox, > quote, ``` code fence, --- divider
 *  Inline : **bold**, *italic*, `code`, [[Wikilink]], [[Target|label]]
 *
 * Everything in this file is pure Kotlin (no Android/Compose imports)
 * so the parsing rules can be reasoned about — and unit-tested — alone.
 * NotesScreen turns these blocks/segments into Compose UI.
 */

sealed interface MdBlock {
    data class Heading(val level: Int, val text: String) : MdBlock
    data class Paragraph(val text: String) : MdBlock
    data class Bullet(val text: String, val checked: Boolean?) : MdBlock
    data class Numbered(val number: Int, val text: String) : MdBlock
    data class Quote(val text: String) : MdBlock
    data class Code(val text: String) : MdBlock
    data object Divider : MdBlock
}

sealed interface MdSegment {
    data class Text(val text: String) : MdSegment
    data class Bold(val text: String) : MdSegment
    data class Italic(val text: String) : MdSegment
    data class Code(val text: String) : MdSegment

    /** [[target]] or [[target|label]] — label defaults to target. */
    data class WikiLink(val target: String, val label: String) : MdSegment
}

private val HEADING = Regex("""^(#{1,3})\s+(.*)$""")
private val CHECKBOX = Regex("""^\s*[-*]\s+\[( |x|X)\]\s+(.*)$""")
private val BULLET = Regex("""^\s*[-*]\s+(.*)$""")
private val NUMBERED = Regex("""^\s*(\d+)[.)]\s+(.*)$""")
private val QUOTE = Regex("""^>\s?(.*)$""")
private val DIVIDER = Regex("""^\s*(-{3,}|\*{3,}|_{3,})\s*$""")

fun parseMarkdown(body: String): List<MdBlock> {
    val blocks = mutableListOf<MdBlock>()
    val lines = body.replace("\r\n", "\n").split("\n")
    var i = 0
    while (i < lines.size) {
        val line = lines[i]
        val trimmed = line.trim()
        when {
            trimmed.isEmpty() -> i++

            trimmed.startsWith("```") -> {
                val code = StringBuilder()
                i++
                while (i < lines.size && !lines[i].trim().startsWith("```")) {
                    if (code.isNotEmpty()) code.append('\n')
                    code.append(lines[i])
                    i++
                }
                i++ // closing fence (or past end — unterminated fence is ok)
                blocks += MdBlock.Code(code.toString())
            }

            DIVIDER.matches(line) -> {
                blocks += MdBlock.Divider
                i++
            }

            HEADING.matches(trimmed) -> {
                val match = HEADING.matchEntire(trimmed)!!
                blocks += MdBlock.Heading(match.groupValues[1].length, match.groupValues[2].trim())
                i++
            }

            CHECKBOX.matches(line) -> {
                val match = CHECKBOX.matchEntire(line)!!
                blocks += MdBlock.Bullet(
                    text = match.groupValues[2].trim(),
                    checked = match.groupValues[1].lowercase() == "x"
                )
                i++
            }

            BULLET.matches(line) -> {
                val match = BULLET.matchEntire(line)!!
                blocks += MdBlock.Bullet(match.groupValues[1].trim(), checked = null)
                i++
            }

            NUMBERED.matches(line) -> {
                val match = NUMBERED.matchEntire(line)!!
                blocks += MdBlock.Numbered(
                    number = match.groupValues[1].toIntOrNull() ?: 1,
                    text = match.groupValues[2].trim()
                )
                i++
            }

            QUOTE.matches(trimmed) -> {
                // Consecutive quote lines merge into one block.
                val quote = StringBuilder()
                while (i < lines.size && QUOTE.matches(lines[i].trim())) {
                    if (quote.isNotEmpty()) quote.append('\n')
                    quote.append(QUOTE.matchEntire(lines[i].trim())!!.groupValues[1])
                    i++
                }
                blocks += MdBlock.Quote(quote.toString())
            }

            else -> {
                // Paragraph: consecutive plain lines merge with spaces,
                // like markdown. Stops at a blank line or any block start.
                val paragraph = StringBuilder(trimmed)
                i++
                while (i < lines.size) {
                    val next = lines[i]
                    val nextTrimmed = next.trim()
                    if (nextTrimmed.isEmpty() || isBlockStart(next, nextTrimmed)) break
                    paragraph.append(' ').append(nextTrimmed)
                    i++
                }
                blocks += MdBlock.Paragraph(paragraph.toString())
            }
        }
    }
    return blocks
}

private fun isBlockStart(line: String, trimmed: String): Boolean =
    trimmed.startsWith("```") ||
        DIVIDER.matches(line) ||
        HEADING.matches(trimmed) ||
        CHECKBOX.matches(line) ||
        BULLET.matches(line) ||
        NUMBERED.matches(line) ||
        QUOTE.matches(trimmed)

/*
 * Inline tokenizer. Scans left to right; at each position the first
 * matching construct wins, in this order: wikilink, code, bold, italic.
 * Unclosed markers stay literal text (typing "**" mid-edit must not
 * swallow the rest of the line). Bold/italic/code content is plain
 * text — no nesting, by design for this subset.
 */
fun parseInline(text: String): List<MdSegment> {
    val segments = mutableListOf<MdSegment>()
    val plain = StringBuilder()
    fun flush() {
        if (plain.isNotEmpty()) {
            segments += MdSegment.Text(plain.toString())
            plain.clear()
        }
    }

    var i = 0
    while (i < text.length) {
        when {
            text.startsWith("[[", i) -> {
                val close = text.indexOf("]]", i + 2)
                if (close > i + 2) {
                    val inner = text.substring(i + 2, close)
                    val target = inner.substringBefore('|').substringBefore('#').trim()
                    val label = inner.substringAfter('|', "").trim()
                        .ifEmpty { target }
                    if (target.isNotEmpty()) {
                        flush()
                        segments += MdSegment.WikiLink(target, label)
                        i = close + 2
                        continue
                    }
                }
                plain.append(text[i]); i++
            }

            text[i] == '`' -> {
                val close = text.indexOf('`', i + 1)
                if (close > i + 1) {
                    flush()
                    segments += MdSegment.Code(text.substring(i + 1, close))
                    i = close + 1
                } else {
                    plain.append(text[i]); i++
                }
            }

            text.startsWith("**", i) -> {
                val close = text.indexOf("**", i + 2)
                if (close > i + 2) {
                    flush()
                    segments += MdSegment.Bold(text.substring(i + 2, close))
                    i = close + 2
                } else {
                    plain.append(text[i]); i++
                }
            }

            text[i] == '*' || text[i] == '_' -> {
                val marker = text[i]
                val close = text.indexOf(marker, i + 1)
                if (close > i + 1) {
                    flush()
                    segments += MdSegment.Italic(text.substring(i + 1, close))
                    i = close + 1
                } else {
                    plain.append(text[i]); i++
                }
            }

            else -> {
                plain.append(text[i]); i++
            }
        }
    }
    flush()
    return segments
}

private val WIKILINK = Regex("""\[\[([^\]|#]+)(?:#[^\]|]*)?(?:\|[^\]]*)?]]""")

/** All wikilink targets in [body], trimmed, in order, duplicates kept. */
fun extractWikiLinks(body: String): List<String> =
    WIKILINK.findAll(body).map { it.groupValues[1].trim() }.filter { it.isNotEmpty() }.toList()

/** Title comparison key: wikilinks resolve case-insensitively. */
fun noteTitleKey(title: String): String = title.trim().lowercase()

/** Resolve a wikilink target to a note, or null if it does not exist yet. */
fun resolveWikiLink(notes: List<Note>, target: String): Note? {
    val key = noteTitleKey(target)
    return notes.firstOrNull { noteTitleKey(it.title) == key }
}

/** Notes (other than [note] itself) whose body links to [note]'s title. */
fun backlinksOf(notes: List<Note>, note: Note): List<Note> {
    val key = noteTitleKey(note.title)
    return notes.filter { other ->
        other.id != note.id &&
            extractWikiLinks(other.body).any { noteTitleKey(it) == key }
    }
}

/** Distinct notes [note] links to that actually exist. */
fun outgoingLinksOf(notes: List<Note>, note: Note): List<Note> =
    extractWikiLinks(note.body)
        .mapNotNull { resolveWikiLink(notes, it) }
        .filter { it.id != note.id }
        .distinctBy { it.id }

/** Wikilink targets in [note] that have no note yet (tap = create). */
fun unresolvedLinksOf(notes: List<Note>, note: Note): List<String> =
    extractWikiLinks(note.body)
        .filter { resolveWikiLink(notes, it) == null }
        .distinctBy { noteTitleKey(it) }

/**
 * Graph edges as (fromId, toId) pairs between existing notes.
 * Self-links and duplicate edges are dropped; direction is kept so the
 * UI can list "A to B" connections honestly.
 */
fun graphEdges(notes: List<Note>): List<Pair<Long, Long>> {
    val edges = LinkedHashSet<Pair<Long, Long>>()
    for (note in notes) {
        for (target in extractWikiLinks(note.body)) {
            val resolved = resolveWikiLink(notes, target) ?: continue
            if (resolved.id != note.id) edges += note.id to resolved.id
        }
    }
    return edges.toList()
}

/** One-line plain-text preview of a note body for list cards. */
fun notePreview(body: String, maxChars: Int = 140): String {
    val plain = body
        .replace(WIKILINK) { it.groupValues[1].trim() }
        .replace(Regex("""(?m)^\s{0,3}#{1,6}\s+"""), "")
        .replace(Regex("""(?m)^\s*[-*]\s+\[( |x|X)]\s+"""), "")
        .replace(Regex("""(?m)^\s*[-*]\s+"""), "")
        .replace("**", "")
        .replace("`", "")
        .replace(Regex("""\s+"""), " ")
        .trim()
    return if (plain.length > maxChars) plain.take(maxChars).trimEnd() + "…" else plain
}

/*
 * #tag di body (v1.8.0). Aturan: "#" langsung diikuti huruf, lalu
 * huruf/angka/-/_; tidak boleh didahului huruf/angka/# (jadi heading
 * "# Judul" dan wikilink [[Judul#bab]] tidak ikut terhitung).
 * Hasil lowercase, unik, urut kemunculan pertama.
 */
private val TAG = Regex("""(?<![\w#])#([A-Za-z][A-Za-z0-9_-]*)""")

fun extractTags(body: String): List<String> =
    TAG.findAll(body).map { it.groupValues[1].lowercase() }.distinct().toList()

/** Jumlah kata kasar buat kartu/editor: token non-spasi di body. */
fun wordCount(body: String): Int =
    body.split(Regex("""\s+""")).count { it.isNotBlank() }

private val CHECKBOX_LINE = Regex("""(?m)^\s*[-*]\s+\[( |x|X)]""")

/** (selesai, total) checkbox "- [ ]" / "- [x]" di [body]. */
fun checkboxCounts(body: String): Pair<Int, Int> {
    var done = 0
    var total = 0
    CHECKBOX_LINE.findAll(body).forEach { match ->
        total++
        if (match.groupValues[1].lowercase() == "x") done++
    }
    return done to total
}
