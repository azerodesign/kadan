package com.azerostudio.kadan.ui.notes

import com.azerostudio.kadan.ui.theme.LocalAppearance
import androidx.compose.ui.unit.sp

import com.azerostudio.kadan.ui.guide
import com.azerostudio.kadan.ui.Tour
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.itemsIndexed
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.activity.result.PickVisualMediaRequest
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.graphics.SolidColor
import android.graphics.Bitmap
import android.net.Uri
import androidx.core.content.FileProvider
import com.azerostudio.kadan.R
import com.azerostudio.kadan.data.Note
import com.azerostudio.kadan.data.NoteAttachment
import com.azerostudio.kadan.data.attachmentList
import com.azerostudio.kadan.data.encodeAttachments
import com.azerostudio.kadan.data.parseAttachments
import com.azerostudio.kadan.ui.KadanCat
import com.azerostudio.kadan.ui.KadanCatVariant
import com.azerostudio.kadan.ui.kadanCatForNow
import com.azerostudio.kadan.ui.theme.HeroEnterTransition
import com.azerostudio.kadan.ui.theme.KnoteAccents
import com.azerostudio.kadan.ui.theme.statEnterTransition
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.SecureRandom
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.sin
import org.json.JSONObject
import com.azerostudio.kadan.ui.theme.KadanIcons

/*
 * NotesScreen / Knote — v2.0.0 richer (owner: masih terlalu plain).
 * List: cover gradien+ikon per knote, warna/label pilihan, filter
 * label/#tag/arsip/sampah, seksi Disematkan + Terbaru, urut
 * terbaru/terlama/judul, toggle grid/daftar, sorot pencarian,
 * template Rapat/Jurnal/Ide/PR/Belanja.
 * Editor: mode Baca (WYSIWYG-lite, simbol markdown disembunyikan,
 * heading/tebal/miring/kutipan/kode/checkbox terformat) vs Tulis
 * (markdown + toolbar), properti di bottom sheet terpisah
 * (v2.0.9, bukan panel inline di atas editor; warna royal, ikon cover,
 * label, pengingat, gambar galeri lokal), statistik kata/waktu baca/
 * progres checklist, backlinks + tautan keluar, duplikat,
 * bagikan/ekspor .md & .txt, arsip & sampah (pulihkan/hapus permanen).
 * Pin, wikilink, graph, autosave dari versi sebelumnya tetap.
 */

private sealed interface NotesDestination {
    data object List : NotesDestination
    data object Graph : NotesDestination
    data class Editor(
        val noteId: Long?,
        val initialTitle: String,
        val startInPreview: Boolean,
        val initialBody: String = ""
    ) : NotesDestination
}

private val NoteDateFormat: DateTimeFormatter =
    DateTimeFormatter.ofPattern("d MMM yyyy · HH.mm", Locale.forLanguageTag("id-ID"))
private val NoteZone: ZoneId = ZoneId.of("Asia/Jakarta")

private fun noteDateLabel(epochMillis: Long): String =
    Instant.ofEpochMilli(epochMillis).atZone(NoteZone).format(NoteDateFormat)

private fun uniqueNewNoteTitle(notes: List<Note>): String {
    val taken = notes.map { noteTitleKey(it.title) }.toSet()
    if (noteTitleKey("Knote baru") !in taken) return "Knote baru"
    var n = 2
    while (noteTitleKey("Knote baru $n") in taken) n++
    return "Knote baru $n"
}

private fun uniqueTitle(base: String, notes: List<Note>): String {
    val taken = notes.map { noteTitleKey(it.title) }.toSet()
    if (noteTitleKey(base) !in taken) return base
    var n = 2
    while (noteTitleKey("$base $n") in taken) n++
    return "$base $n"
}

private fun relativeTimeLabel(epochMillis: Long, now: Long): String {
    val diff = (now - epochMillis).coerceAtLeast(0)
    val minutes = diff / 60_000
    val hours = diff / 3_600_000
    val days = diff / 86_400_000
    return when {
        minutes < 1 -> "baru saja"
        minutes < 60 -> "$minutes mnt lalu"
        hours < 24 -> "$hours jam lalu"
        days == 1L -> "kemarin"
        days < 7 -> "$days hari lalu"
        else -> noteDateLabel(epochMillis)
    }
}

/** Warna knote: pilihan user (colorIndex) menang, -1 = hash otomatis. */
private fun knoteAccent(accents: List<Pair<Color, Color>>, note: Note): Pair<Color, Color> {
    if (note.colorIndex in accents.indices) return accents[note.colorIndex]
    val seed = extractTags(note.body).firstOrNull() ?: note.title.lowercase()
    return accents[seed.hashCode().mod(accents.size)]
}

private fun knoteAccent(accents: List<Pair<Color, Color>>, colorIndex: Int, title: String, body: String): Pair<Color, Color> {
    if (colorIndex in accents.indices) return accents[colorIndex]
    val seed = extractTags(body).firstOrNull() ?: title.lowercase()
    return accents[seed.hashCode().mod(accents.size)]
}

/** Ikon cover per knote: kunci stabil di DB -> drawable vektor. */
private val KnoteIconKeys: List<Pair<String, String>> = listOf(
    "" to "Knote", "school" to "Sekolah", "briefcase" to "Kerja",
    "heart" to "Pribadi", "plan" to "Rencana", "checklist" to "Checklist",
    "flame" to "Semangat", "graph" to "Ide", "flag" to "Target",
    "layers" to "Koleksi", "trophy" to "Pencapaian", "focus" to "Fokus",
    "bag" to "Belanja", "people" to "Orang"
)

private fun knoteIconRes(icon: String): Int = when (icon) {
    "school" -> R.drawable.ic_cat_school
    "briefcase" -> R.drawable.ic_cat_briefcase
    "heart" -> R.drawable.ic_cat_heart
    "plan" -> R.drawable.ic_cat_plan
    "checklist" -> KadanIcons.Tasks.solid
    "flame" -> KadanIcons.Flame.solid
    "graph" -> KadanIcons.Chart.solid
    "flag" -> KadanIcons.Flag.solid
    "layers" -> KadanIcons.Layers.solid
    "trophy" -> KadanIcons.Trophy.solid
    "focus" -> KadanIcons.Session.solid
    "bag" -> R.drawable.ic_cat_bag
    "people" -> R.drawable.ic_cat_people
    else -> KadanIcons.Note.solid
}

private val KnoteLabelSuggestions = listOf(
    "Sekolah", "PR", "Ide", "Pribadi", "Kerja", "Belanja", "Jurnal"
)

/** Estimasi waktu baca: ~180 kata/menit, minimal 1 kalau ada isi. */
private fun readingMinutes(words: Int): Int =
    if (words == 0) 0 else ceil(words / 180.0).toInt().coerceAtLeast(1)

/** Sorot semua kemunculan [query] (case-insensitive) di [text]. */
private fun highlightedText(text: String, query: String, highlight: Color): AnnotatedString {
    val q = query.trim()
    if (q.isEmpty()) return AnnotatedString(text)
    return buildAnnotatedString {
        var index = 0
        while (index < text.length) {
            val found = text.indexOf(q, index, ignoreCase = true)
            if (found < 0) {
                append(text.substring(index))
                break
            }
            if (found > index) append(text.substring(index, found))
            withStyle(
                SpanStyle(background = highlight, fontWeight = FontWeight.ExtraBold)
            ) { append(text.substring(found, found + q.length)) }
            index = found + q.length
        }
    }
}

/** Decode gambar lampiran dengan downsample (foto galeri bisa besar). */
private fun loadNoteBitmap(file: File, maxSide: Int = 1024): ImageBitmap? {
    if (!file.exists()) return null
    return try {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        var sample = 1
        while (bounds.outWidth / sample > maxSide || bounds.outHeight / sample > maxSide) {
            sample *= 2
        }
        val options = BitmapFactory.Options().apply { inSampleSize = sample }
        BitmapFactory.decodeFile(file.absolutePath, options)?.asImageBitmap()
    } catch (_: Exception) {
        null
    }
}

/**
 * v2.0.2: decode bitmap JANGAN di main thread saat komposisi.
 * Dulu remember { loadNoteBitmap(...) } membaca+decode file secara
 * sinkron tiap kartu knote masuk viewport (dan editor 1024px) —
 * sumber jank scroll grid Knote. Sekarang di Dispatchers.IO,
 * kartu tampil dulu dengan cover gradien lalu gambar menyusul.
 */
// Cache bitmap knote (v2.0.4): dulu kartu yang keluar-masuk
// viewport saat scroll men-decode ulang gambarnya dari disk
// (flicker cover + churn IO). Kunci path+maxSide; file lampiran
// tidak pernah diubah di tempat (nama file baru tiap ganti).
private val noteBitmapCache = object : android.util.LruCache<String, ImageBitmap>(16 * 1024 * 1024) {
    override fun sizeOf(key: String, value: ImageBitmap) = value.width * value.height * 4
}

@Composable
private fun rememberNoteBitmap(imagePath: String, maxSide: Int): ImageBitmap? {
    val context = LocalContext.current
    val cacheKey = "$imagePath@$maxSide"
    val bitmap by produceState<ImageBitmap?>(
        initialValue = if (imagePath.isBlank()) null else noteBitmapCache.get(cacheKey),
        imagePath, maxSide
    ) {
        if (imagePath.isBlank() || value != null) return@produceState
        value = withContext(Dispatchers.IO) {
            loadNoteBitmap(noteImageFile(context, imagePath), maxSide = maxSide)
        }?.also { noteBitmapCache.put(cacheKey, it) }
    }
    return bitmap
}

private fun noteImageFile(context: Context, imagePath: String): File =
    File(File(context.filesDir, "knote_images"), imagePath)

/**
 * Salin gambar pilihan ke penyimpanan lokal Knote dengan kompresi
 * wajar: sisi terpanjang maks 1600px, JPEG kualitas 82. File hasil
 * persisten di filesDir/knote_images (selamat restart/update) dan
 * ikut backup ZIP. Mengembalikan nama file, null kalau gagal.
 */
private fun importKnoteImage(context: Context, uri: Uri): String? = try {
    val resolver = context.contentResolver
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    resolver.openInputStream(uri)?.use {
        BitmapFactory.decodeStream(it, null, bounds)
    }
    var sample = 1
    while (bounds.outWidth / sample > 1600 || bounds.outHeight / sample > 1600) {
        sample *= 2
    }
    val bitmap = resolver.openInputStream(uri)?.use {
        BitmapFactory.decodeStream(
            it, null, BitmapFactory.Options().apply { inSampleSize = sample }
        )
    }
    if (bitmap == null) {
        null
    } else {
        val dir = File(context.filesDir, "knote_images").apply { mkdirs() }
        val name = "knote_${System.currentTimeMillis()}_${(0..99999).random()}.jpg"
        File(dir, name).outputStream().use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 82, out)
        }
        bitmap.recycle()
        name
    }
} catch (_: Exception) {
    null
}

/** Bagikan/ekspor knote sebagai file .md atau .txt lewat share sheet. */
private fun shareNoteFile(context: Context, title: String, body: String, markdown: Boolean) {
    try {
        val dir = File(context.cacheDir, "knote_export").apply { mkdirs() }
        val safe = title.ifBlank { "knote" }
            .replace(Regex("""[\\/:*?"<>|]"""), "-").take(60).trim()
            .ifBlank { "knote" }
        val ext = if (markdown) "md" else "txt"
        val file = File(dir, "$safe.$ext")
        file.writeText(if (markdown) "# $title\n\n$body\n" else "$title\n\n${notePreview(body, 100_000)}\n")
        val uri = FileProvider.getUriForFile(
            context, "${context.packageName}.fileprovider", file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Bagikan knote"))
    } catch (_: Exception) {
        // Share sheet gagal dibuka: jangan crash editor.
    }
}


/* ---- v2.0.11: Knote Harian + fondasi share link ---- */
private const val DAILY_LABEL = "Harian"

private fun dailyDateOf(note: Note): LocalDate =
    Instant.ofEpochMilli(note.createdAt).atZone(NoteZone).toLocalDate()

private fun isDailyNote(note: Note): Boolean =
    note.label.equals(DAILY_LABEL, ignoreCase = true) &&
        !note.archived && note.trashedAt == 0L

/** Terisi beneran = ada baris tulisan di luar heading/template. */
private fun dailyHasWriting(note: Note): Boolean =
    note.body.lineSequence().any { raw ->
        val line = raw.trim()
        line.isNotEmpty() && !line.startsWith("#") &&
            line != "- [ ]" && line != "-" &&
            line.removePrefix("- [ ]").removePrefix("-").trim().isNotEmpty()
    }

private fun dailyWrittenDays(notes: List<Note>): Set<LocalDate> =
    notes.filter { isDailyNote(it) && dailyHasWriting(it) }
        .map { dailyDateOf(it) }.toSet()

/** Streak nulis: hari beruntun terisi, berakhir hari ini/kemarin. */
private fun dailyStreak(notes: List<Note>, today: LocalDate): Int {
    val days = dailyWrittenDays(notes)
    var cursor = when {
        today in days -> today
        today.minusDays(1) in days -> today.minusDays(1)
        else -> return 0
    }
    var streak = 0
    while (cursor in days) {
        streak++
        cursor = cursor.minusDays(1)
    }
    return streak
}

private fun escapeHtml(text: String): String = text
    .replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
    .replace("\"", "&quot;")

private fun inlineHtml(text: String): String {
    var out = escapeHtml(text)
    out = out.replace(Regex("""\[\[([^\]]+)\]\]"""), "$1")
    out = out.replace(Regex("""\*\*([^*]+)\*\*"""), "<strong>$1</strong>")
    out = out.replace(Regex("""(?<!\*)\*([^*]+)\*(?!\*)"""), "<em>$1</em>")
    out = out.replace(Regex("~~([^~]+)~~"), "<del>$1</del>")
    out = out.replace(Regex("`([^`]+)`"), "<code>$1</code>")
    return out
}

/**
 * Halaman HTML bersih satu file buat satu knote — format yang sama
 * yang nanti disajikan backend share-link begitu domain dipasang.
 * Tanpa script, tanpa aset luar.
 */
private fun noteHtmlPage(title: String, body: String): String {
    val sb = StringBuilder()
    var inList = false
    fun closeList() { if (inList) { sb.append("</ul>\n"); inList = false } }
    for (raw in body.lineSequence()) {
        val line = raw.trimEnd()
        val trimmed = line.trim()
        when {
            trimmed.isEmpty() -> closeList()
            trimmed.startsWith("### ") -> { closeList(); sb.append("<h3>").append(inlineHtml(trimmed.drop(4))).append("</h3>\n") }
            trimmed.startsWith("## ") -> { closeList(); sb.append("<h2>").append(inlineHtml(trimmed.drop(3))).append("</h2>\n") }
            trimmed.startsWith("# ") -> { closeList(); sb.append("<h1>").append(inlineHtml(trimmed.drop(2))).append("</h1>\n") }
            trimmed.startsWith("- [x] ") || trimmed.startsWith("- [X] ") -> {
                if (!inList) { sb.append("<ul>\n"); inList = true }
                sb.append("<li>☑ ").append(inlineHtml(trimmed.drop(6))).append("</li>\n")
            }
            trimmed.startsWith("- [ ] ") -> {
                if (!inList) { sb.append("<ul>\n"); inList = true }
                sb.append("<li>☐ ").append(inlineHtml(trimmed.drop(6))).append("</li>\n")
            }
            trimmed.startsWith("- ") || trimmed.startsWith("* ") -> {
                if (!inList) { sb.append("<ul>\n"); inList = true }
                sb.append("<li>").append(inlineHtml(trimmed.drop(2))).append("</li>\n")
            }
            trimmed.startsWith("> ") -> { closeList(); sb.append("<blockquote>").append(inlineHtml(trimmed.drop(2))).append("</blockquote>\n") }
            else -> { closeList(); sb.append("<p>").append(inlineHtml(trimmed)).append("</p>\n") }
        }
    }
    closeList()
    val safeTitle = escapeHtml(title.ifBlank { "Knote" })
    return "<!doctype html>\n<html lang=\"id\"><head><meta charset=\"utf-8\">" +
        "<meta name=\"viewport\" content=\"width=device-width,initial-scale=1\">" +
        "<title>$safeTitle</title><style>" +
        "body{font-family:system-ui,sans-serif;max-width:680px;margin:40px auto;" +
        "padding:0 20px;line-height:1.65;color:#18181b;background:#fff}" +
        "h1{font-size:28px}h2{font-size:21px;margin-top:28px}h3{font-size:17px}" +
        "blockquote{border-left:3px solid #d4d4d8;margin:0;padding-left:14px;color:#52525b}" +
        "code{background:#f4f4f5;padding:1px 5px;border-radius:5px}" +
        "footer{margin-top:48px;color:#a1a1aa;font-size:13px}</style></head>" +
        "<body><h1>$safeTitle</h1>\n" + sb.toString() +
        "<footer>Dibagikan dari Knote · Kadan</footer></body></html>"
}

private fun shareNoteHtml(context: Context, title: String, body: String) {
    try {
        val dir = File(context.cacheDir, "knote_export").apply { mkdirs() }
        val safe = title.ifBlank { "knote" }
            .replace(Regex("[\\\\/:*?\"<>|]"), "-").take(60).trim()
            .ifBlank { "knote" }
        val file = File(dir, "$safe.html")
        file.writeText(noteHtmlPage(title, body))
        val uri = FileProvider.getUriForFile(
            context, context.packageName + ".fileprovider", file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/html"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Bagikan halaman knote"))
    } catch (_: Exception) {
        // Share sheet gagal dibuka: jangan crash.
    }
}

