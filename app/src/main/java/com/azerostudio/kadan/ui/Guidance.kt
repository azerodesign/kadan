package com.azerostudio.kadan.ui

import android.content.SharedPreferences
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.layout.*
import androidx.compose.ui.platform.*
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.*
import com.azerostudio.kadan.R
import com.azerostudio.kadan.ui.theme.*
import kotlinx.coroutines.delay

internal data class Hint(val anchor: String, val title: String, val text: String)

internal enum class Tour(val category: String, val icon: Int, vararg hints: Hint) {
    Home("Memulai dengan Kadan", KadanIcons.Home.solid,
        Hint("overview", "Hari ini", "Lihat progres hari ini. Ketuk jumlah hari untuk melihat streak dan peta aktivitas."),
        Hint("nav", "Berpindah halaman", "Ketuk tab atau geser layar untuk membuka tugas, kalender, Knote, atau fokus.")),
    Tasks("Tugas dan Kalender", KadanIcons.Tasks.solid,
        Hint("add", "Tugas dan pengingat", "Ketuk + untuk membuat tugas. Pilih tanggal tenggat dan isi jam agar Kadan mengingatkanmu."),
        Hint("order", "Prioritas", "Pilih prioritas pada formulir tugas. Ketuk urutan untuk mendahulukan prioritas atau tenggat terdekat.")),
    Calendar("Tugas dan Kalender", KadanIcons.Calendar.solid,
        Hint("date", "Kalender", "Ketuk tanggal untuk melihat tugas hari lain."),
        Hint("add", "Jadwalkan tugas", "Tombol + memakai tanggal yang sedang kamu lihat.")),
    Focus("Fokus dan Produktivitas", KadanIcons.Timer.solid,
        Hint("timer", "Sesi fokus", "Ketuk mulai lalu pilih durasi. Kamu bisa fokus dengan atau tanpa tugas."),
        Hint("lock", "Blokir aplikasi", "Pilih aplikasi di Pengaturan → Sesi fokus. Izinkan aksesibilitas dan tampilan di atas aplikasi lain agar blokir bekerja.")),
    Knote("Knote", KadanIcons.Note.solid,
        Hint("notes", "Temukan catatan", "Gunakan pencarian dan filter untuk menemukan catatan atau jurnal."),
        Hint("newNote", "Tulis ide", "Ketuk + untuk memilih templat. Buka mode tulis untuk memformat teks dan melampirkan gambar.")),
    Editor("Knote", KadanIcons.Image.solid,
        Hint("format", "Format tulisan", "Pilih teks lalu ketuk tebal, miring, atau daftar pada bilah ini."),
        Hint("image", "Lampirkan gambar", "Geser bilah untuk memilih gambar atau kamera. Lampiran tersimpan bersama catatan.")),
    Streak("Streaks", KadanIcons.Flame.solid,
        Hint("fire", "Jaga nyala api", "Selesaikan tugas setiap hari untuk menaikkan streak. Freeze dapat melindungimu saat melewatkan hari."),
        Hint("heat", "Peta aktivitas", "Warna yang lebih kuat menandai lebih banyak tugas selesai. Pilih 12 minggu atau setahun.")),
    Widget("Widgets dan Dynamic Island", KadanIcons.Layers.solid,
        Hint("widget", "Widget layar utama", "Pratinjau widget di sini. Tekan lama layar utama Android, pilih Widget lalu Kadan."),
        Hint("widget", "Pilih gaya", "Saat menambahkan widget, pilih Ember Glow atau Ember Pixel. Tekan lama widget untuk mengubah ukurannya.")),
    Island("Widgets dan Dynamic Island", KadanIcons.Bell.solid,
        Hint("island", "Dynamic Island", "Coba tampilan ringkas untuk pengingat dan fokus. Izinkan tampilan di atas aplikasi lain bila diperlukan."),
        Hint("island", "Kontrol cepat", "Ketuk kapsul untuk melihat aksi. Tutup simulasi lewat tombol stop.")),
    Access("Izin dan troubleshooting", KadanIcons.Bell.solid,
        Hint("alarm", "Periksa izin", "Periksa status alarm tepat dan notifikasi di Pusat uji fitur. Buka pengaturan bila izin belum aktif."),
        Hint("alarm", "Jika terlambat", "Periksa pembatasan baterai. Di HyperOS, izinkan mulai otomatis untuk Kadan lalu uji kembali."));
    val steps = hints.toList()
}

internal class Tutor(val prefs: SharedPreferences) {
    var tour by mutableStateOf<Tour?>(null)
    var index by mutableIntStateOf(0)
    val anchor get() = tour?.steps?.get(index)?.anchor
    var bounds by mutableStateOf(Rect.Zero)
    var demoVisible by mutableStateOf(false)
    fun open(next: Tour?, replay: Boolean = false) {
        bounds = Rect.Zero
        index = 0
        tour = next?.takeIf { replay || !prefs.contains(it.name) }
    }
    fun dismiss(status: String? = null) {
        if (status != null) tour?.let { prefs.edit().putString(it.name, status).apply() }
        open(null)
    }
    fun move(delta: Int) {
        val steps = tour?.steps ?: return
        if (index + delta >= steps.size) dismiss("done")
        else {
            val old = anchor
            index = (index + delta).coerceAtLeast(0)
            if (old != anchor) bounds = Rect.Zero
        }
    }
}

