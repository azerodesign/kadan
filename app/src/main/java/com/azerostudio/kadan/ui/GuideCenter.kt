package com.azerostudio.kadan.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import com.azerostudio.kadan.data.Task
import com.azerostudio.kadan.ui.theme.*

@Composable
internal fun GuideCenter(tutor: Tutor, onBack: () -> Unit, replay: () -> Unit, start: (Tour) -> Unit) {
    BackHandler(onBack = onBack)
    var confirm by remember { mutableStateOf(false) }
    var reset by remember { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme
    Column(Modifier.fillMaxSize().background(colors.background).safeDrawingPadding().padding(horizontal = 16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onBack) { Text("Kembali") }
            Text("Panduan Kadan", color = colors.onBackground, fontFamily = KadanFonts.Fredoka, fontSize = 23.sp)
        }
        Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(replay, Modifier.fillMaxWidth()) { Text("Ulangi Onboarding") }
            Text("Coba enam langkah awal tanpa menyimpan perubahan preferensi.", color = colors.onSurfaceVariant)
            Tour.entries.groupBy { it.category }.forEach { (category, tours) ->
                Text(category, color = colors.onBackground, fontFamily = KadanFonts.Fredoka, fontSize = 21.sp)
                tours.forEach { tour ->
                    val hint = tour.steps.first()
                    Surface(shape = RoundedCornerShape(20.dp), color = colors.surfaceContainerLow) {
                        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(painterResource(tour.icon), null, Modifier.size(22.dp), tint = colors.primary)
                                Text(hint.title, fontWeight = FontWeight.Bold)
                            }
                            Text(hint.text, style = MaterialTheme.typography.bodyMedium)
                            Surface(shape = RoundedCornerShape(12.dp), color = colors.surfaceContainerHigh) {
                                Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(painterResource(tour.icon), null, Modifier.size(18.dp), tint = colors.primary)
                                    Text("  →  " + tour.steps.last().title, style = MaterialTheme.typography.labelLarge)
                                }
                            }
                            Button({ start(tour) }, Modifier.align(Alignment.End)) {
                                Text(if (!reset && tutor.prefs.contains(tour.name)) "Ulangi Tutorial" else "Mulai tutorial")
                            }
                        }
                    }
                }
            }
            OutlinedButton({ confirm = true }, Modifier.fillMaxWidth()) { Text("Reset Progress Tutorial") }
            if (reset) Text("Progres panduan direset.", color = colors.onBackground)
            Spacer(Modifier.height(12.dp))
        }
    }
    if (confirm) AlertDialog(onDismissRequest = { confirm = false },
        title = { Text("Ulangi semua panduan?") },
        text = { Text("Hanya status tutorial yang dihapus. Data, checklist, dan pengaturan tetap tersimpan.") },
        confirmButton = { TextButton({
            tutor.prefs.edit().clear().apply()
            reset = true
            confirm = false
        }) { Text("Reset") } },
        dismissButton = { TextButton({ confirm = false }) { Text("Batal") } })
}

internal val firstActions = listOf("Buat tugas pertama", "Atur pengingat pertama",
    "Selesaikan tugas pertama", "Mulai sesi fokus pertama", "Buat Knote pertama")

internal fun firstActionBits(tasks: List<Task>, hasNote: Boolean, history: Boolean, focus: Boolean): Int {
    val done = history || tasks.any { it.isDone || it.completedAt > 0 }
    return (if (done || tasks.isNotEmpty()) 1 else 0) or
        (if (tasks.any { it.dueTimeMinutes != null }) 2 else 0) or
        (if (done) 4 else 0) or (if (focus) 8 else 0) or (if (hasNote) 16 else 0)
}

@Composable
internal fun rememberFirstActions(tasks: List<Task>, hasNote: Boolean, realSession: Boolean): Int {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("kadan_first_actions", 0) }
    val focus = remember { context.getSharedPreferences("kadan_focus", 0) }
    var recorded by remember { mutableIntStateOf(prefs.getInt("done", 0)) }
    if (recorded == 31) return recorded
    val streak by remember { StreakPreferences.flow(context) }.collectAsState(initial = StreakPrefs())
    val bits = remember(tasks, hasNote, realSession, streak) {
        firstActionBits(tasks, hasNote, streak.ledgerDays.isNotEmpty() || streak.best > 0,
            realSession || focus.contains("blocked_attempts"))
    }
    LaunchedEffect(bits) {
        if ((bits or recorded) != recorded) {
            recorded = bits or recorded
            prefs.edit().putInt("done", recorded).apply()
        }
    }
    return recorded or bits
}

@Composable
internal fun FirstSteps(bits: Int, go: (Int) -> Unit) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("kadan_first_actions", 0) }
    var hidden by remember { mutableStateOf(prefs.getBoolean("hidden", false)) }
    var expanded by rememberSaveable { mutableStateOf(false) }
    if (hidden || bits == 31) return
    val count = bits.countOneBits()
    Surface(Modifier.fillMaxWidth().padding(top = 12.dp), shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh) {
        Column {
            Row(Modifier.fillMaxWidth().clickable { expanded = !expanded }.padding(horizontal = 14.dp)
                .heightIn(min = 52.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Langkah awal", Modifier.weight(1f), fontFamily = KadanFonts.Fredoka, fontSize = 18.sp)
                LinearProgressIndicator(progress = { count / 5f }, modifier = Modifier.width(64.dp), color = EmberTokens.Accent)
                Text("  $count/5  ")
                Icon(painterResource(KadanIcons.ChevronDown.solid), if (expanded) "Tutup" else "Buka", Modifier.size(16.dp))
            }
            if (expanded) {
                firstActions.forEachIndexed { i, title ->
                    val checked = bits and (1 shl i) != 0
                    Row(Modifier.fillMaxWidth().clickable(enabled = !checked) { go(i) }
                        .padding(horizontal = 12.dp).heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked, onCheckedChange = null)
                        Text(title, Modifier.padding(start = 10.dp))
                    }
                }
                TextButton({
                    hidden = true
                    prefs.edit().putBoolean("hidden", true).apply()
                }) { Text("Sembunyikan checklist") }
            }
        }
    }
}