private fun newShareToken(): String {
    val bytes = ByteArray(16)
    SecureRandom().nextBytes(bytes)
    return bytes.joinToString("") { "%02x".format(it) }
}

/*
 * Share link publik Knote (v2.0.13) — kadan.my.id hidup.
 *
 * Token share yang sudah ada sejak v2.0.11 (tersimpan lokal per
 * knote) jadi token link publik: https://kadan.my.id/note/<token> (alias lama /s/).
 * Upload/hapus ke API Kadan di Vercel memakai rahasia
 * pemilik terpisah (header X-Kadan-Owner, dibuat sekali, hanya
 * disimpan lokal di HP ini, tidak pernah ada di link) — jadi
 * penerima link hanya bisa membaca, tidak bisa menimpa/mematikan.
 * Matikan/ganti link = DELETE sungguhan di backend, link lama
 * langsung 404. Isi yang terbit adalah salinan saat tombol
 * Buat/Perbarui ditekan; edit sesudahnya tidak otomatis terbit.
 */
private const val SHARE_BASE = "https://kadan.my.id"

internal fun shareLinkOf(token: String): String = "$SHARE_BASE/note/$token"

private fun newOwnerSecret(): String {
    val bytes = ByteArray(32)
    SecureRandom().nextBytes(bytes)
    return bytes.joinToString("") { "%02x".format(it) }
}

// Run on IO before PUT. A timeout can happen after the server wrote the
// note. Keep the token for retries and revocation even across process death.
internal fun stageShare(
    prefs: android.content.SharedPreferences,
    noteId: Long,
    token: String,
    owner: String
): Boolean {
    val confirmed = prefs.getString("token_$noteId", null) == token &&
        prefs.getBoolean("published_$noteId", false)
    return prefs.edit()
        .putString("owner_secret", owner)
        .putString("token_$noteId", token)
        .putBoolean("published_$noteId", confirmed)
        .commit()
}

internal fun validShareReply(method: String, token: String, body: String, imageCount: Int = 0): Boolean {
    val reply = runCatching { JSONObject(body) }.getOrNull() ?: return false
    if (reply.opt("ok") != true) return false
    if (imageCount > 0 && reply.opt("imageCount") != imageCount) return false
    return when (method) {
        "PUT" -> if (reply.has("noteUrl")) reply.opt("noteUrl") == shareLinkOf(token)
            else reply.opt("url") == "$SHARE_BASE/s/$token"
        // A repeat DELETE is idempotent even if the previous reply was lost.
        "DELETE" -> reply.opt("deleted") is Boolean
        else -> false
    }
}

/** PUT/DELETE ke backend share. Null = sukses, selain itu pesan gagal. */
private suspend fun shareRequest(
    method: String,
    token: String,
    ownerSecret: String,
    payload: ByteArray?,
    imageCount: Int = 0
): String? = withContext(Dispatchers.IO) {
    try {
        val conn = URL("$SHARE_BASE/api/share/$token")
            .openConnection() as HttpURLConnection
        try {
            // Never forward a note or its owner capability to a redirect target.
            conn.instanceFollowRedirects = false
            conn.requestMethod = method
            conn.connectTimeout = 15_000
            conn.readTimeout = 15_000
            conn.setRequestProperty("X-Kadan-Owner", ownerSecret)
            if (payload != null) {
                conn.doOutput = true
                conn.setRequestProperty("Content-Type", "application/json")
                conn.outputStream.use { it.write(payload) }
            }
            val code = conn.responseCode
            when (code) {
                200 -> {
                    val reply = conn.inputStream.bufferedReader().use { it.readText() }
                    if (validShareReply(method, token, reply, imageCount)) null
                    else "Layanan berbagi belum mengonfirmasi perubahan. Coba lagi nanti."
                }
                in 300..399 -> "Alamat layanan berbagi dialihkan. Perubahan belum dikonfirmasi."
                503 -> "Layanan berbagi belum tersedia. Coba lagi nanti."
                429 -> "Terlalu banyak permintaan. Coba lagi dalam satu menit."
                403 -> "Link ini terikat rahasia pemilik lain. " +
                    "Ganti link buat membuat yang baru."
                413 -> "Knote terlalu besar buat dibagikan lewat link."
                else -> "Server menjawab $code. Coba lagi sebentar."
            }
        } finally {
            conn.disconnect()
        }
    } catch (_: Exception) {
        "Tidak bisa menghubungi kadan.my.id. Cek koneksi lalu coba lagi."
    }
}

private data class KnoteTemplate(
    val label: String,
    val titleBase: String,
    val body: String,
    val icon: String,
    val noteLabel: String
)

private fun knoteTemplates(todayLabel: String): List<KnoteTemplate> = listOf(
    KnoteTemplate(
        "Rapat", "Rapat $todayLabel",
        "# Rapat $todayLabel\n\n## Peserta\n- \n\n## Agenda\n1. \n2. \n\n" +
            "## Catatan\n\n## Keputusan\n- \n\n## Tindak lanjut\n- [ ] \n\n#rapat\n",
        "people", "Kerja"
    ),
    KnoteTemplate(
        "Jurnal", "Jurnal $todayLabel",
        "# Jurnal $todayLabel\n\n## Hari ini\n- \n\n## Yang disyukuri\n- \n\n" +
            "## Besok\n- [ ] \n\n#jurnal\n",
        "heart", "Jurnal"
    ),
    KnoteTemplate(
        "Ide", "Ide baru",
        "# Ide\n\n## Masalah\n\n## Solusi\n\n## Langkah pertama\n- [ ] \n\n" +
            "## Risiko\n- \n\n#ide\n",
        "graph", "Ide"
    ),
    KnoteTemplate(
        "PR", "PR $todayLabel",
        "# PR $todayLabel\n\n## Tugas\n- [ ] \n- [ ] \n\n## Catatan\n\n#pr #sekolah\n",
        "school", "PR"
    ),
    KnoteTemplate(
        "Belanja", "Belanja $todayLabel",
        "# Belanja $todayLabel\n\n- [ ] \n- [ ] \n- [ ] \n\n" +
            "## Estimasi budget\nRp \n\n#belanja\n",
        "bag", "Belanja"
    )
)