internal val LocalTutor = compositionLocalOf<Tutor?> { null }

// Only track the requested anchor. The clipped bounds follow IME, pager and scroll.
@OptIn(ExperimentalFoundationApi::class)
internal fun Modifier.guide(key: String, demo: Tour? = null): Modifier = composed {
    val tutor = LocalTutor.current ?: return@composed this
    val active = tutor.anchor == key
    val watch = demo != null && tutor.demoVisible && tutor.tour == null && !tutor.prefs.contains(demo.name)
    if (!active && !watch) return@composed this
    val requester = remember { BringIntoViewRequester() }
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(active, visible) {
        if (active) {
            delay(180)
            if (tutor.anchor == key) requester.bringIntoView()
        } else if (visible && watch) {
            delay(650)
            if (tutor.tour == null && tutor.demoVisible) tutor.open(demo)
        }
    }
    DisposableEffect(active) {
        onDispose { if (active && tutor.anchor == key) tutor.bounds = Rect.Zero }
    }
    bringIntoViewRequester(requester).onGloballyPositioned {
        val rect = it.boundsInWindow()
        if (active && tutor.anchor == key) tutor.bounds = rect
        if (watch) visible = rect.height >= it.size.height * .85f
    }
}

@Composable
internal fun Spotlight(tutor: Tutor, reduce: Boolean) {
    val palette = LocalAppearance.current

    val tour = tutor.tour ?: return
    val step = tour.steps[tutor.index]
    LaunchedEffect(step, tutor.bounds.isEmpty) {
        if (tutor.bounds.isEmpty) {
            delay(3000)
            if (tutor.bounds.isEmpty) tutor.dismiss()
        }
    }
    if (tutor.bounds.isEmpty) return
    BackHandler { tutor.dismiss("skip") }
    var origin by remember { mutableStateOf(Offset.Zero) }
    var shown by remember(step) { mutableStateOf(false) }
    LaunchedEffect(step) { shown = true }
    val opacity by animateFloatAsState(if (shown || reduce) 1f else 0f, tween(if (reduce) 0 else 200), label = "guide")
    BoxWithConstraints(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing.union(WindowInsets.ime))
        .onGloballyPositioned { origin = it.positionInWindow() }.alpha(opacity)) {
        val rect = tutor.bounds.translate(-origin)
        val above = with(LocalDensity.current) { rect.top.toDp() }
        val below = maxHeight - with(LocalDensity.current) { rect.bottom.toDp() }
        Canvas(Modifier.fillMaxSize()) {
            val hole = Path().apply { addRoundRect(RoundRect(rect.inflate(2.dp.toPx()), CornerRadius(16.dp.toPx()))) }
            clipPath(hole, ClipOp.Difference) { drawRect(Color.Black.copy(alpha = .63f)) }
            drawPath(hole, palette.Accent, style = Stroke(2.dp.toPx()))
        }
        val upper = above > below
        val room = (maxOf(above, below) - 20.dp).coerceAtLeast(112.dp).coerceAtMost(maxHeight)
        val offset = if (upper) (maxHeight - above + 10.dp) else (maxHeight - below + 10.dp)
        val gap = offset.coerceIn(0.dp, maxHeight - room)
        Surface(Modifier.align(if (upper) Alignment.BottomCenter else Alignment.TopCenter)
            .padding(horizontal = 12.dp).padding(top = if (upper) 0.dp else gap, bottom = if (upper) gap else 0.dp)
            .widthIn(max = 386.dp).fillMaxWidth().heightIn(max = room),
            shape = RoundedCornerShape(22.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 14.dp, vertical = 8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (tutor.index == 0) Image(painterResource(R.drawable.kadan_pose_waving), null, Modifier.padding(end = 8.dp).size(40.dp), colorFilter = if (palette.mono) com.azerostudio.kadan.ui.theme.silverFilter else null)
                    Text(step.title, Modifier.weight(1f).semantics { liveRegion = LiveRegionMode.Polite },
                        fontFamily = KadanFonts.Fredoka, fontSize = 21.sp)
                    Text("${tutor.index + 1} / ${tour.steps.size}")
                }
                Text(step.text, style = MaterialTheme.typography.bodyMedium)
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    if (tutor.index > 0) TextButton({ tutor.move(-1) }, Modifier.weight(1f), contentPadding = PaddingValues(0.dp)) { Text("Kembali") }
                    TextButton({ tutor.dismiss("skip") }, Modifier.weight(1f), contentPadding = PaddingValues(0.dp)) { Text("Lewati") }
                    Button({ tutor.move(1) }, Modifier.weight(1f), contentPadding = PaddingValues(2.dp)) {
                        Text(if (tutor.index == tour.steps.lastIndex) "Selesai" else "Lanjut")
                    }
                }
            }
        }
    }
}