@Composable
internal fun NotesScreen(
    notes: List<Note>,
    onCreateNote: (title: String, body: String, onCreated: (Long) -> Unit) -> Unit,
    onSaveNote: (note: Note, title: String, body: String) -> Unit,
    onTogglePinned: (Note) -> Unit,
    onDeleteNote: (Note) -> Unit,
    onUpdateNote: (Note) -> Unit,
    onDuplicateNote: (note: Note, newTitle: String, onCreated: (Long) -> Unit) -> Unit,
    onBack: () -> Unit,
    editorTutorial: Boolean = false,
    startWithNewNote: Boolean = false,
    openNoteTitle: String? = null,
    isActivePage: Boolean = true,
    onEditorOpenChange: (Boolean) -> Unit = {},
    onImportNotes: (List<Note>, (Int) -> Unit) -> Unit = { _, done -> done(0) }
) {
    var destination by remember {
        val linked = openNoteTitle?.let { title ->
            notes.firstOrNull {
                it.title.equals(title.trim(), ignoreCase = true) &&
                    !it.archived && it.trashedAt == 0L
            }
        }
        mutableStateOf<NotesDestination>(
            when {
                linked != null ->
                    NotesDestination.Editor(linked.id, linked.title, startInPreview = true)
                startWithNewNote ->
                    NotesDestination.Editor(null, uniqueNewNoteTitle(notes), false)
                else -> NotesDestination.List
            }
        )
    }

    // An untouched draft never calls onCreateNote. Existing editors stay intact.
    LaunchedEffect(editorTutorial, isActivePage) {
        if (editorTutorial && isActivePage && destination == NotesDestination.List) {
            destination = NotesDestination.Editor(null, uniqueNewNoteTitle(notes), false)
        }
    }
    fun openNote(note: Note) {
        destination = NotesDestination.Editor(note.id, note.title, startInPreview = true)
    }

    fun createAndOpen(title: String, body: String = "") {
        onCreateNote(title, body) { id ->
            destination = NotesDestination.Editor(
                id, title, startInPreview = false, initialBody = body
            )
        }
    }

    // v3.2.2: Knote halaman pager asli, BUKAN Dialog fullscreen.
    // Dialog lama ikut ter-compose dari halaman tetangga pager
    // (beyondViewport) sehingga swipe ke Calendar membuka Knote,
    // dan navbar/swipe tertutup dialog. BackHandler hanya aktif
    // saat halaman Knote yang sedang terlihat.
    LaunchedEffect(destination, isActivePage) {
        onEditorOpenChange(isActivePage && destination != NotesDestination.List)
    }
    BackHandler(enabled = isActivePage) {
        when (destination) {
            NotesDestination.List -> onBack()
            else -> destination = NotesDestination.List
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize().imePadding(),
        color = MaterialTheme.colorScheme.background
    ) {
            when (val dest = destination) {
                NotesDestination.List -> NotesList(
                    notes = notes,
                    onOpenNote = ::openNote,
                    onNewNote = {
                        destination = NotesDestination.Editor(
                            null, uniqueNewNoteTitle(notes), false
                        )
                    },
                    onNewFromTemplate = { template ->
                        val title = uniqueTitle(template.titleBase, notes)
                        onCreateNote(title, template.body) { id ->
                            onUpdateNote(
                                Note(
                                    id = id, title = title, body = template.body,
                                    icon = template.icon, label = template.noteLabel
                                )
                            )
                            destination = NotesDestination.Editor(
                                id, title, startInPreview = false,
                                initialBody = template.body
                            )
                        }
                    },
                    onOpenDaily = {
                        val today = LocalDate.now(NoteZone)
                        val existing = notes.firstOrNull {
                            isDailyNote(it) && dailyDateOf(it) == today
                        }
                        if (existing != null) {
                            openNote(existing)
                        } else {
                            val label = today.format(
                                DateTimeFormatter.ofPattern(
                                    "d MMM yyyy", Locale.forLanguageTag("id-ID")
                                )
                            )
                            val title = uniqueTitle("Harian $label", notes)
                            val body = "# Harian $label\n\n## Hari ini\n\n" +
                                "## Yang disyukuri\n\n## Besok\n- [ ] \n"
                            onCreateNote(title, body) { id ->
                                onUpdateNote(
                                    Note(
                                        id = id, title = title, body = body,
                                        icon = "heart", label = DAILY_LABEL
                                    )
                                )
                                destination = NotesDestination.Editor(
                                    id, title, startInPreview = false,
                                    initialBody = body
                                )
                            }
                        }
                    },
                    onTogglePinned = onTogglePinned,
                    onDeleteNote = onDeleteNote,
                    onUpdateNote = onUpdateNote,
                    onDuplicateNote = onDuplicateNote,
                    onOpenGraph = { destination = NotesDestination.Graph },
                    onImportNotes = onImportNotes,
                    onBack = onBack
                )

                NotesDestination.Graph -> NotesGraph(
                    notes = notes.filter { !it.archived && it.trashedAt == 0L },
                    onOpenNote = ::openNote,
                    onBack = { destination = NotesDestination.List }
                )

                is NotesDestination.Editor -> key(dest.noteId, dest.initialTitle) {
                    NoteEditor(
                        notes = notes,
                        noteId = dest.noteId,
                        initialTitle = dest.initialTitle,
                        initialBody = dest.initialBody,
                        startInPreview = dest.startInPreview,
                        onCreateNote = onCreateNote,
                        onSaveNote = onSaveNote,
                        onTogglePinned = onTogglePinned,
                        onDeleteNote = { note ->
                            onDeleteNote(note)
                            destination = NotesDestination.List
                        },
                        onUpdateNote = onUpdateNote,
                        onDuplicateNote = onDuplicateNote,
                        onOpenNote = ::openNote,
                        onCreateAndOpen = ::createAndOpen,
                        onBackToList = { destination = NotesDestination.List }
                    )
                }
            }
    }
}

@Composable
private fun NotesHeader(
    title: String,
    subtitle: String,
    onBack: () -> Unit,
    actions: @Composable () -> Unit = {}
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
    ) {
        IconButton(onClick = onBack, modifier = Modifier.size(44.dp)) {
            Icon(
                painterResource(KadanIcons.ArrowLeft.solid),
                contentDescription = "Kembali",
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(22.dp)
            )
        }
        Column(Modifier.weight(1f).padding(start = 2.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        actions()
    }
}

private sealed interface KnoteFilter {
    data object All : KnoteFilter
    data object Pinned : KnoteFilter
    data object Archived : KnoteFilter
    data object Trash : KnoteFilter
    data class Tag(val name: String) : KnoteFilter
    data class Label(val name: String) : KnoteFilter
}

internal enum class KnoteSort(val label: String) { RECENT("Terbaru"), OLDEST("Terlama"), TITLE("A–Z") }

internal fun List<Note>.knoteSorted(sort: KnoteSort) = sortedWith(
    when (sort) {
        KnoteSort.RECENT -> compareByDescending<Note> { it.updatedAt }
        KnoteSort.OLDEST -> compareBy<Note> { it.updatedAt }
        KnoteSort.TITLE -> compareBy<Note> { it.title.lowercase() }
    }.thenByDescending { it.id }
)

internal fun activeSections(matches: List<Note>, sort: KnoteSort): List<Pair<String, List<Note>>> {
    val (pinned, other) = matches.knoteSorted(sort).partition { it.pinned }
    return buildList {
        if (pinned.isNotEmpty()) add("Disematkan" to pinned)
        if (other.isNotEmpty()) add((if (pinned.isEmpty()) "Semua Knote" else "Catatan lainnya") to other)
    }
}
private enum class KnoteViewMode { GRID, LIST }

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class, androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun NotesList(
    notes: List<Note>,
    onOpenNote: (Note) -> Unit,
    onOpenDaily: () -> Unit,
    onNewNote: () -> Unit,
    onNewFromTemplate: (KnoteTemplate) -> Unit,
    onTogglePinned: (Note) -> Unit,
    onDeleteNote: (Note) -> Unit,
    onUpdateNote: (Note) -> Unit,
    onDuplicateNote: (note: Note, newTitle: String, onCreated: (Long) -> Unit) -> Unit,
    onOpenGraph: () -> Unit,
    onImportNotes: (List<Note>, (Int) -> Unit) -> Unit = { _, done -> done(0) },
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val backupScope = rememberCoroutineScope()
    var backupStatus by remember { mutableStateOf("") }
    val backupExporter = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        if (uri != null) {
            backupScope.launch {
                backupStatus = try {
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            KnoteBackup.write(context, notes, out)
                        } ?: error("tidak bisa membuka file tujuan")
                    }
                    "Backup ${notes.size} knote + lampiran tersimpan."
                } catch (e: Exception) {
                    "Backup gagal: ${e.message}"
                }
            }
        }
    }
    val backupImporter = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            backupScope.launch {
                try {
                    val imported = withContext(Dispatchers.IO) {
                        context.contentResolver.openInputStream(uri)?.use { input ->
                            KnoteBackup.read(context, input)
                        } ?: error("tidak bisa membuka file backup")
                    }
                    onImportNotes(imported) { count ->
                        backupStatus = "Restore selesai: $count knote dipulihkan."
                    }
                } catch (e: Exception) {
                    backupStatus = "Restore gagal: ${e.message}"
                }
            }
        }
    }
    val prefs = remember {
        context.getSharedPreferences("kadan_knote_ui", Context.MODE_PRIVATE)
    }
    var searching by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf<KnoteFilter>(KnoteFilter.All) }
    var sort by remember {
        mutableStateOf(
            runCatching { KnoteSort.valueOf(prefs.getString("sort", "RECENT") ?: "RECENT") }
                .getOrDefault(KnoteSort.RECENT)
        )
    }
    var viewMode by remember {
        mutableStateOf(
            runCatching { KnoteViewMode.valueOf(prefs.getString("view", "GRID") ?: "GRID") }
                .getOrDefault(KnoteViewMode.GRID)
        )
    }
    var permanentDeleteCandidate by remember { mutableStateOf<Note?>(null) }
    var shareCandidate by remember { mutableStateOf<Note?>(null) }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(60_000)
            now = System.currentTimeMillis()
        }
    }

    val active = remember(notes) { notes.filter { !it.archived && it.trashedAt == 0L } }
    val archived = remember(notes) { notes.filter { it.archived && it.trashedAt == 0L } }
    val trashed = remember(notes) { notes.filter { it.trashedAt != 0L } }
    // Jumlah link per knote dihitung sekali (v2.0.4). Dulu dihitung
    // di dalam item grid: tiap kartu menjalankan regex wikilink +
    // resolve ke semua knote (O(n^2)) di main thread saat scroll.
    val linkCounts = remember(active) {
        active.associate { note ->
            note.id to (outgoingLinksOf(active, note).size +
                unresolvedLinksOf(active, note).size)
        }
    }
    val allTags = remember(active) {
        active.flatMap { extractTags(it.body) }
            .groupingBy { it }.eachCount().entries
            .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
            .map { it.key }
    }
    val allLabels = remember(active, archived) {
        (active + archived).map { it.label.trim() }.filter { it.isNotEmpty() }
            .groupingBy { it }.eachCount().entries
            .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
            .map { it.key }
    }
    LaunchedEffect(allTags, allLabels) {
        when (val current = filter) {
            is KnoteFilter.Tag -> if (current.name !in allTags) filter = KnoteFilter.All
            is KnoteFilter.Label -> if (current.name !in allLabels) filter = KnoteFilter.All
            else -> Unit
        }
    }

    val sections: List<Pair<String?, List<Note>>> =
        remember(notes, query, filter, sort) {
            val q = query.trim()
            fun matches(note: Note): Boolean = q.isEmpty() ||
                note.title.contains(q, ignoreCase = true) ||
                note.body.contains(q, ignoreCase = true) ||
                note.label.contains(q, ignoreCase = true)
            fun sorted(list: List<Note>) = list.knoteSorted(sort)
            when (val f = filter) {
                KnoteFilter.Archived -> {
                    val list = sorted(archived.filter(::matches))
                    if (list.isEmpty()) emptyList() else listOf("Arsip" to list)
                }
                KnoteFilter.Trash -> {
                    val list = trashed.filter(::matches)
                        .sortedByDescending { it.trashedAt }
                    if (list.isEmpty()) emptyList() else listOf("Sampah" to list)
                }
                KnoteFilter.Pinned -> {
                    val list = sorted(active.filter { it.pinned && matches(it) })
                    if (list.isEmpty()) emptyList() else listOf("Disematkan" to list)
                }
                is KnoteFilter.Tag -> {
                    val list = sorted(active.filter { f.name in extractTags(it.body) && matches(it) })
                    if (list.isEmpty()) emptyList() else listOf("#${f.name}" to list)
                }
                is KnoteFilter.Label -> {
                    val list = sorted(
                        (active + archived).filter {
                            it.label.equals(f.name, ignoreCase = true) && matches(it)
                        }
                    )
                    if (list.isEmpty()) emptyList() else listOf(f.name to list)
                }
                KnoteFilter.All -> activeSections(active.filter(::matches), sort)
            }
        }
    val visibleCount = sections.sumOf { it.second.size }
    val todayLabel = remember {
        Instant.now().atZone(NoteZone)
            .format(DateTimeFormatter.ofPattern("d MMM yyyy", Locale.forLanguageTag("id-ID")))
    }

    val gridState = rememberLazyStaggeredGridState()
    val anchor = com.azerostudio.kadan.ui.LocalTutor.current?.anchor
    LaunchedEffect(anchor) { if (anchor == "notes") gridState.scrollToItem(0) }
    var controlsReady by remember { mutableStateOf(false) }
    LaunchedEffect(filter, sort, query, searching) {
        if (controlsReady) gridState.scrollToItem(0)
        controlsReady = true
    }
    var entered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { entered = true }

    Box(Modifier.fillMaxSize()) {
        LazyVerticalStaggeredGrid(
            columns = StaggeredGridCells.Fixed(if (viewMode == KnoteViewMode.GRID) 2 else 1),
            state = gridState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 14.dp, end = 14.dp, top = 4.dp, bottom = 88.dp
            ),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalItemSpacing = 10.dp
        ) {
            item(span = StaggeredGridItemSpan.FullLine) {
                AnimatedVisibility(visible = entered, enter = HeroEnterTransition) {
                    Column(Modifier.guide("notes")) {
                        KnoteHeroHeader(
                            noteCount = if (filter == KnoteFilter.All && query.isBlank()) active.size else visibleCount,
                            searching = searching,
                            onSearch = { searching = !searching; query = "" },
                            onBack = onBack,
                            onOpenGraph = onOpenGraph,
                            onBackup = { backupExporter.launch("kadan-knote-backup.zip") },
                            onRestore = {
                                backupImporter.launch(
                                    arrayOf("application/zip", "application/octet-stream")
                                )
                            }
                        )
                        if (backupStatus.isNotBlank()) {
                            Text(
                                backupStatus,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(start = 4.dp, top = 2.dp)
                            )
                        }
                    }
                }
            }

            if (!searching && filter == KnoteFilter.All) {
                item(span = StaggeredGridItemSpan.FullLine) {
                    DailyNoteCard(notes = active, onOpenDaily = onOpenDaily)
                }
            }

            if (searching) item(span = StaggeredGridItemSpan.FullLine) {
                AnimatedVisibility(visible = entered, enter = statEnterTransition(80)) {
                    val searchFocus = remember { FocusRequester() }
                    LaunchedEffect(Unit) { searchFocus.requestFocus() }
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        modifier = Modifier.fillMaxWidth().focusRequester(searchFocus),
                        singleLine = true,
                        placeholder = { Text("Cari Knote…") },
                        leadingIcon = {
                            Icon(
                                painterResource(KadanIcons.Search.solid),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        },
                        trailingIcon = {
                            AnimatedVisibility(
                                visible = query.isNotEmpty(),
                                enter = fadeIn(tween(160)) + scaleIn(tween(160), initialScale = 0.6f),
                                exit = fadeOut(tween(120)) + scaleOut(tween(120), targetScale = 0.6f)
                            ) {
                                IconButton(onClick = { query = "" }) {
                                    Icon(
                                        painterResource(KadanIcons.Close.solid),
                                        contentDescription = "Hapus pencarian",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        },
                        shape = RoundedCornerShape(18.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            unfocusedContainerColor =
                                MaterialTheme.colorScheme.surfaceContainerLow,
                            focusedContainerColor =
                                MaterialTheme.colorScheme.surfaceContainerLow,
                            unfocusedBorderColor =
                                MaterialTheme.colorScheme.outlineVariant,
                            focusedBorderColor = MaterialTheme.colorScheme.primary
                        )
                    )
                }
            }

            item(span = StaggeredGridItemSpan.FullLine) {
                AnimatedVisibility(visible = entered, enter = statEnterTransition(140)) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        val quick = listOf("Semua" to KnoteFilter.All, "Disematkan" to KnoteFilter.Pinned,
                            "Pribadi" to KnoteFilter.Label("Pribadi"))
                        val choices = quick + allLabels.filterNot { it.equals("Pribadi", true) }
                            .map { it to KnoteFilter.Label(it) } + allTags.map { "#$it" to KnoteFilter.Tag(it) } +
                            listOf("Arsip (${archived.size})" to KnoteFilter.Archived, "Sampah (${trashed.size})" to KnoteFilter.Trash)
                        var menu by remember { mutableStateOf(false) }
                        androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxWidth()) {
                            val compact = maxWidth < 336.dp * androidx.compose.ui.platform.LocalDensity.current.fontScale ||
                                quick.none { it.second == filter }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                if (compact) {
                                    TextButton(onClick = { menu = true }, modifier = Modifier.weight(1f)) {
                                        Text(choices.find { it.second == filter }?.first ?: "Filter")
                                        Icon(painterResource(KadanIcons.ChevronDown.solid), null, Modifier.size(14.dp))
                                    }
                                } else {
                                    quick.forEach { (name, option) ->
                                        KnoteFilterChip(name, filter == option) { filter = option }
                                    }
                                    Spacer(Modifier.weight(1f))
                                }
                                Box {
                                    IconButton(onClick = { menu = true }, modifier = Modifier.size(48.dp)) {
                                        Icon(painterResource(KadanIcons.Tasks.solid), "Filter, urutan, dan tampilan", Modifier.size(21.dp))
                                    }
                                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                                        KnoteSort.entries.forEach { order ->
                                            DropdownMenuItem(text = { Text("Urut · ${order.label}") },
                                                trailingIcon = { if (order == sort) Icon(painterResource(KadanIcons.Check.solid), null, Modifier.size(16.dp)) },
                                                onClick = {
                                                    sort = order
                                                    prefs.edit().putString("sort", order.name).apply()
                                                    menu = false
                                                })
                                        }
                                        DropdownMenuItem(text = { Text(if (viewMode == KnoteViewMode.GRID) "Tampilan daftar" else "Tampilan grid") },
                                            onClick = {
                                                viewMode = if (viewMode == KnoteViewMode.GRID) KnoteViewMode.LIST else KnoteViewMode.GRID
                                                prefs.edit().putString("view", viewMode.name).apply()
                                                menu = false
                                            })
                                        choices.forEach { (name, option) ->
                                            DropdownMenuItem(text = { Text(name) },
                                                trailingIcon = { if (filter == option) Icon(painterResource(KadanIcons.Check.solid), null, Modifier.size(16.dp)) },
                                                onClick = { filter = option; menu = false })
                                        }
                                    }
                                }
                            }
                        }
                        if (query.isNotBlank()) {
                            Text(
                                "$visibleCount hasil buat \"${query.trim()}\"",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        if (filter == KnoteFilter.Trash && trashed.isNotEmpty()) {
                            Text(
                                "Knote di sampah bisa dipulihkan, atau dihapus " +
                                    "permanen lewat menu tahan-lama.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            if (active.isEmpty() && archived.isEmpty() && trashed.isEmpty()) {
                item(span = StaggeredGridItemSpan.FullLine) {
                    KnoteEmptyState(
                        onNewNote = onNewNote,
                        onTemplate = onNewFromTemplate,
                        todayLabel = todayLabel
                    )
                }
            } else if (visibleCount == 0) {
                item(span = StaggeredGridItemSpan.FullLine) {
                    Column(
                        Modifier.fillMaxWidth().padding(vertical = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        KadanCat(
                            variant = KadanCatVariant.CURIOUS,
                            modifier = Modifier.size(64.dp)
                        )
                        Text(
                            "Tidak ada knote di sini",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            when {
                                query.isNotBlank() -> "Tidak ada hasil buat \"$query\"."
                                filter == KnoteFilter.Pinned ->
                                    "Belum ada knote yang disematkan. Tahan kartu buat menyematkan."
                                filter == KnoteFilter.Archived ->
                                    "Arsip kosong. Arsipkan knote dari menu tahan-lama kartu."
                                filter == KnoteFilter.Trash ->
                                    "Sampah kosong."
                                else -> "Coba filter lain."
                            },
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (query.isNotBlank() || filter != KnoteFilter.All) {
                            TextButton(onClick = {
                                query = ""
                                filter = KnoteFilter.All
                            }) { Text("Reset pencarian & filter") }
                        }
                    }
                }
            }

            sections.forEach { (sectionTitle, sectionNotes) ->
                if (sectionTitle != null) {
                    item(
                        key = "section-$sectionTitle",
                        span = StaggeredGridItemSpan.FullLine
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(top = 4.dp)
                        ) {
                            Icon(
                                painterResource(
                                    when (sectionTitle) {
                                        "Disematkan" -> KadanIcons.Pin.solid
                                        "Arsip" -> KadanIcons.Layers.solid
                                        "Sampah" -> KadanIcons.Trash.solid
                                        else -> KadanIcons.Note.solid
                                    }
                                ),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                sectionTitle,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.width(8.dp))
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow
                            ) {
                                Text(
                                    "${sectionNotes.size}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(
                                        horizontal = 8.dp, vertical = 2.dp
                                    )
                                )
                            }
                        }
                    }
                }
                itemsIndexed(sectionNotes, key = { _, note -> note.id },
                    span = { _, _ -> if (sectionNotes.size == 1) StaggeredGridItemSpan.FullLine else StaggeredGridItemSpan.SingleLane }
                ) { index, note ->
                    KnoteCard(
                        note = note,
                        entranceIndex = index,
                        now = now,
                        query = query,
                        listMode = viewMode == KnoteViewMode.LIST || sectionNotes.size == 1,
                        linkCount = linkCounts[note.id] ?: 0,
                        onOpen = { onOpenNote(note) },
                        onTagTap = { tag -> filter = KnoteFilter.Tag(tag) },
                        onLabelTap = { label -> filter = KnoteFilter.Label(label) },
                        onTogglePinned = { onTogglePinned(note) },
                        onArchiveToggle = {
                            onUpdateNote(note.copy(archived = !note.archived))
                        },
                        onTrash = {
                            onUpdateNote(
                                note.copy(
                                    trashedAt = System.currentTimeMillis(),
                                    pinned = false, reminderAt = 0
                                )
                            )
                        },
                        onRestore = { onUpdateNote(note.copy(trashedAt = 0)) },
                        onPermanentDelete = { permanentDeleteCandidate = note },
                        onDuplicate = {
                            onDuplicateNote(
                                note,
                                uniqueTitle("${note.title} (salinan)", notes)
                            ) {}
                        },
                        onShare = { markdown ->
                            shareNoteFile(context, note.title, note.body, markdown)
                        },
                        onShareLink = { shareCandidate = note }
                    )
                }
            }
        }

        var newMenu by remember { mutableStateOf(false) }
        Box(Modifier.align(Alignment.BottomEnd).padding(end = 16.dp, bottom = 16.dp)) {
            FloatingActionButton(
                onClick = { newMenu = true }, modifier = Modifier.size(52.dp).guide("newNote"),
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = RoundedCornerShape(16.dp)
            ) { Icon(painterResource(KadanIcons.Plus.solid), "Knote baru", Modifier.size(21.dp)) }
            if (newMenu) androidx.compose.material3.ModalBottomSheet(onDismissRequest = { newMenu = false },
                sheetState = androidx.compose.material3.rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
                Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Knote baru", style = MaterialTheme.typography.headlineMedium)
                    Button(onClick = { newMenu = false; onNewNote() }, Modifier.fillMaxWidth()) { Text("Catatan kosong") }
                    knoteTemplates(todayLabel).forEach { template ->
                        com.azerostudio.kadan.ui.LuminousCard(Modifier.fillMaxWidth().clickable {
                            newMenu = false
                            onNewFromTemplate(template)
                        }) {
                            Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                Icon(painterResource(if (template.body.contains("[ ]")) KadanIcons.Tasks.solid else KadanIcons.Note.solid),
                                    null, Modifier.size(21.dp), tint = MaterialTheme.colorScheme.primary)
                                Column {
                                    Text(template.label, fontWeight = FontWeight.Bold)
                                    Text(template.noteLabel.ifBlank { template.titleBase }, style = MaterialTheme.typography.labelMedium)
                                    Text(notePreview(template.body, 120), maxLines = 3, style = com.azerostudio.kadan.ui.theme.KadanReadingType.body,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                }
            }
        }
    }

    permanentDeleteCandidate?.let { note ->
        AlertDialog(
            onDismissRequest = { permanentDeleteCandidate = null },
            title = { Text("Hapus permanen?") },
            text = {
                Text(
                    "\"${note.title}\" akan dihapus permanen dari database lokal " +
                        "dan tidak bisa dipulihkan."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    permanentDeleteCandidate = null
                    onDeleteNote(note)
                }) { Text("Hapus permanen", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { permanentDeleteCandidate = null }) { Text("Batal") }
            }
        )
    }

    shareCandidate?.let { note ->
        val sharePrefs = remember {
            context.getSharedPreferences("kadan_knote_share", Context.MODE_PRIVATE)
        }
        val clipboard = LocalClipboardManager.current
        val scope = rememberCoroutineScope()
        var token by remember(note.id) {
            mutableStateOf(sharePrefs.getString("token_${note.id}", "") ?: "")
        }
        var published by remember(note.id) {
            mutableStateOf(sharePrefs.getBoolean("published_${note.id}", false))
        }
        var busy by remember(note.id) { mutableStateOf(false) }
        var status by remember(note.id) { mutableStateOf("") }

        fun ownerSecret(): String {
            val existing = sharePrefs.getString("owner_secret", "") ?: ""
            if (existing.isNotBlank()) return existing
            val created = newOwnerSecret()
            sharePrefs.edit().putString("owner_secret", created).apply()
            return created
        }

        var includeImages by remember(note.id) { mutableStateOf(false) }

        val expiryKey = "expires_${note.id}"
        var deadline by remember(note.id) { mutableStateOf(sharePrefs.getLong(expiryKey, 0L)) }
        var days by remember(note.id) { mutableStateOf(if (deadline > 0) -1 else 0) }
        var expired by remember(deadline) { mutableStateOf(deadline in 1L..System.currentTimeMillis()) }
        LaunchedEffect(deadline) {
            if (deadline > 0) {
                kotlinx.coroutines.delay((deadline - System.currentTimeMillis()).coerceAtLeast(0))
                expired = true
            }
        }
        var confirm by remember { mutableStateOf("") }

        fun publish(newToken: String, oldToken: String) {
            val expiry = when (days) {
                -1 -> deadline
                0 -> 0L
                else -> System.currentTimeMillis() + days * 86_400_000L
            }
            if (expiry in 1L..System.currentTimeMillis()) {
                status = "Pilih masa berlaku baru."
                return
            }
            busy = true
            status = "Mengunggah ke kadan.my.id…"
            scope.launch {
                val bytes = withContext(Dispatchers.IO) {
                    runCatching { sharePayload(context, note, includeImages, expiry.takeIf { it > 0L }) }.getOrNull()
                }
                if (bytes == null) {
                    busy = false
                    status = "Periksa ukuran catatan dan gambar atau coba bagikan teks saja."
                    return@launch
                }
                // Ganti link: matikan yang lama dulu, baru terbitkan
                // yang baru — link lama tidak pernah hidup bersamaan.
                if (oldToken.isNotBlank() && oldToken != newToken) {
                    val deleteError = shareRequest(
                        "DELETE", oldToken, ownerSecret(), null
                    )
                    if (deleteError != null) {
                        busy = false
                        status = "Gagal mematikan link lama: $deleteError"
                        return@launch
                    }
                }
                val owner = ownerSecret()
                val staged = withContext(Dispatchers.IO) {
                    stageShare(sharePrefs, note.id, newToken, owner)
                }
                if (newToken != token) published = false
                token = newToken
                if (!staged) {
                    busy = false
                    status = "Status link belum tersimpan. Unggahan dibatalkan."
                    return@launch
                }
                val error = shareRequest("PUT", newToken, owner, bytes, if (includeImages) note.attachmentList().size else 0)
                busy = false
                if (error == null) {
                    published = true
                    deadline = expiry
                    days = if (expiry > 0) -1 else 0
                    sharePrefs.edit()
                        .putString("token_${note.id}", newToken)
                        .putLong(expiryKey, expiry)
                        .putBoolean("published_${note.id}", true)
                        .apply()
                    status = "Link aktif. Siapa pun yang punya link bisa membaca."
                } else {
                    status = "Belum ada konfirmasi penerbitan. $error"
                }
            }
        }

        if (confirm.isNotEmpty()) {
            AlertDialog(
                onDismissRequest = { confirm = "" },
                title = { Text("$confirm tautan?") },
                text = { Text("Tautan lama akan berhenti bekerja. Catatan di perangkat tetap tersimpan.") },
                dismissButton = { TextButton({ confirm = "" }) { Text("Batal") } },
                confirmButton = {
                    Button({
                        val rotate = confirm == "Ganti"
                        confirm = ""
                        if (rotate) publish(newShareToken(), token) else {
                            busy = true
                            status = "Mematikan link…"
                            val dying = token
                            scope.launch {
                                val error = shareRequest(
                                    "DELETE", dying, ownerSecret(), null
                                )
                                busy = false
                                if (error == null) {
                                    token = ""
                                    published = false
                                    deadline = 0L
                                    days = 0
                                    sharePrefs.edit()
                                        .remove("token_${note.id}")
                                        .remove(expiryKey)
                                        .remove("published_${note.id}")
                                        .apply()
                                    status = "Link dimatikan. Halaman publiknya sudah tidak bisa dibuka."
                                } else {
                                    status = "Gagal mematikan link: $error"
                                }
                            }
                        }
                    }) { Text(confirm) }
                }
            )
        }
        AlertDialog(
            onDismissRequest = { if (!busy) shareCandidate = null },
            title = { Text("Bagikan Knote") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    com.azerostudio.kadan.ui.LuminousCard(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp)) {
                            Text(note.title.ifBlank { "Tanpa judul" }, maxLines = 2, fontWeight = FontWeight.Bold)
                            Text(notePreview(note.body, maxChars = 250), maxLines = 4,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                style = com.azerostudio.kadan.ui.theme.KadanReadingType.body)
                        }
                    }
                    Text("Siapa pun yang memiliki tautan aktif dapat membaca salinan ini.")
                    Text(when {
                        token.isBlank() -> "Belum dibagikan"
                        !published -> "Belum terkonfirmasi"
                        expired -> "Tautan kedaluwarsa"
                        deadline == 0L -> "Terakhir diterbitkan tanpa batas waktu"
                        else -> "Berlaku sampai " + java.text.DateFormat.getDateTimeInstance(
                            java.text.DateFormat.MEDIUM, java.text.DateFormat.SHORT).format(java.util.Date(deadline))
                    }, color = MaterialTheme.colorScheme.primary)
                    if (busy) androidx.compose.material3.LinearProgressIndicator(Modifier.fillMaxWidth())
                    if (token.isNotBlank() && published && !expired) {
                        Text(
                            shareLinkOf(token),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            "Isi yang terbit adalah salinan saat terakhir " +
                                "diterbitkan. Edit knote sesudahnya tidak " +
                                "otomatis mengubah halaman publik — tekan " +
                                "Perbarui isi link buat menerbitkan versi terbaru.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text("Masa berlaku setelah diterbitkan", fontWeight = FontWeight.Bold)
                    androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        for ((duration, label) in listOf(-1 to "Tetap", 1 to "24 jam", 7 to "7 hari", 0 to "Selamanya")) {
                            if (duration != -1 || deadline > 0 && !expired) {
                                androidx.compose.material3.FilterChip(days == duration, { days = duration },
                                    { Text(label) }, enabled = !busy)
                            }
                        }
                    }
                    val imageCount = note.attachmentList().size
                    if (imageCount > 0) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Sertakan $imageCount gambar", modifier = Modifier.weight(1f))
                            androidx.compose.material3.Switch(
                                checked = includeImages,
                                onCheckedChange = { includeImages = it },
                                enabled = !busy && imageCount <= 4,
                                modifier = Modifier.semantics { contentDescription = "Sertakan gambar" }
                            )
                        }
                        Text("Maksimal 4 gambar. Jika dinonaktifkan, pembaruan hanya membagikan teks dan menghapus gambar dari halaman publik.",
                            style = MaterialTheme.typography.bodySmall)
                    }
                    if (status.isNotBlank()) {
                        Text(
                            status,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (token.isNotBlank() && !published && !busy) {
                        Text("Status link belum pasti. Coba lagi atau matikan link untuk mencabut akses.")
                    }
                    if (token.isNotBlank() && published && !expired) {
                        OutlinedButton(
                            onClick = {
                                clipboard.setText(AnnotatedString(shareLinkOf(token)))
                                status = "Link disalin."

                            },
                            enabled = !busy,
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Salin link") }
                        OutlinedButton(
                            onClick = {
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, note.title)
                                    putExtra(Intent.EXTRA_TEXT, shareLinkOf(token))
                                }
                                runCatching {
                                    context.startActivity(
                                        Intent.createChooser(intent, "Bagikan link knote")
                                    )
                                }
                            },
                            enabled = !busy,
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Bagikan link…") }
                        OutlinedButton(
                            onClick = { publish(token, "") },
                            enabled = !busy,
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Perbarui isi link") }
                        OutlinedButton(
                            onClick = { confirm = "Ganti" },
                            enabled = !busy,
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Ganti link (link lama mati)") }
                    } else {
                        Button(
                            onClick = { if (expired) publish(newShareToken(), "") else publish(token.ifBlank { newShareToken() }, "") },
                            enabled = !busy,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(when {
                                busy -> "Tunggu…"
                                token.isNotBlank() -> "Coba terbitkan lagi"
                                else -> "Buat link publik"
                            })
                        }
                    }
                    if (token.isNotBlank()) {
                        TextButton(
                            onClick = {
                                confirm = "Cabut"
                            },
                            enabled = !busy,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                "Matikan link",
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = { shareNoteHtml(context, note.title, note.body) },
                        enabled = !busy,
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Bagikan halaman HTML (file)") }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { shareCandidate = null },
                    enabled = !busy
                ) { Text("Tutup") }
            }
        )
    }
}

@Composable
private fun DailyNoteCard(notes: List<Note>, onOpenDaily: () -> Unit) {
    val today = remember { LocalDate.now(NoteZone) }
    val written = remember(notes) { dailyWrittenDays(notes) }
    val streak = remember(notes) { dailyStreak(notes, today) }
    val todayNote = remember(notes) {
        notes.firstOrNull { isDailyNote(it) && dailyDateOf(it) == today }
    }
    Surface(
        onClick = onOpenDaily,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Icon(
                painterResource(knoteIconRes("heart")),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(26.dp)
            )
            Column(
                Modifier.weight(1f).padding(horizontal = 12.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    if (streak > 0) "Harian · $streak hari" else "Harian hari ini",
                    modifier = Modifier.semantics { contentDescription = "Harian hari ini, streak $streak hari" },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                // Compact weekly history. Keep the exact daily streak accessible.
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    for (offset in 6 downTo 0) {
                        val day = today.minusDays(offset.toLong())
                        Box(
                            Modifier.size(9.dp).clip(CircleShape).background(
                                if (day in written) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                        .copy(alpha = 0.25f)
                                }
                            )
                        )
                    }
                }
            }
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.primary
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                ) {
                    Icon(
                        painterResource(
                            if (todayNote == null) KadanIcons.Edit.solid
                            else KadanIcons.ChevronRight.solid
                        ),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        if (todayNote == null) "Tulis" else "Buka",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                }
            }
        }
    }
}

@Composable
private fun KnoteHeroHeader(
    noteCount: Int,
    searching: Boolean,
    onSearch: () -> Unit,
    onBack: () -> Unit,
    onOpenGraph: () -> Unit,
    onBackup: () -> Unit = {},
    onRestore: () -> Unit = {}
) {
    var menu by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onBack) {
            Icon(painterResource(KadanIcons.ArrowLeft.solid), "Kembali", Modifier.size(22.dp))
        }
        Text("Knote · $noteCount", Modifier.weight(1f), style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.ExtraBold)
        IconButton(onClick = onSearch) {
            Icon(painterResource(if (searching) KadanIcons.Close.solid else KadanIcons.Search.solid),
                if (searching) "Tutup pencarian" else "Cari Knote", Modifier.size(20.dp))
        }
        Box {
            IconButton(onClick = { menu = true }) {
                Icon(painterResource(KadanIcons.More.solid), "Menu Knote", Modifier.size(20.dp))
            }
            DropdownMenu(menu, onDismissRequest = { menu = false }) {
                DropdownMenuItem(text = { Text("Graph Knote") }, onClick = { menu = false; onOpenGraph() })
                DropdownMenuItem(text = { Text("Backup Knote") }, onClick = { menu = false; onBackup() })
                DropdownMenuItem(text = { Text("Restore backup Knote") }, onClick = { menu = false; onRestore() })
            }
        }
    }
}

@Composable
private fun KnoteFilterChip(label: String, selected: Boolean, icon: Int? = null, onClick: () -> Unit) {
    val container by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        animationSpec = tween(220),
        label = "filterChipContainer"
    )
    val content by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.onPrimary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = tween(220),
        label = "filterChipContent"
    )
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        color = container,
        modifier = Modifier.heightIn(min = 38.dp).then(
            if (selected) Modifier else Modifier.border(
                1.dp,
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.8f),
                RoundedCornerShape(999.dp)
            )
        )
    ) {
        Row(
            Modifier.padding(horizontal = 9.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (selected) {
                Icon(
                    painterResource(KadanIcons.Check.solid),
                    contentDescription = null,
                    tint = content,
                    modifier = Modifier.size(15.dp)
                )
            } else if (icon != null) {
                Icon(
                    painterResource(icon),
                    contentDescription = null,
                    tint = content,
                    modifier = Modifier.size(15.dp)
                )
            }
            Text(
                label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.ExtraBold,
                color = content,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun KnoteCard(
    note: Note,
    entranceIndex: Int,
    now: Long,
    query: String,
    listMode: Boolean,
    linkCount: Int,
    onOpen: () -> Unit,
    onTagTap: (String) -> Unit,
    onLabelTap: (String) -> Unit,
    onTogglePinned: () -> Unit,
    onArchiveToggle: () -> Unit,
    onTrash: () -> Unit,
    onRestore: () -> Unit,
    onPermanentDelete: () -> Unit,
    onDuplicate: () -> Unit,
    onShare: (markdown: Boolean) -> Unit,
    onShareLink: () -> Unit
) {
    val accents = LocalAppearance.current.accents
    val accent = remember(accents, note.id, note.colorIndex, note.title, note.body) {
        knoteAccent(accents, note)
    }
    val tags = remember(note.body) { extractTags(note.body) }
    val preview = remember(note.body) { notePreview(note.body, maxChars = 320) }
    val words = remember(note.body) { wordCount(note.body) }
    val (doneChecks, totalChecks) = remember(note.body) { checkboxCounts(note.body) }
    val bitmap = rememberNoteBitmap(note.attachmentList().firstOrNull()?.fileName ?: "", maxSide = 512)
    val highlight = MaterialTheme.colorScheme.primaryContainer

    var shown by remember(note.id) { mutableStateOf(false) }
    LaunchedEffect(note.id) {
        delay((entranceIndex % 12) * 45L)
        shown = true
    }
    val entrance by animateFloatAsState(
        targetValue = if (shown) 1f else 0f,
        animationSpec = tween(200),
        label = "knoteEntrance"
    )
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium),
        label = "knotePressScale"
    )
    var menuOpen by remember { mutableStateOf(false) }
    val inTrash = note.trashedAt != 0L

    Box {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            shadowElevation = 1.dp,
            modifier = Modifier.fillMaxWidth()
                .graphicsLayer {
                    alpha = entrance * if (inTrash) 0.75f else 1f
                    translationY = (1f - entrance) * 36f
                    scaleX = pressScale
                    scaleY = pressScale
                }
                .combinedClickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onOpen,
                    onLongClick = { menuOpen = true }
                )
        ) {
            Column {
                // Cover header: gambar lampiran kalau ada, selain itu
                // gradien warna knote + ikon cover + label.
                if (bitmap != null) {
                    Box {
                        Image(
                            bitmap = bitmap,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxWidth()
                                .height(if (listMode) 72.dp else 88.dp)
                        )
                        Box(
                            Modifier.align(Alignment.BottomStart)
                                .padding(8.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    painterResource(knoteIconRes(note.icon)),
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(13.dp)
                                )
                                if (note.label.isNotBlank()) {
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        note.label,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                } else if (note.label.isNotBlank() || note.reminderAt > now || note.archived) {
                    // v3.2.2: tanpa cover gradien dekoratif — baris
                    // meta kecil saja kalau memang ada info.
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            painterResource(knoteIconRes(note.icon)),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        if (note.label.isNotBlank()) {
                            Text(
                                note.label,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                        }
                        Spacer(Modifier.weight(1f))
                        if (note.reminderAt > now) {
                            Icon(
                                painterResource(KadanIcons.Bell.solid),
                                contentDescription = "Ada pengingat",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                        if (note.archived) {
                            Icon(
                                painterResource(KadanIcons.Layers.solid),
                                contentDescription = "Diarsipkan",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
                // Snapshot 3: padding/rapat baris lebih ketat di mode
                // daftar supaya satu layar menampilkan lebih banyak
                // knote tanpa memotong informasi penting.
                Column(
                    Modifier.padding(
                        horizontal = 14.dp,
                        vertical = if (listMode) 9.dp else 11.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(if (listMode) 4.dp else 6.dp)
                ) {
                    Row(verticalAlignment = Alignment.Top) {
                        Text(
                            highlightedText(note.title, query, highlight),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = if (listMode) 1 else 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (note.pinned) {
                            Spacer(Modifier.width(6.dp))
                            Icon(
                                painterResource(KadanIcons.Pin.solid),
                                contentDescription = "Disematkan",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    if (preview.isNotEmpty()) {
                        Text(
                            highlightedText(preview, query, highlight),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = if (listMode) 1 else 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (totalChecks > 0) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            LinearProgressIndicator(
                                progress = { doneChecks.toFloat() / totalChecks },
                                modifier = Modifier.weight(1f).height(5.dp)
                                    .clip(RoundedCornerShape(999.dp)),
                                color = MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                            )
                            Text(
                                "$doneChecks/$totalChecks",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    if (tags.isNotEmpty() || note.label.isNotBlank()) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.horizontalScroll(rememberScrollState())
                        ) {
                            if (note.label.isNotBlank()) {
                                Surface(
                                    onClick = { onLabelTap(note.label) },
                                    shape = RoundedCornerShape(999.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer
                                ) {
                                    Row(
                                        Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            painterResource(KadanIcons.Layers.solid),
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Spacer(Modifier.width(3.dp))
                                        Text(
                                            note.label,
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                            tags.take(3).forEach { tag ->
                                Surface(
                                    onClick = { onTagTap(tag) },
                                    shape = RoundedCornerShape(999.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Text(
                                        "#$tag",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        maxLines = 1,
                                        modifier = Modifier.padding(
                                            horizontal = 9.dp, vertical = 4.dp
                                        )
                                    )
                                }
                            }
                        }
                    }
                    if (note.reminderAt > now) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                painterResource(KadanIcons.Bell.solid),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                "Pengingat ${noteDateLabel(note.reminderAt)}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
            @Composable
            fun item(
                label: String,
                icon: Int,
                danger: Boolean = false,
                action: () -> Unit
            ) {
                DropdownMenuItem(
                    text = {
                        Text(
                            label,
                            color = if (danger) MaterialTheme.colorScheme.error
                            else MaterialTheme.colorScheme.onSurface
                        )
                    },
                    leadingIcon = {
                        Icon(
                            painterResource(icon),
                            contentDescription = null,
                            tint = if (danger) MaterialTheme.colorScheme.error
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    onClick = {
                        menuOpen = false
                        action()
                    }
                )
            }
            if (inTrash) {
                item("Pulihkan", KadanIcons.ArrowRight.solid, action = onRestore)
                item("Buka knote", KadanIcons.Note.solid, action = onOpen)
                item(
                    "Hapus permanen", KadanIcons.Trash.solid,
                    danger = true, action = onPermanentDelete
                )
            } else {
                item("Buka knote", KadanIcons.Note.solid, action = onOpen)
                item(
                    if (note.pinned) "Lepas sematan" else "Sematkan",
                    KadanIcons.Pin.solid, action = onTogglePinned
                )
                item(
                    if (note.archived) "Keluarkan dari arsip" else "Arsipkan",
                    KadanIcons.Layers.solid, action = onArchiveToggle
                )
                item("Duplikat", R.drawable.ic_dev_copy, action = onDuplicate)
                item("Bagikan Markdown (.md)", KadanIcons.ArrowRight.solid) {
                    onShare(true)
                }
                item("Bagikan teks (.txt)", KadanIcons.ArrowRight.solid) {
                    onShare(false)
                }
                item("Link bagikan…", KadanIcons.ArrowRight.solid) {
                    onShareLink()
                }
                item(
                    "Pindah ke sampah", KadanIcons.Trash.solid,
                    danger = true, action = onTrash
                )
            }
        }
    }
}

@Composable
private fun KnoteEmptyState(
    onNewNote: () -> Unit,
    onTemplate: (KnoteTemplate) -> Unit,
    todayLabel: String
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Image(
                colorFilter = if (LocalAppearance.current.mono) com.azerostudio.kadan.ui.theme.silverFilter else null,
                painter = painterResource(R.drawable.kadan_pose_writing),
                contentDescription = "Maskot Kadan menulis",
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(128.dp)
            )
            Text(
                "Belum ada knote",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                "Tulis markdown, kasih warna + label, hubungkan pakai " +
                    "[[Judul Knote]], atur pengingat, dan lampirkan gambar.",
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Column(
                Modifier.fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainer)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                listOf(
                    KadanIcons.Chart.solid to "[[Judul Knote]] buat menghubungkan catatan",
                    KadanIcons.Tasks.solid to "- [ ] checklist yang bisa dicentang",
                    KadanIcons.Flag.solid to "#tag buat mengelompokkan knote"
                ).forEach { (iconRes, example) ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            painterResource(iconRes),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            example,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            Button(
                onClick = onNewNote,
                modifier = Modifier.padding(top = 4.dp).heightIn(min = 50.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(painterResource(KadanIcons.Plus.solid), null, Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text("Buat knote pertama", fontWeight = FontWeight.Bold)
            }
        }
    }
}

private data class KnoteSnapshot(
    val title: String, val body: String, val colorIndex: Int,
    val label: String, val icon: String, val reminderAt: Long,
    val attachments: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NoteEditor(
    notes: List<Note>,
    noteId: Long?,
    initialTitle: String,
    initialBody: String = "",
    startInPreview: Boolean,
    onCreateNote: (title: String, body: String, onCreated: (Long) -> Unit) -> Unit,
    onSaveNote: (note: Note, title: String, body: String) -> Unit,
    onTogglePinned: (Note) -> Unit,
    onDeleteNote: (Note) -> Unit,
    onUpdateNote: (Note) -> Unit,
    onDuplicateNote: (note: Note, newTitle: String, onCreated: (Long) -> Unit) -> Unit,
    onOpenNote: (Note) -> Unit,
    onCreateAndOpen: (String) -> Unit,
    onBackToList: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val existing = notes.firstOrNull { it.id == noteId }
    val linkNotes = remember(notes) {
        notes.filter { !it.archived && it.trashedAt == 0L }
    }
    var editingId by remember { mutableStateOf(noteId) }
    var title by remember { mutableStateOf(existing?.title ?: initialTitle) }
    var bodyValue by remember {
        val initial = existing?.body ?: initialBody
        mutableStateOf(TextFieldValue(initial, TextRange(initial.length)))
    }
    val history = remember { EditHistory() }
    var raw by remember { mutableStateOf(false) }
    var insertMenu by remember { mutableStateOf(false) }
    var tableDialog by remember { mutableStateOf(false) }
    var link by remember { mutableStateOf(false) }
    var address by remember { mutableStateOf("https://") }
    var linkLabel by remember { mutableStateOf("") }
    val activeColor = MaterialTheme.colorScheme.primary
    val blockColor = MaterialTheme.colorScheme.surfaceContainerHigh
    val visual = remember(activeColor,blockColor) { RichDocument(activeColor,blockColor) }
    fun edit(next: TextFieldValue) {
        history.record(bodyValue,next)
        bodyValue = next
    }
    val imports = rememberCoroutineScope()
    val importNote = rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) imports.launch {
            val content = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(uri)!!.bufferedReader(Charsets.UTF_8).use { input ->
                        val chars = CharArray(4096)
                        buildString {
                            while (true) {
                                val n = input.read(chars)
                                if (n < 0) break
                                require(length+n <= 400000)
                                append(chars,0,n)
                            }
                        }.also { require('\u0000' !in it && '\uFFFD' !in it) }
                    }
                }.getOrNull()
            }
            if (content == null) android.widget.Toast.makeText(context,"Gunakan Markdown UTF-8 hingga 400.000 karakter",android.widget.Toast.LENGTH_LONG).show()
            else edit(insertText(bodyValue.copy(selection=TextRange(bodyValue.text.length)), (if (bodyValue.text.isEmpty()) "" else "\n\n")+content))
        }
    }
    if (link) AlertDialog(onDismissRequest = { link=false }, title = { Text("Tautan web") },
        text = { Column {
            OutlinedTextField(linkLabel,{linkLabel=it},label={Text("Teks")},singleLine=true)
            OutlinedTextField(address,{address=it},label={Text("Alamat HTTPS")},singleLine=true)
        } }, confirmButton = {
            TextButton({ edit(insertText(bodyValue,"[$linkLabel]($address)")); link=false },
                enabled = linkLabel.isNotBlank() && ']' !in linkLabel && address.startsWith("https://") &&
                    android.net.Uri.parse(address).host?.isNotBlank()==true && ')' !in address && address.none { it.isWhitespace() }) { Text("Sisipkan") }
        },dismissButton = { TextButton({link=false}) { Text("Batal") } })
    val bodyFocus = remember { FocusRequester() }
    var preview by remember { mutableStateOf(startInPreview && existing != null) }
    var savedOnce by remember { mutableStateOf(false) }
    var confirmPermanentDelete by remember { mutableStateOf(false) }
    var menuOpen by remember { mutableStateOf(false) }
    var showProperties by remember { mutableStateOf(false) }

    // Properti v2.0.0 sebagai state lokal supaya knote baru pun bisa
    // diatur sebelum tersimpan; save() menulisnya sekalian.
    var colorIndex by remember { mutableIntStateOf(existing?.colorIndex ?: -1) }
    var label by remember { mutableStateOf(existing?.label ?: "") }
    var icon by remember { mutableStateOf(existing?.icon ?: "") }
    var reminderAt by remember { mutableLongStateOf(existing?.reminderAt ?: 0L) }
    var attachments by remember { mutableStateOf(existing?.attachmentList() ?: emptyList()) }
    var fullscreenAttachment by remember { mutableStateOf<NoteAttachment?>(null) }

    var lastSaved by remember { mutableStateOf<KnoteSnapshot?>(null) }
    val savedSnapshot = lastSaved ?: KnoteSnapshot(
        existing?.title ?: initialTitle, existing?.body ?: initialBody,
        existing?.colorIndex ?: -1, existing?.label ?: "", existing?.icon ?: "",
        existing?.reminderAt ?: 0L, encodeAttachments(existing?.attachmentList() ?: emptyList())
    )
    val currentSnapshot = KnoteSnapshot(
        title, bodyValue.text, colorIndex, label.trim(), icon, reminderAt,
        encodeAttachments(attachments)
    )
    val dirty = currentSnapshot != savedSnapshot
    val duplicateTitle = notes.any {
        it.id != editingId && noteTitleKey(it.title) == noteTitleKey(title)
    }
    val titleValid = title.isNotBlank() && !duplicateTitle
    val accent = knoteAccent(LocalAppearance.current.accents, colorIndex, title, bodyValue.text)

    fun save(onDone: () -> Unit = {}) {
        if (!titleValid) return
        val snapshot = currentSnapshot
        val current = notes.firstOrNull { it.id == editingId }
        if (current != null) {
            onUpdateNote(
                current.copy(
                    title = snapshot.title.trim(), body = snapshot.body,
                    colorIndex = snapshot.colorIndex, label = snapshot.label,
                    icon = snapshot.icon, reminderAt = snapshot.reminderAt,
                    imagePath = parseAttachments(snapshot.attachments)
                        .firstOrNull()?.fileName ?: "",
                    attachments = snapshot.attachments,
                    updatedAt = System.currentTimeMillis()
                )
            )
            lastSaved = snapshot
            savedOnce = true
            onDone()
        } else {
            onCreateNote(snapshot.title.trim(), snapshot.body) { id ->
                editingId = id
                onUpdateNote(
                    Note(
                        id = id, title = snapshot.title.trim(), body = snapshot.body,
                        colorIndex = snapshot.colorIndex, label = snapshot.label,
                        icon = snapshot.icon, reminderAt = snapshot.reminderAt,
                        imagePath = parseAttachments(snapshot.attachments)
                            .firstOrNull()?.fileName ?: "",
                        attachments = snapshot.attachments
                    )
                )
                lastSaved = snapshot
                savedOnce = true
                onDone()
            }
        }
    }

    fun leave(navigate: () -> Unit) {
        if (dirty && titleValid) save(navigate) else navigate()
    }

    var saving by remember { mutableStateOf(false) }
    LaunchedEffect(currentSnapshot) {
        if (!dirty || !titleValid) return@LaunchedEffect
        if (editingId == null && bodyValue.text.isBlank() &&
            colorIndex == -1 && label.isBlank() && icon.isEmpty() &&
            reminderAt == 0L && attachments.isEmpty()
        ) return@LaunchedEffect
        delay(1_200)
        saving = true
        save { saving = false }
    }
    val liveWords = remember(bodyValue.text) { wordCount(bodyValue.text) }
    val liveTags = remember(bodyValue.text) { extractTags(bodyValue.text) }
    val (doneChecks, totalChecks) = remember(bodyValue.text) {
        checkboxCounts(bodyValue.text)
    }

    val editorScope = rememberCoroutineScope()
    fun addAttachmentUris(uris: List<Uri>) {
        if (uris.isEmpty()) return
        editorScope.launch {
            val names = withContext(Dispatchers.IO) {
                uris.mapNotNull { importKnoteImage(context, it) }
            }
            if (names.isNotEmpty()) {
                attachments = attachments + names.map { NoteAttachment(it) }
            }
        }
    }
    // Photo Picker sistem (tanpa izin galeri) + kamera.
    val imagePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(maxItems = 10)
    ) { uris -> addAttachmentUris(uris) }
    var cameraTarget by remember { mutableStateOf<File?>(null) }
    val cameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        val file = cameraTarget
        if (success && file != null && file.exists() && file.length() > 0) {
            addAttachmentUris(listOf(Uri.fromFile(file)))
        }
    }
    fun launchCamera() {
        val dir = File(context.cacheDir, "knote_camera").apply { mkdirs() }
        val file = File(dir, "capture_${System.currentTimeMillis()}.jpg")
        cameraTarget = file
        runCatching {
            val uri = FileProvider.getUriForFile(
                context, "${context.packageName}.fileprovider", file
            )
            cameraLauncher.launch(uri)
        }
    }
    fun launchPicker() {
        imagePicker.launch(
            PickVisualMediaRequest(
                ActivityResultContracts.PickVisualMedia.ImageOnly
            )
        )
    }

    fun pickReminder() {
        val zone = NoteZone
        val base = if (reminderAt > System.currentTimeMillis()) {
            Instant.ofEpochMilli(reminderAt).atZone(zone).toLocalDateTime()
        } else {
            LocalDateTime.now(zone).plusHours(1)
        }
        DatePickerDialog(
            context,
            { _, year, month, day ->
                TimePickerDialog(
                    context,
                    { _, hour, minute ->
                        val picked = LocalDateTime.of(
                            LocalDate.of(year, month + 1, day), LocalTime.of(hour, minute)
                        ).atZone(zone).toInstant().toEpochMilli()
                        if (picked > System.currentTimeMillis()) reminderAt = picked
                    },
                    base.hour, base.minute, true
                ).show()
            },
            base.year, base.monthValue - 1, base.dayOfMonth
        ).show()
    }

    BackHandler {
        if (showProperties) showProperties = false else leave(onBackToList)
    }

    // Buka langsung nulis: masuk mode Edit = fokus ke isi, kursor di akhir.
    LaunchedEffect(preview) {
        if (!preview) {
            delay(120)
            runCatching { bodyFocus.requestFocus() }
        }
    }

    val typing = !preview && WindowInsets.ime.getBottom(LocalDensity.current) > 0
    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
        verticalArrangement = Arrangement.spacedBy(if (typing) 2.dp else 6.dp)
    ) {
        NotesHeader(
            title = if (preview) "Knote" else "Edit knote",
            subtitle = when {
                duplicateTitle -> "Judul sudah dipakai knote lain"
                existing?.trashedAt?.let { it != 0L } == true -> "Di sampah"
                existing?.archived == true -> "Diarsipkan"
                preview && existing != null ->
                    "Diubah ${relativeTimeLabel(existing.updatedAt, System.currentTimeMillis())}"
                else -> "Tersimpan otomatis"
            },
            onBack = { leave(onBackToList) }
        ) {
            // Mode Baca/Tulis (v2.0.7) + Properti (v2.0.9): ikon saja,
            // pill ringkas sejajar header. Properti BUKAN mode inline
            // lagi — ikon info membuka bottom sheet terpisah, editor
            // tetap bersih judul + toolbar + isi, tanpa panel nyampur
            // di atas editor.
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .padding(2.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                KnoteModeIcon(
                    description = "Mode Baca",
                    iconRes = KadanIcons.Eye.solid,
                    selected = preview
                ) { preview = true }
                KnoteModeIcon(
                    description = "Mode Tulis",
                    iconRes = KadanIcons.Edit.solid,
                    selected = !preview
                ) { preview = false }
                KnoteModeIcon(
                    description = "Properti knote — buka panel properti",
                    iconRes = KadanIcons.Info.solid,
                    selected = showProperties
                ) { showProperties = true }
            }
            if (existing != null) {
                IconButton(onClick = { onTogglePinned(existing) }, modifier = Modifier.size(44.dp)) {
                    Icon(
                        painterResource(KadanIcons.Pin.solid),
                        contentDescription = if (existing.pinned) "Lepas sematan" else "Sematkan",
                        tint = if (existing.pinned) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(23.dp)
                    )
                }
            }
            Box {
                IconButton(onClick = { menuOpen = true }, modifier = Modifier.size(44.dp)) {
                    Icon(
                        painterResource(KadanIcons.More.solid),
                        contentDescription = "Menu knote",
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(24.dp)
                    )
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    @Composable
                    fun item(labelText: String, iconRes: Int, danger: Boolean = false, action: () -> Unit) {
                        DropdownMenuItem(
                            text = {
                                Text(
                                    labelText,
                                    color = if (danger) MaterialTheme.colorScheme.error
                                    else MaterialTheme.colorScheme.onSurface
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    painterResource(iconRes),
                                    contentDescription = null,
                                    tint = if (danger) MaterialTheme.colorScheme.error
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            },
                            onClick = {
                                menuOpen = false
                                action()
                            }
                        )
                    }
                    if (existing != null) {
                        item("Duplikat", R.drawable.ic_dev_copy) {
                            leave {
                                onDuplicateNote(
                                    existing,
                                    uniqueTitle("${existing.title} (salinan)", notes)
                                ) {}
                                onBackToList()
                            }
                        }
                        item(
                            if (existing.archived) "Keluarkan dari arsip" else "Arsipkan",
                            KadanIcons.Layers.solid
                        ) {
                            leave {
                                onUpdateNote(existing.copy(archived = !existing.archived))
                                onBackToList()
                            }
                        }
                    }
                    item("Bagikan Markdown (.md)", KadanIcons.ArrowRight.solid) {
                        shareNoteFile(context, title, bodyValue.text, markdown = true)
                    }
                    item("Bagikan teks (.txt)", KadanIcons.ArrowRight.solid) {
                        shareNoteFile(context, title, bodyValue.text, markdown = false)
                    }
                    item("Salin isi", R.drawable.ic_dev_copy) {
                        clipboard.setText(AnnotatedString(bodyValue.text))
                    }
                    item("Tambah gambar", KadanIcons.Eye.solid) {
                        launchPicker()
                    }
                    item("Foto dari kamera", KadanIcons.Eye.solid) {
                        launchCamera()
                    }
                    if (existing != null && existing.trashedAt != 0L) {
                        item("Pulihkan dari sampah", KadanIcons.ArrowRight.solid) {
                            onUpdateNote(existing.copy(trashedAt = 0))
                            onBackToList()
                        }
                        item("Hapus permanen", KadanIcons.Trash.solid, danger = true) {
                            confirmPermanentDelete = true
                        }
                    } else if (existing != null) {
                        item("Pindah ke sampah", KadanIcons.Trash.solid, danger = true) {
                            onUpdateNote(
                                existing.copy(
                                    trashedAt = System.currentTimeMillis(),
                                    pinned = false, reminderAt = 0
                                )
                            )
                            onBackToList()
                        }
                    }
                }
            }
        }

        // v3.2.2 editor natural (Craft/Bear/Notion): judul besar
        // tanpa outlined field / kartu duplikat, metadata satu baris
        // kecil, status autosave unobtrusive di baris yang sama.
        if (preview) {
            Text(
                title.ifBlank { "(tanpa judul)" },
                style = com.azerostudio.kadan.ui.theme.KadanReadingType.title,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        } else {
            BasicTextField(
                value = title,
                onValueChange = { title = it.replace("\n", " ") },
                singleLine = true,
                textStyle = com.azerostudio.kadan.ui.theme.KadanReadingType.title.copy(
                    color = MaterialTheme.colorScheme.onSurface
                ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                decorationBox = { inner ->
                    Box {
                        if (title.isBlank()) {
                            Text(
                                "Judul knote",
                                style = com.azerostudio.kadan.ui.theme.KadanReadingType.title,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                    .copy(alpha = 0.55f)
                            )
                        }
                        inner()
                    }
                }
            )
            if (duplicateTitle) {
                Text(
                    "Judul ini sudah dipakai — wikilink [[…]] butuh judul unik.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }
        }
        if (!typing) Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            EditorMetaItem(
                iconRes = when {
                    duplicateTitle -> KadanIcons.Flag.solid
                    saving || dirty -> KadanIcons.Timer.solid
                    else -> KadanIcons.Check.solid
                },
                label = when {
                    duplicateTitle -> "Judul duplikat"
                    saving || dirty -> "Menyimpan…"
                    savedOnce || existing != null -> "Tersimpan"
                    else -> "Knote baru"
                },
                tint = when {
                    duplicateTitle -> MaterialTheme.colorScheme.error
                    saving || dirty -> MaterialTheme.colorScheme.onSurfaceVariant
                    else -> MaterialTheme.colorScheme.primary
                }
            )
            if (label.isNotBlank()) {
                EditorMetaItem(KadanIcons.Layers.solid, label)
            }
            EditorMetaItem(KadanIcons.Text.solid, "$liveWords kata")
            if (totalChecks > 0) {
                EditorMetaItem(
                    KadanIcons.Tasks.solid,
                    "Checklist $doneChecks/$totalChecks"
                )
            }
            if (liveTags.isNotEmpty()) {
                EditorMetaItem(KadanIcons.Flag.solid, "${liveTags.size} #tag")
            }
            if (reminderAt > System.currentTimeMillis()) {
                EditorMetaItem(
                    KadanIcons.Bell.solid,
                    "Pengingat ${noteDateLabel(reminderAt)}"
                )
            }
            if (existing != null) {
                EditorMetaItem(
                    KadanIcons.Calendar.solid,
                    "Diubah ${relativeTimeLabel(existing.updatedAt, System.currentTimeMillis())}"
                )
            }
        }
        // Lampiran gambar inline di isi catatan (v3.2.2): ketuk =
        // fullscreen, tombol kecil = ubah ukuran tampilan / hapus.
        if (!typing && attachments.isNotEmpty()) {
            Column(Modifier.heightIn(max = 172.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                attachments.forEach { attachment ->
                    val attachmentBitmap =
                        rememberNoteBitmap(attachment.fileName, maxSide = 1024)
                    if (attachmentBitmap != null) {
                        Box(
                            Modifier.then(
                                if (attachment.half) {
                                    Modifier.fillMaxWidth(0.55f)
                                } else {
                                    Modifier.fillMaxWidth()
                                }
                            )
                        ) {
                            Image(
                                bitmap = attachmentBitmap,
                                contentDescription = "Gambar lampiran knote",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxWidth()
                                    .height(if (attachment.half) 150.dp else 210.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { fullscreenAttachment = attachment }
                            )
                            Row(
                                Modifier.align(Alignment.TopEnd).padding(6.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(
                                    onClick = {
                                        attachments = attachments.map {
                                            if (it == attachment) {
                                                it.copy(half = !it.half)
                                            } else {
                                                it
                                            }
                                        }
                                    },
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surface
                                        .copy(alpha = 0.92f)
                                ) {
                                    Text(
                                        if (attachment.half) "Besar" else "Kecil",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(
                                            horizontal = 8.dp, vertical = 4.dp
                                        )
                                    )
                                }
                                Surface(
                                    onClick = {
                                        attachments = attachments - attachment
                                        val usedElsewhere = notes.any { note ->
                                            note.id != editingId &&
                                                note.attachmentList().any {
                                                    it.fileName == attachment.fileName
                                                }
                                        }
                                        if (!usedElsewhere) {
                                            noteImageFile(
                                                context, attachment.fileName
                                            ).delete()
                                        }
                                    },
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surface
                                        .copy(alpha = 0.92f)
                                ) {
                                    Icon(
                                        painterResource(KadanIcons.Trash.solid),
                                        contentDescription = "Hapus gambar",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.padding(5.dp).size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (preview) {
            Column(
                modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (liveTags.isNotEmpty() || label.isNotBlank()) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.horizontalScroll(rememberScrollState())
                    ) {
                        if (label.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer
                            ) {
                                Row(
                                    Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        painterResource(KadanIcons.Layers.solid),
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Text(
                                        label,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                            }
                        }
                        liveTags.take(5).forEach { tag ->
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    "#$tag",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                }
                if (totalChecks > 0) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        LinearProgressIndicator(
                            progress = { doneChecks.toFloat() / totalChecks },
                            modifier = Modifier.fillMaxWidth().height(5.dp)
                                .clip(RoundedCornerShape(999.dp)),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                        )
                        Text(
                            "Progres checklist $doneChecks dari $totalChecks selesai",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (bodyValue.text.isBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { preview = false }
                            .padding(vertical = 10.dp, horizontal = 4.dp)
                    ) {
                        Icon(
                            painterResource(KadanIcons.Edit.solid),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            "Knote ini masih kosong — ketuk buat mulai menulis.",
                            style = MaterialTheme.typography.bodyMedium,
                            fontStyle = FontStyle.Italic,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    MarkdownBody(
                        body = bodyValue.text,
                        notes = linkNotes,
                        onWikiLink = { target ->
                            val resolved = resolveWikiLink(linkNotes, target)
                            if (resolved != null) {
                                if (resolved.id != editingId) leave { onOpenNote(resolved) }
                            } else {
                                leave { onCreateAndOpen(target) }
                            }
                        },
                        onToggleCheckbox = { index ->
                            bodyValue = bodyValue.copy(
                                text = toggleCheckboxAt(bodyValue.text, index)
                            )
                            val current = notes.firstOrNull { it.id == editingId }
                            if (current != null && titleValid) {
                                onSaveNote(current, title, bodyValue.text)
                            }
                        }
                    )
                }

                val current = notes.firstOrNull { it.id == editingId }
                if (current != null) {
                    val outgoing = outgoingLinksOf(linkNotes, current)
                    val unresolved = unresolvedLinksOf(linkNotes, current)
                    val backlinks = backlinksOf(linkNotes, current)
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                    )
                    KnoteLinkSectionHeader(
                        iconRes = KadanIcons.Chart.solid,
                        title = "Backlinks",
                        count = backlinks.size
                    )
                    if (backlinks.isEmpty()) {
                        Text(
                            "Belum ada. Tulis [[${current.title}]] di knote lain " +
                                "buat menghubungkannya ke sini.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        backlinks.forEach { linked ->
                            LinkRow(linked.title, "Knote yang menaut ke sini", exists = true) {
                                leave { onOpenNote(linked) }
                            }
                        }
                    }
                    if (outgoing.isNotEmpty() || unresolved.isNotEmpty()) {
                        KnoteLinkSectionHeader(
                            iconRes = KadanIcons.ArrowRight.solid,
                            title = "Tautan keluar",
                            count = outgoing.size + unresolved.size
                        )
                        outgoing.forEach { linked ->
                            LinkRow(linked.title, "Knote terkait", exists = true) {
                                leave { onOpenNote(linked) }
                            }
                        }
                        unresolved.forEach { target ->
                            LinkRow(target, "Belum ada — ketuk buat bikin", exists = false) {
                                leave { onCreateAndOpen(target) }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
        } else {
            // Area menulis tanpa border besar; toolbar di bawahnya
            // naik mengikuti keyboard lewat imePadding halaman.
            BasicTextField(
                value = bodyValue,
                visualTransformation = if (raw) androidx.compose.ui.text.input.VisualTransformation.None else visual,
                onValueChange = { next ->
                    val i = next.selection.start
                    val at = next.text.lastIndexOf('\n',i-1)+1
                    if (!raw && next.text == bodyValue.text && next.selection.collapsed &&
                        i in at..(at+5) && (next.text.startsWith("- [ ] ",at) || next.text.startsWith("- [x] ",at,true))) {
                        val mark = if (next.text[at+3]==' ') "x" else " "
                        edit(TextFieldValue(next.text.replaceRange(at+3,at+4,mark),TextRange(at+6)))
                    } else edit(next)
                },
                modifier = Modifier.fillMaxWidth().weight(1f)
                    .padding(horizontal = 4.dp)
                    .focusRequester(bodyFocus),
                textStyle = com.azerostudio.kadan.ui.theme.KadanReadingType.body.copy(
                    lineHeight = 27.sp,
                    color = MaterialTheme.colorScheme.onSurface
                ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                decorationBox = { inner ->
                    Box {
                        if (bodyValue.text.isEmpty()) {
                            Text(
                                "Mulai menulis…",
                                style = com.azerostudio.kadan.ui.theme.KadanReadingType.body,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                    .copy(alpha = 0.6f)
                            )
                        }
                        inner()
                    }
                }
            )

            if (tableDialog) TableDialog(bodyValue,{ tableDialog=false }) { edit(it);tableDialog=false }
            if (insertMenu) androidx.compose.material3.ModalBottomSheet(onDismissRequest = { insertMenu = false }) {
                Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
                    Text("Sisipkan dan format", style = MaterialTheme.typography.titleLarge)
                    fun add(value: String) { edit(insertText(bodyValue, value)); insertMenu=false }
                    @Composable fun option(label: String, run: () -> Unit) {
                        TextButton({ insertMenu=false;run() },Modifier.fillMaxWidth()) { Text(label) }
                    }
                    option(if (raw) "Editor visual" else "Markdown lanjutan") { raw = !raw }
                    option("Garis bawah") { edit(applyToolbarAction(bodyValue,ToolbarAction.UNDERLINE)) }
                    for (level in 1..3) option("Judul $level") {
                        val pos = bodyValue.text.lastIndexOf('\n', bodyValue.selection.min-1)+1
                        val old = bodyValue.text.substring(pos).takeWhile { it == '#' }
                        val count = if (old.length in 1..3 && bodyValue.text.getOrNull(pos+old.length)==' ') old.length+1 else 0
                        val prefix = if(count==level+1) "" else "#".repeat(level)+" "
                        edit(TextFieldValue(bodyValue.text.replaceRange(pos,pos+count,prefix),TextRange(pos+prefix.length)))
                    }
                    option("Garis pemisah") { add("\n---\n") }
                    option("Blok kode") { edit(applyToolbarAction(bodyValue,ToolbarAction.FENCE)) }
                    option("Tabel") { tableDialog=true }
                    option("Gambar") { launchPicker() }
                    option("Impor Markdown di akhir") { importNote.launch(arrayOf("text/*","application/octet-stream")) }
                    option("Ekspor Markdown") { shareNoteFile(context,title,bodyValue.text,true) }
                }
            }
            MarkdownToolbar(
                menu = { insertMenu=true },
                undo = { bodyValue=history.undo(bodyValue) },
                redo = { bodyValue=history.redo(bodyValue) },
                selection = !bodyValue.selection.collapsed,
                onAction = { action ->
                    if (action == ToolbarAction.LINK) {
                        linkLabel = bodyValue.text.substring(bodyValue.selection.min,bodyValue.selection.max)
                        address = "https://"
                        link = true
                    } else edit(applyToolbarAction(bodyValue, action))
                    bodyFocus.requestFocus()
                },
                onAttachImage = { launchPicker() },
                onCamera = { launchCamera() }
            )
        }

        // v2.0.7: tidak ada tombol Simpan — autosave yang kerja.
        // Baris bawah hanya muncul untuk knote di sampah.
        if (existing != null && existing.trashedAt != 0L) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = {
                        onUpdateNote(existing.copy(trashedAt = 0))
                        onBackToList()
                    },
                    modifier = Modifier.weight(1f).heightIn(min = 46.dp),
                    shape = RoundedCornerShape(16.dp)
                ) { Text("Pulihkan") }
                OutlinedButton(
                    onClick = { confirmPermanentDelete = true },
                    modifier = Modifier.weight(1f).heightIn(min = 46.dp),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text("Hapus permanen", color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }

    // Preview fullscreen lampiran: cubit buat zoom, geser buat pan.
    fullscreenAttachment?.let { attachment ->
        val fullBitmap = rememberNoteBitmap(attachment.fileName, maxSide = 2048)
        var zoom by remember(attachment.fileName) { mutableFloatStateOf(1f) }
        var pan by remember(attachment.fileName) { mutableStateOf(Offset.Zero) }
        androidx.compose.ui.window.Dialog(
            onDismissRequest = { fullscreenAttachment = null },
            properties = androidx.compose.ui.window.DialogProperties(
                usePlatformDefaultWidth = false
            )
        ) {
            Box(
                Modifier.fillMaxSize().background(Color.Black)
                    .clickable { fullscreenAttachment = null },
                contentAlignment = Alignment.Center
            ) {
                if (fullBitmap != null) {
                    Image(
                        bitmap = fullBitmap,
                        contentDescription = "Gambar lampiran fullscreen",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                            .pointerInput(attachment.fileName) {
                                detectTransformGestures { _, panChange, zoomChange, _ ->
                                    zoom = (zoom * zoomChange).coerceIn(1f, 5f)
                                    pan += panChange
                                }
                            }
                            .graphicsLayer {
                                scaleX = zoom
                                scaleY = zoom
                                translationX = pan.x
                                translationY = pan.y
                            }
                    )
                }
                IconButton(
                    onClick = { fullscreenAttachment = null },
                    modifier = Modifier.align(Alignment.TopEnd).padding(12.dp)
                ) {
                    Icon(
                        painterResource(KadanIcons.Close.solid),
                        contentDescription = "Tutup preview",
                        tint = Color.White,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
        }
    }

    // Properti knote (v2.0.9): bottom sheet terpisah, BUKAN panel
    // inline di atas editor. Editor selalu bersih — header, banner
    // judul, meta ringkas, lalu isi/toolbar — properti hanya muncul
    // saat ikon info diketuk, menutup lewat swipe/tombol Selesai/back,
    // tanpa menggeser atau menimpa isi editor.
    if (showProperties) {
        ModalBottomSheet(
            onDismissRequest = { showProperties = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ) {
            Column(
                modifier = Modifier.fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        Modifier.size(38.dp).clip(RoundedCornerShape(12.dp))
                            .background(
                                Brush.linearGradient(listOf(accent.first, accent.second))
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painterResource(knoteIconRes(icon)),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                    Column(Modifier.weight(1f)) {
                        Text(
                            "Properti knote",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            title.ifBlank { "(tanpa judul)" },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = { showProperties = false },
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            painterResource(KadanIcons.Close.solid),
                            contentDescription = "Tutup properti",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Text(
                    "Warna knote",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    // Otomatis (hash judul/tag)
                    Box(
                        Modifier.size(34.dp).clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                            .border(
                                if (colorIndex == -1) 2.5.dp else 1.dp,
                                if (colorIndex == -1) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outlineVariant,
                                CircleShape
                            )
                            .clickable { colorIndex = -1 },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "A",
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    LocalAppearance.current.accents.forEachIndexed { index, pair ->
                        Box(
                            Modifier.size(34.dp).clip(CircleShape)
                                .background(
                                    Brush.linearGradient(listOf(pair.first, pair.second))
                                )
                                .border(
                                    if (colorIndex == index) 2.5.dp else 0.dp,
                                    MaterialTheme.colorScheme.onSurface,
                                    CircleShape
                                )
                                .clickable { colorIndex = index },
                            contentAlignment = Alignment.Center
                        ) {
                            if (colorIndex == index) {
                                Icon(
                                    painterResource(KadanIcons.Check.solid),
                                    contentDescription = "Warna terpilih",
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
                Text(
                    "Ikon cover",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    KnoteIconKeys.forEach { (key, _) ->
                        val selected = icon == key
                        Box(
                            Modifier.size(36.dp).clip(RoundedCornerShape(11.dp))
                                .background(
                                    if (selected) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surfaceContainerHighest
                                )
                                .border(
                                    if (selected) 2.dp else 0.dp,
                                    MaterialTheme.colorScheme.primary,
                                    RoundedCornerShape(11.dp)
                                )
                                .clickable { icon = key },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painterResource(knoteIconRes(key)),
                                contentDescription = key.ifBlank { "knote" },
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it.take(32) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text("Label / folder") },
                    placeholder = { Text("mis. Sekolah, Ide, Pribadi") },
                    shape = RoundedCornerShape(14.dp)
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    KnoteLabelSuggestions.forEach { suggestion ->
                        KnoteFilterChip(
                            label = suggestion,
                            selected = label.equals(suggestion, ignoreCase = true)
                        ) { label = suggestion }
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        painterResource(KadanIcons.Bell.solid),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(19.dp)
                    )
                    Text(
                        if (reminderAt > System.currentTimeMillis()) {
                            "Pengingat ${noteDateLabel(reminderAt)}"
                        } else {
                            "Tanpa pengingat"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    if (reminderAt != 0L) {
                        TextButton(onClick = { reminderAt = 0L }) { Text("Hapus") }
                    }
                    OutlinedButton(
                        onClick = { pickReminder() },
                        shape = RoundedCornerShape(12.dp)
                    ) { Text("Atur") }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    KnoteFilterChip(label = "+1 jam", selected = false) {
                        reminderAt = System.currentTimeMillis() + 3_600_000
                    }
                    KnoteFilterChip(label = "Besok 08.00", selected = false) {
                        reminderAt = LocalDate.now(NoteZone).plusDays(1)
                            .atTime(8, 0).atZone(NoteZone).toInstant().toEpochMilli()
                    }
                    KnoteFilterChip(
                        label = "Tambah gambar (${attachments.size})",
                        selected = false,
                        icon = KadanIcons.Eye.solid
                    ) { launchPicker() }
                }
                // Metadata rapi (v2.0.7): dibuat/diubah/kata/tautan.
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                )
                val metaNote = notes.firstOrNull { it.id == editingId }
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    if (metaNote != null) {
                        EditorMetaItem(
                            KadanIcons.Calendar.solid,
                            "Dibuat ${noteDateLabel(metaNote.createdAt)}"
                        )
                        EditorMetaItem(
                            KadanIcons.Edit.solid,
                            "Diubah ${noteDateLabel(metaNote.updatedAt)}"
                        )
                        EditorMetaItem(
                            KadanIcons.Chart.solid,
                            "Tautan keluar ${outgoingLinksOf(linkNotes, metaNote).size}" +
                                " · Backlinks ${backlinksOf(linkNotes, metaNote).size}"
                        )
                    }
                    EditorMetaItem(
                        KadanIcons.Text.solid,
                        "$liveWords kata · ~${readingMinutes(liveWords)} mnt baca" +
                            if (totalChecks > 0) " · Checklist $doneChecks/$totalChecks" else ""
                    )
                }
                Button(
                    onClick = { showProperties = false },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 46.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(
                        painterResource(KadanIcons.Check.solid),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Selesai", fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }

    if (confirmPermanentDelete && existing != null) {
        AlertDialog(
            onDismissRequest = { confirmPermanentDelete = false },
            title = { Text("Hapus permanen?") },
            text = {
                Text(
                    "\"${existing.title}\" akan dihapus permanen dari database lokal " +
                        "dan tidak bisa dipulihkan."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmPermanentDelete = false
                    onDeleteNote(existing)
                }) { Text("Hapus permanen", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { confirmPermanentDelete = false }) { Text("Batal") }
            }
        )
    }
}

/** Tombol ikon mode Baca/Tulis/Properti (v2.0.7): ikon saja di pill
 * header; aktif = lingkaran royal, label tetap lewat contentDescription
 * + semantics selected supaya pembaca layar tetap jelas. */
@Composable
private fun KnoteModeIcon(
    description: String,
    iconRes: Int,
    selected: Boolean,
    onClick: () -> Unit
) {
    val content by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.onPrimary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = tween(180),
        label = "knoteModeContent"
    )
    val container by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.primary
        } else {
            Color.Transparent
        },
        animationSpec = tween(180),
        label = "knoteModeContainer"
    )
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = container,
        modifier = Modifier.size(36.dp).semantics {
            role = Role.Tab
            this.selected = selected
            contentDescription = description
        }
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                painterResource(iconRes),
                contentDescription = null,
                tint = content,
                modifier = Modifier.size(19.dp)
            )
        }
    }
}

/** Item meta editor: ikon 14dp + teks kecil, tanpa kotak/chip. */
@Composable
private fun EditorMetaItem(iconRes: Int, label: String, tint: Color = Color.Unspecified) {
    val color = if (tint == Color.Unspecified) {
        MaterialTheme.colorScheme.onSurfaceVariant
    } else {
        tint
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            painterResource(iconRes),
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(14.dp)
        )
        Text(
            label,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Bold,
            color = color,
            maxLines = 1
        )
    }
}

/** Kepala seksi tautan: ikon + judul + pil jumlah kecil. */
@Composable
private fun KnoteLinkSectionHeader(iconRes: Int, title: String, count: Int) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.fillMaxWidth().padding(top = 2.dp)
    ) {
        Icon(
            painterResource(iconRes),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(15.dp)
        )
        Text(
            title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow
        ) {
            Text(
                "$count",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
            )
        }
    }
}

/** Baris tautan ringkas: icon well kecil + judul/subjudul + chevron, tanpa kotak. */
@Composable
private fun LinkRow(label: String, subtitle: String, exists: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable { onClick() }
            .padding(horizontal = 2.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(30.dp).clip(RoundedCornerShape(9.dp))
                .background(
                    if (exists) MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.surfaceContainerLow
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painterResource(KadanIcons.Note.solid),
                contentDescription = null,
                tint = if (exists) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.size(16.dp)
            )
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                label,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = if (exists) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
        Icon(
            painterResource(KadanIcons.ChevronRight.solid),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(16.dp)
        )
    }
}

private enum class ToolbarAction {
    BOLD, ITALIC, STRIKETHROUGH, HEADING, BULLET, NUMBERED, CHECKBOX,
    WIKILINK, LINK, TAG, CODE, QUOTE, UNDERLINE, FENCE
}

@Composable
private fun MarkdownToolbar(
    menu: () -> Unit, undo: () -> Unit, redo: () -> Unit, selection: Boolean,
    onAction: (ToolbarAction) -> Unit,
    onAttachImage: () -> Unit = {},
    onCamera: () -> Unit = {}
) {
    val tools = listOf(
        Triple("Tebal", ToolbarAction.BOLD, KadanIcons.Bold.solid),
        Triple("Miring", ToolbarAction.ITALIC, KadanIcons.Italic.solid),
        Triple("Coret", ToolbarAction.STRIKETHROUGH, KadanIcons.Strikethrough.solid),
        Triple("Judul", ToolbarAction.HEADING, KadanIcons.Heading.solid),
        Triple("Daftar", ToolbarAction.BULLET, KadanIcons.ListUl.solid),
        Triple("Nomor", ToolbarAction.NUMBERED, KadanIcons.ListOl.solid),
        Triple("Checklist", ToolbarAction.CHECKBOX, KadanIcons.Tasks.solid),
        Triple("Tautan Knote", ToolbarAction.WIKILINK, KadanIcons.Note.solid),
        Triple("Link", ToolbarAction.LINK, KadanIcons.Link.solid),
        Triple("Tag", ToolbarAction.TAG, null),
        Triple("Kode", ToolbarAction.CODE, null),
        Triple("Kutipan", ToolbarAction.QUOTE, null)
    )
    Row(
        Modifier.fillMaxWidth().height(46.dp).guide("format", Tour.Editor)
            .background(MaterialTheme.colorScheme.surfaceContainerLow, RoundedCornerShape(12.dp))
            .horizontalScroll(rememberScrollState()),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(menu) { Icon(painterResource(KadanIcons.Plus.solid),"Sisipkan",Modifier.size(17.dp)) }
        if (selection) TextButton({onAction(ToolbarAction.UNDERLINE)}) { Text("U", textDecoration=androidx.compose.ui.text.style.TextDecoration.Underline) }
        tools.forEachIndexed { index, (label, action, icon) ->
            if (index == 2) {
                IconButton(undo, Modifier.semantics { contentDescription = "Urungkan" }) { Text("↶",fontSize=22.sp) }
                IconButton(redo, Modifier.semantics { contentDescription = "Ulangi" }) { Text("↷",fontSize=22.sp) }
            }
            IconButton(onClick = { onAction(action) }, modifier = Modifier.size(46.dp).semantics {
                contentDescription = label
            }) {
                if (icon != null) {
                    Icon(painterResource(icon), null, Modifier.size(19.dp))
                } else Text(when (action) {
                    ToolbarAction.TAG -> "#"
                    ToolbarAction.CODE -> "<>"
                    else -> "❞"
                }, fontWeight = FontWeight.Bold, maxLines = 1)
            }
        }
        IconButton(onClick = onAttachImage, modifier = Modifier.guide("image")) {
            Icon(painterResource(KadanIcons.Image.solid), "Gambar", Modifier.size(19.dp))
        }
        IconButton(onClick = onCamera) {
            Icon(painterResource(KadanIcons.Camera.solid), "Kamera", Modifier.size(19.dp))
        }
    }
}

/** Insert/wrap markdown at the cursor (or around the selection). */
private fun applyToolbarAction(value: TextFieldValue, action: ToolbarAction): TextFieldValue {
    val text = value.text
    val selection = value.selection
    val selected = if (selection.collapsed) "" else text.substring(selection.min, selection.max)

    fun wrapPair(open: String, close: String, placeholder: String): TextFieldValue {
        if (selected.isNotEmpty() && selection.min >= open.length &&
            text.startsWith(open,selection.min-open.length) && text.startsWith(close,selection.max)) {
            return TextFieldValue(text.replaceRange(selection.min-open.length,selection.max+close.length,selected),
                TextRange(selection.min-open.length,selection.max-open.length))
        }
        val inner = selected.ifEmpty { placeholder }
        val replacement = "$open$inner$close"
        val newText = text.replaceRange(selection.min, selection.max, replacement)
        val cursor = if (selected.isEmpty()) {
            selection.min + open.length + inner.length
        } else {
            selection.min + replacement.length
        }
        return TextFieldValue(newText, if (selected.isEmpty()) TextRange(selection.min+open.length,cursor)
            else TextRange(selection.min+open.length,cursor-close.length))
    }

    fun wrap(marker: String, placeholder: String): TextFieldValue =
        wrapPair(marker, marker, placeholder)

    fun linePrefix(prefix: String, placeholder: String): TextFieldValue {
        val lineStart = text.lastIndexOf('\n', (selection.min - 1).coerceAtLeast(0)) + 1
        val atLineStart = selection.min == lineStart
        val insert = if (atLineStart) prefix else "\n$prefix"
        val body = if (selected.isEmpty() && atLineStart &&
            (lineStart >= text.length || text[lineStart] == '\n')
        ) placeholder else ""
        val newText = text.replaceRange(selection.min, selection.max, insert + selected + body)
        val cursor = selection.min + insert.length + selected.length + body.length
        return TextFieldValue(newText, TextRange(cursor))
    }

    return when (action) {
        ToolbarAction.UNDERLINE -> wrapPair("<u>", "</u>", "teks")
        ToolbarAction.FENCE -> wrapPair("\n```\n", "\n```\n", "kode")
        ToolbarAction.BOLD -> wrap("**", "tebal")
        ToolbarAction.ITALIC -> wrap("*", "miring")
        ToolbarAction.STRIKETHROUGH -> wrap("~~", "coret")
        ToolbarAction.CODE -> wrap("`", "kode")
        ToolbarAction.WIKILINK -> wrapPair("[[", "]]", "Judul Knote")
        ToolbarAction.TAG -> {
            val needsSpace = selection.min > 0 &&
                !text[selection.min - 1].isWhitespace()
            val insert = (if (needsSpace) " " else "") + "#" +
                selected.ifEmpty { "tag" } + " "
            val newText = text.replaceRange(selection.min, selection.max, insert)
            TextFieldValue(newText, TextRange(selection.min + insert.length - 1))
        }
        ToolbarAction.HEADING -> linePrefix("## ", "Judul")
        ToolbarAction.BULLET -> linePrefix("- ", "poin")
        ToolbarAction.NUMBERED -> linePrefix("1. ", "poin")
        ToolbarAction.LINK -> wrapPair("[", "](https://)", "teks link")
        ToolbarAction.CHECKBOX -> linePrefix("- [ ] ", "tugas")
        ToolbarAction.QUOTE -> linePrefix("> ", "kutipan")
    }
}

/** Flip the [index]-th "- [ ]" / "- [x]" in [body] (preview tap). */
private fun toggleCheckboxAt(body: String, index: Int): String {
    val regex = Regex("""(?m)^(\s*[-*]\s+)\[( |x|X)]""")
    var seen = -1
    return regex.replace(body) { match ->
        seen++
        if (seen == index) {
            val flipped = if (match.groupValues[2].lowercase() == "x") " " else "x"
            "${match.groupValues[1]}[$flipped]"
        } else {
            match.value
        }
    }
}

private val CALLOUT = Regex("""^\[!(\w+)]\s*(.*)$""", RegexOption.IGNORE_CASE)

private fun calloutLabel(kind: String): String = when (kind.lowercase()) {
    "note", "info" -> "Catatan"
    "tip", "hint" -> "Tips"
    "warning", "caution" -> "Peringatan"
    "important" -> "Penting"
    "example" -> "Contoh"
    "quote" -> "Kutipan"
    "todo", "task" -> "Tugas"
    else -> kind.replaceFirstChar { it.uppercase() }
}

/**
 * Render mode Baca ala dokumen (v2.0.6): hierarki heading jelas,
 * paragraf lega, kutipan/callout hanya aksen garis kiri tipis +
 * teks (tanpa kotak berwarna berat), kode berlatar sangat tipis.
 */
@Composable
private fun MarkdownBody(
    body: String,
    notes: List<Note>,
    onWikiLink: (String) -> Unit,
    onToggleCheckbox: (Int) -> Unit
) {
    val blocks = remember(body) { parseMarkdown(body) }
    // Ordinal of each checkbox block among all checkboxes, so a preview
    // tap can flip the matching "- [ ]" line in the raw markdown.
    val checkboxOrdinals = remember(blocks) {
        var next = 0
        blocks.map { block ->
            if (block is MdBlock.Bullet && block.checked != null) next++ else -1
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        blocks.forEachIndexed { blockIndex, block ->
            when (block) {
                is MdBlock.Heading -> Column(
                    Modifier.padding(
                        top = if (blockIndex == 0) 0.dp else when (block.level) {
                            1 -> 12.dp
                            2 -> 10.dp
                            else -> 8.dp
                        }
                    )
                ) {
                    InlineMarkdown(
                        text = block.text,
                        style = when (block.level) {
                            1 -> MaterialTheme.typography.headlineMedium
                            2 -> MaterialTheme.typography.headlineSmall
                            3 -> MaterialTheme.typography.titleMedium
                            else -> MaterialTheme.typography.titleSmall
                        },
                        fontWeight = FontWeight.ExtraBold,
                        color = if (block.level == 2) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        notes = notes,
                        onWikiLink = onWikiLink
                    )
                    if (block.level == 1) {
                        Spacer(Modifier.height(5.dp))
                        Box(
                            Modifier.width(30.dp).height(3.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(MaterialTheme.colorScheme.primary)
                        )
                    }
                }

                is MdBlock.Paragraph -> InlineMarkdown(
                    text = block.text,
                    style = MaterialTheme.typography.bodyLarge,
                    notes = notes,
                    onWikiLink = onWikiLink
                )

                is MdBlock.Bullet -> {
                    if (block.checked != null) {
                        val index = checkboxOrdinals[blockIndex]
                        Row(
                            verticalAlignment = Alignment.Top,
                            modifier = Modifier.fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onToggleCheckbox(index) }
                                .padding(vertical = 3.dp)
                        ) {
                            Box(
                                Modifier.size(20.dp)
                                    .border(
                                        1.6.dp,
                                        if (block.checked) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        RoundedCornerShape(6.dp)
                                    )
                                    .background(
                                        if (block.checked) {
                                            MaterialTheme.colorScheme.primaryContainer
                                        } else {
                                            Color.Transparent
                                        },
                                        RoundedCornerShape(6.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (block.checked) {
                                    Icon(
                                        painterResource(KadanIcons.Check.solid),
                                        contentDescription = "Selesai",
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.width(10.dp))
                            InlineMarkdown(
                                text = block.text,
                                style = MaterialTheme.typography.bodyLarge,
                                strikethrough = block.checked,
                                color = if (block.checked) {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                } else {
                                    Color.Unspecified
                                },
                                notes = notes,
                                onWikiLink = onWikiLink,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    } else {
                        Row(verticalAlignment = Alignment.Top, modifier = Modifier.fillMaxWidth()) {
                            Box(
                                Modifier.width(20.dp).padding(top = 9.dp),
                                contentAlignment = Alignment.TopCenter
                            ) {
                                Box(
                                    Modifier.size(5.dp).clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary)
                                )
                            }
                            InlineMarkdown(
                                text = block.text,
                                style = MaterialTheme.typography.bodyLarge,
                                notes = notes,
                                onWikiLink = onWikiLink,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                is MdBlock.Numbered -> Row(
                    verticalAlignment = Alignment.Top,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "${block.number}.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.width(26.dp)
                    )
                    InlineMarkdown(
                        text = block.text,
                        style = MaterialTheme.typography.bodyLarge,
                        notes = notes,
                        onWikiLink = onWikiLink,
                        modifier = Modifier.weight(1f)
                    )
                }

                is MdBlock.Quote -> {
                    val lines = block.text.split("\n")
                    val callout = CALLOUT.matchEntire(lines.firstOrNull()?.trim().orEmpty())
                    val quoteBody = if (callout != null) {
                        (listOf(callout.groupValues[2]) + lines.drop(1))
                            .joinToString("\n").trim()
                    } else {
                        block.text
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth()
                            .height(IntrinsicSize.Min)
                            .padding(vertical = 2.dp)
                    ) {
                        Box(
                            Modifier.width(3.dp).fillMaxHeight()
                                .clip(RoundedCornerShape(999.dp))
                                .background(
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.75f)
                                )
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(
                            Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            if (callout != null) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        painterResource(KadanIcons.Flag.solid),
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        calloutLabel(callout.groupValues[1]),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            if (quoteBody.isNotBlank()) {
                                InlineMarkdown(
                                    text = quoteBody,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontStyle = if (callout == null) {
                                        FontStyle.Italic
                                    } else {
                                        null
                                    },
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    notes = notes,
                                    onWikiLink = onWikiLink
                                )
                            }
                        }
                    }
                }

                is MdBlock.Code -> Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                        .border(
                            1.dp,
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                            RoundedCornerShape(12.dp)
                        )
                ) {
                    Text(
                        block.text,
                        fontFamily = FontFamily.Monospace,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    )
                }

                MdBlock.Divider -> HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                    modifier = Modifier.padding(vertical = 6.dp)
                )
            }
        }
    }
}

@Composable
private fun InlineMarkdown(
    text: String,
    style: TextStyle,
    notes: List<Note>,
    onWikiLink: (String) -> Unit,
    modifier: Modifier = Modifier,
    fontWeight: FontWeight? = null,
    fontStyle: FontStyle? = null,
    strikethrough: Boolean = false,
    color: Color = Color.Unspecified
) {
    val primary = MaterialTheme.colorScheme.primary
    val unresolvedColor = MaterialTheme.colorScheme.onSurfaceVariant
    val codeBackground = MaterialTheme.colorScheme.surfaceContainer
    val highlightBackground = MaterialTheme.colorScheme.primaryContainer
    val context = LocalContext.current
    val annotated: AnnotatedString = remember(text, notes, primary, unresolvedColor, strikethrough) {
        buildAnnotatedString {
            val wrap: () -> Unit = {
                parseInline(text).forEach { segment ->
                    when (segment) {
                        is MdSegment.Text -> append(segment.text)
                        is MdSegment.Bold -> withStyle(SpanStyle(fontWeight = FontWeight.ExtraBold)) {
                            append(segment.text)
                        }
                        is MdSegment.Italic -> withStyle(SpanStyle(fontStyle = FontStyle.Italic)) {
                            append(segment.text)
                        }
                        is MdSegment.Code -> withStyle(
                            SpanStyle(fontFamily = FontFamily.Monospace, background = codeBackground)
                        ) { append(segment.text) }
                        is MdSegment.Strikethrough -> withStyle(
                            SpanStyle(textDecoration = TextDecoration.LineThrough)
                        ) { append(segment.text) }
                        is MdSegment.Highlight -> withStyle(
                            SpanStyle(background = highlightBackground, fontWeight = FontWeight.Bold)
                        ) { append(segment.text) }
                        is MdSegment.Link -> {
                            pushStringAnnotation("url", segment.url)
                            withStyle(
                                SpanStyle(
                                    color = primary,
                                    fontWeight = FontWeight.Bold,
                                    textDecoration = TextDecoration.Underline
                                )
                            ) { append(segment.label) }
                            pop()
                        }
                        is MdSegment.WikiLink -> {
                            val exists = resolveWikiLink(notes, segment.target) != null
                            pushStringAnnotation("wikilink", segment.target)
                            withStyle(
                                SpanStyle(
                                    color = if (exists) primary else unresolvedColor,
                                    fontWeight = FontWeight.Bold,
                                    textDecoration = if (exists) {
                                        null
                                    } else {
                                        TextDecoration.Underline
                                    }
                                )
                            ) { append(segment.label) }
                            pop()
                        }
                    }
                }
            }
            if (strikethrough) {
                withStyle(SpanStyle(textDecoration = TextDecoration.LineThrough)) { wrap() }
            } else {
                wrap()
            }
        }
    }

    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    Text(
        text = annotated,
        style = style,
        color = color,
        fontWeight = fontWeight,
        fontStyle = fontStyle,
        onTextLayout = { layout = it },
        modifier = modifier.pointerInput(annotated) {
            detectTapGestures { position ->
                val result = layout ?: return@detectTapGestures
                val offset = result.getOffsetForPosition(position)
                val wiki = annotated.getStringAnnotations("wikilink", offset, offset)
                    .firstOrNull()
                if (wiki != null) {
                    onWikiLink(wiki.item)
                } else {
                    annotated.getStringAnnotations("url", offset, offset)
                        .firstOrNull()?.let { annotation ->
                            val url = annotation.item
                            if (url.startsWith("http://") || url.startsWith("https://") ||
                                url.startsWith("mailto:")
                            ) {
                                runCatching {
                                    context.startActivity(
                                        Intent(Intent.ACTION_VIEW, android.net.Uri.parse(url))
                                    )
                                }
                            }
                        }
                }
            }
        }
    )
}

@Composable
private fun NotesGraph(
    notes: List<Note>,
    onOpenNote: (Note) -> Unit,
    onBack: () -> Unit
) {
    val edges = remember(notes) { graphEdges(notes) }
    val degree = remember(notes, edges) {
        val map = mutableMapOf<Long, Int>()
        edges.forEach { (from, to) ->
            map[from] = (map[from] ?: 0) + 1
            map[to] = (map[to] ?: 0) + 1
        }
        map
    }
    val graphNotes = remember(notes, degree) {
        notes.sortedByDescending { degree[it.id] ?: 0 }.take(40)
    }
    val byId = remember(notes) { notes.associateBy { it.id } }
    val density = androidx.compose.ui.platform.LocalDensity.current

    // Interaksi graph: node bisa diseret, kanvas bisa di-pinch zoom +
    // pan, tap node memilih (highlight koneksi), tap lagi membuka.
    var selectedId by remember { mutableStateOf<Long?>(null) }
    var dragOffsets by remember { mutableStateOf<Map<Long, Offset>>(emptyMap()) }
    var scale by remember { mutableFloatStateOf(1f) }
    var pan by remember { mutableStateOf(Offset.Zero) }
    val neighbors = remember(selectedId, edges) {
        val sel = selectedId ?: return@remember emptySet<Long>()
        edges.flatMap { (a, b) ->
            when (sel) { a -> listOf(b); b -> listOf(a); else -> emptyList() }
        }.toSet()
    }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        NotesHeader(
            title = "Graph Knote",
            subtitle = "${notes.size} knote · ${edges.size} koneksi wikilink",
            onBack = onBack
        )

        if (notes.isEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                )
            ) {
                Column(
                    Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        "Graph masih kosong",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        "Bikin dua knote, lalu hubungkan dengan menulis " +
                            "[[Judul Knote Lain]] di dalam isinya. Node dan " +
                            "garis koneksinya muncul di sini.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        } else {
            // Tinggi kartu proporsional jumlah node — 2 knote tidak
            // butuh kartu raksasa yang hampa.
            val cardHeight = when {
                graphNotes.size <= 2 -> 208.dp
                graphNotes.size <= 4 -> 248.dp
                graphNotes.size <= 8 -> 300.dp
                else -> 360.dp
            }
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                )
            ) {
                BoxWithConstraints(
                    modifier = Modifier.fillMaxWidth().height(cardHeight)
                ) {
                    val widthDp = maxWidth.value
                    val heightDp = maxHeight.value
                    // Layout adaptif (satuan dp, relatif titik tengah):
                    // sedikit node = cluster rapat di tengah; banyak
                    // node = lingkaran awal lalu relaksasi force-directed
                    // deterministik (tolak antar-node + pegas wikilink +
                    // gravitasi tengah), jadi yang terhubung berkumpul.
                    val basePositions = remember(graphNotes, edges, widthDp, heightDp) {
                        val n = graphNotes.size
                        val pts = MutableList(n) { i ->
                            when {
                                n == 1 -> Offset.Zero
                                n == 2 -> Offset(if (i == 0) -64f else 64f, 0f)
                                else -> {
                                    val spread = when {
                                        n <= 4 -> 78f
                                        n <= 8 -> minOf(widthDp, heightDp) * 0.34f
                                        else -> minOf(widthDp, heightDp) * 0.40f
                                    }
                                    val angle = 2 * PI * i / n - PI / 2
                                    Offset(
                                        (spread * cos(angle)).toFloat(),
                                        (spread * sin(angle)).toFloat()
                                    )
                                }
                            }
                        }
                        if (n > 4) {
                            val indexOf = graphNotes.withIndex()
                                .associate { (i, note) -> note.id to i }
                            val links = edges.mapNotNull { (a, b) ->
                                val ia = indexOf[a]; val ib = indexOf[b]
                                if (ia != null && ib != null) ia to ib else null
                            }
                            val maxX = widthDp / 2 - 52f
                            val maxY = heightDp / 2 - 44f
                            repeat(90) {
                                val force = MutableList(n) { Offset.Zero }
                                for (i in 0 until n) {
                                    for (j in i + 1 until n) {
                                        var dx = pts[i].x - pts[j].x
                                        var dy = pts[i].y - pts[j].y
                                        var distSq = dx * dx + dy * dy
                                        if (distSq < 1f) { dx = (i - j).toFloat(); dy = 1f; distSq = dx * dx + 1f }
                                        val repulse = 5200f / distSq
                                        val dist = kotlin.math.sqrt(distSq)
                                        val fx = dx / dist * repulse
                                        val fy = dy / dist * repulse
                                        force[i] += Offset(fx, fy)
                                        force[j] -= Offset(fx, fy)
                                    }
                                }
                                links.forEach { (a, b) ->
                                    val dx = pts[b].x - pts[a].x
                                    val dy = pts[b].y - pts[a].y
                                    val dist = kotlin.math.sqrt(dx * dx + dy * dy)
                                        .coerceAtLeast(1f)
                                    val pull = (dist - 108f) * 0.045f
                                    val fx = dx / dist * pull
                                    val fy = dy / dist * pull
                                    force[a] += Offset(fx, fy)
                                    force[b] -= Offset(fx, fy)
                                }
                                for (i in 0 until n) {
                                    val gravity = Offset(-pts[i].x, -pts[i].y) * 0.012f
                                    val moved = pts[i] + (force[i] + gravity)
                                        .let { Offset(it.x.coerceIn(-9f, 9f), it.y.coerceIn(-9f, 9f)) }
                                    pts[i] = Offset(
                                        moved.x.coerceIn(-maxX, maxX),
                                        moved.y.coerceIn(-maxY, maxY)
                                    )
                                }
                            }
                        }
                        graphNotes.mapIndexed { i, note -> note.id to pts[i] }.toMap()
                    }
                    fun finalPos(id: Long): Offset {
                        val base = basePositions[id] ?: Offset.Zero
                        val drag = dragOffsets[id] ?: Offset.Zero
                        return (base + drag) * scale + pan
                    }

                    val dotColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.13f)
                    val edgeColor = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.40f)
                    val edgeDim = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.16f)
                    val edgeHot = MaterialTheme.colorScheme.primary
                    Box(
                        Modifier.fillMaxSize().pointerInput(Unit) {
                            detectTransformGestures { _, panChange, zoom, _ ->
                                scale = (scale * zoom).coerceIn(0.55f, 2.6f)
                                pan += panChange / density.density
                            }
                        }
                    ) {
                        Canvas(Modifier.fillMaxSize()) {
                            val step = 26.dp.toPx()
                            var gx = step / 2
                            while (gx < size.width) {
                                var gy = step / 2
                                while (gy < size.height) {
                                    drawCircle(dotColor, radius = 1.5f, center = Offset(gx, gy))
                                    gy += step
                                }
                                gx += step
                            }
                            val cx = size.width / 2
                            val cy = size.height / 2
                            edges.forEach { (from, to) ->
                                if (from !in basePositions || to !in basePositions) return@forEach
                                val a = finalPos(from)
                                val b = finalPos(to)
                                val hot = selectedId != null &&
                                    (from == selectedId || to == selectedId)
                                drawLine(
                                    color = when {
                                        hot -> edgeHot
                                        selectedId != null -> edgeDim
                                        else -> edgeColor
                                    },
                                    start = Offset(cx + a.x.dp.toPx(), cy + a.y.dp.toPx()),
                                    end = Offset(cx + b.x.dp.toPx(), cy + b.y.dp.toPx()),
                                    strokeWidth = if (hot) 4.5f else 2.5f
                                )
                            }
                            // 0 koneksi: garis putus-putus penghubung
                            // bayangan antar dua node pertama, biar hint
                            // wikilink-nya kebayang, bukan kartu melompong.
                            if (edges.isEmpty() && graphNotes.size >= 2) {
                                val a = finalPos(graphNotes[0].id)
                                val b = finalPos(graphNotes[1].id)
                                drawLine(
                                    color = edgeDim,
                                    start = Offset(cx + a.x.dp.toPx(), cy + a.y.dp.toPx()),
                                    end = Offset(cx + b.x.dp.toPx(), cy + b.y.dp.toPx()),
                                    strokeWidth = 2.5f,
                                    pathEffect = androidx.compose.ui.graphics.PathEffect
                                        .dashPathEffect(floatArrayOf(10f, 10f))
                                )
                            }
                        }

                        graphNotes.forEach { note ->
                            val pos = finalPos(note.id)
                            val connections = degree[note.id] ?: 0
                            val isSelected = note.id == selectedId
                            val isNeighbor = note.id in neighbors
                            val dimmed = selectedId != null && !isSelected && !isNeighbor
                            val dotSize = (32 + connections * 5).coerceAtMost(56).dp
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .offset(
                                        x = (widthDp / 2).dp + pos.x.dp - 55.dp,
                                        y = (heightDp / 2).dp + pos.y.dp - dotSize / 2
                                    )
                                    .width(110.dp)
                                    .clickable {
                                        if (isSelected) onOpenNote(note)
                                        else selectedId = note.id
                                    }
                                    .pointerInput(note.id) {
                                        detectDragGestures { change, dragAmount ->
                                            change.consume()
                                            val delta = dragAmount / density.density / scale
                                            dragOffsets = dragOffsets +
                                                (note.id to ((dragOffsets[note.id] ?: Offset.Zero) + delta))
                                        }
                                    }
                            ) {
                                Box(
                                    Modifier.size(dotSize)
                                        .clip(CircleShape)
                                        .background(
                                            when {
                                                isSelected -> MaterialTheme.colorScheme.primary
                                                connections > 0 ->
                                                    MaterialTheme.colorScheme.primaryContainer
                                                else ->
                                                    MaterialTheme.colorScheme.surfaceContainerHighest
                                            }.copy(alpha = if (dimmed) 0.45f else 1f)
                                        )
                                        .border(
                                            width = if (isSelected || isNeighbor) 2.5.dp else 1.dp,
                                            color = if (isSelected || isNeighbor) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.outlineVariant
                                            },
                                            shape = CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        note.title.trim().firstOrNull()?.uppercase() ?: "?",
                                        color = when {
                                            isSelected -> MaterialTheme.colorScheme.onPrimary
                                            connections > 0 ->
                                                MaterialTheme.colorScheme.onPrimaryContainer
                                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        fontWeight = FontWeight.ExtraBold,
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                }
                                Text(
                                    note.title,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    color = MaterialTheme.colorScheme.onSurface
                                        .copy(alpha = if (dimmed) 0.45f else 1f),
                                    modifier = Modifier.widthIn(max = 110.dp)
                                        .padding(top = 3.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(
                                            MaterialTheme.colorScheme.surface
                                                .copy(alpha = 0.72f)
                                        )
                                        .padding(horizontal = 6.dp, vertical = 1.dp)
                                )
                            }
                        }

                        if (scale != 1f || pan != Offset.Zero || dragOffsets.isNotEmpty()) {
                            Surface(
                                onClick = {
                                    scale = 1f; pan = Offset.Zero
                                    dragOffsets = emptyMap()
                                },
                                shape = RoundedCornerShape(999.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                                modifier = Modifier.align(Alignment.TopEnd)
                                    .padding(8.dp)
                            ) {
                                Text(
                                    "Reset posisi",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(
                                        horizontal = 10.dp, vertical = 6.dp
                                    )
                                )
                            }
                        }
                    }
                }
            }

            Text(
                "Seret node buat mindahin · cubit buat zoom · tap node " +
                    "buat lihat koneksinya, tap lagi buat buka knote-nya.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            val selected = selectedId?.let { byId[it] }
            if (selected != null) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                selected.title,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                "${degree[selected.id] ?: 0} koneksi wikilink",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        Button(onClick = { onOpenNote(selected) }) {
                            Text("Buka Knote")
                        }
                    }
                }
            }

            if (notes.size > graphNotes.size) {
                Text(
                    "Menampilkan ${graphNotes.size} knote paling terhubung dari ${notes.size} knote.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (edges.isEmpty()) {
                // Empty state 0 koneksi: contoh konkret pakai judul
                // knote asli user, bukan teks generik doang.
                val example = graphNotes.getOrNull(1)?.title ?: "Judul Knote Lain"
                val host = graphNotes.getOrNull(0)?.title
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    )
                ) {
                    Column(
                        Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            "Belum ada koneksi wikilink",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            if (host != null) {
                                "Buka knote \"$host\", lalu tulis ini di isinya " +
                                    "buat menghubungkannya:"
                            } else {
                                "Tulis ini di dalam sebuah knote buat " +
                                    "menghubungkannya ke knote lain:"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                "[[$example]]",
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(
                                    horizontal = 12.dp, vertical = 8.dp
                                )
                            )
                        }
                        Text(
                            "Garis putus-putus di graph nunjukin koneksi " +
                                "yang bakal terbentuk.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                Text(
                    "Daftar koneksi",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold
                )
                edges.forEach { (from, to) ->
                    val fromNote = byId[from]
                    val toNote = byId[to]
                    if (fromNote != null && toNote != null) {
                        val hot = selectedId != null &&
                            (from == selectedId || to == selectedId)
                        Surface(
                            onClick = { onOpenNote(fromNote) },
                            shape = RoundedCornerShape(12.dp),
                            color = if (hot) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerLow
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                "${fromNote.title}  ke  ${toNote.title}",
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(
                                    horizontal = 14.dp, vertical = 11.dp
                                )
                            )
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}
