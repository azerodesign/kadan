package com.azerostudio.kadan.ui

import android.content.SharedPreferences
import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.azerostudio.kadan.R
import com.azerostudio.kadan.ui.theme.*

private val welcomePages = listOf(
    "Welcome to Kadan" to "Mulai dari satu hal kecil. Tugas, waktu fokus, dan catatanmu tetap dekat, bahkan saat offline.",
    "Organize your day" to "Lihat urutan harimu dan centang yang sudah beres. Coba ketuk tugas di bawah.",
    "Stay focused" to "Pilih satu pekerjaan. Saat fokus, kamu bisa memblokir aplikasi yang mengganggu.",
    "Capture your thoughts" to "Simpan ide di Knote. Sematkan catatan penting supaya mudah ditemukan lagi.",
    "Build your consistency" to "Selesaikan tugas setiap hari untuk menyalakan api. Coba lihat perubahannya di tiap pencapaian.",
    "Make Kadan yours" to "Pilih tujuan pertamamu dan tampilan yang nyaman. Tema dan animasi bisa diubah lagi di Pengaturan."
)

@Composable
internal fun EmberWelcome(
    setup: SharedPreferences?, theme: ThemeMode, reduceMotion: Boolean,
    onTheme: (ThemeMode) -> Unit, onMotion: (Boolean) -> Unit, onFinish: (String?) -> Unit
) {
    var step by remember { mutableIntStateOf((setup?.getInt("welcome_step", 0) ?: 0).coerceIn(0, welcomePages.lastIndex)) }
    var goal by remember { mutableStateOf(setup?.getString("welcome_goal", "Tugas") ?: "Tugas") }
    fun move(to: Int) {
        step = to.coerceIn(welcomePages.indices)
        setup?.edit()?.putInt("welcome_step", step)?.apply()
    }
    var account by remember { mutableStateOf("") }
    if(account.isNotEmpty()){
        BackHandler { account="" }
        Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).safeDrawingPadding().verticalScroll(rememberScrollState())){
            TextButton({account=""}) { Text("Kembali") }
            CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onBackground) {
                IdentityPanel(initial=account)
            }
            Button({onFinish(goal)},Modifier.padding(16.dp).fillMaxWidth()){Text("Lanjut ke Kadan")}
        }
        return
    }
    BackHandler(step > 0) { move(step - 1) }
    val compact = androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp < 700
    val colors = MaterialTheme.colorScheme
    val dark = colors.background.luminance() < .5f
    val accent = if (dark) LocalAppearance.current.Accent else LocalAppearance.current.AccentPressed
    Column(Modifier.fillMaxSize().background(colors.background).drawWithCache {
        val halo = Brush.radialGradient(
            listOf(accent.copy(alpha = if (dark) .13f else .08f), accent.copy(alpha = 0f)),
            center = Offset(size.width * .84f, size.height * .36f), radius = size.minDimension * .68f
        )
        onDrawBehind { drawRect(halo) }
    }.safeDrawingPadding().padding(horizontal = 22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.widthIn(max = 510.dp).fillMaxWidth().heightIn(min = 60.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Image(painterResource(R.drawable.kadan_logo_mark), null, Modifier.size(28.dp), colorFilter = if (LocalAppearance.current.mono) com.azerostudio.kadan.ui.theme.silverFilter else null)
            Spacer(Modifier.width(8.dp))
            Text("Kadan", fontFamily = KadanFonts.Fredoka, fontSize = 22.sp, color = colors.onBackground)
            Spacer(Modifier.weight(1f))
            TextButton(onClick = { onFinish(null) }) { Text("Lewati", color = colors.onBackground) }
        }
        Row(Modifier.widthIn(max = 510.dp).fillMaxWidth().semantics {
            contentDescription = "Langkah ${step + 1} dari 6"
        }, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            repeat(6) { i ->
                Box(Modifier.weight(1f).height(4.dp).background(
                    if (i <= step) accent else colors.onSurface.copy(alpha = .12f), CircleShape))
            }
        }
        AnimatedContent(step, modifier = Modifier.widthIn(max = 510.dp).weight(1f).fillMaxWidth(),
            transitionSpec = {
                if (reduceMotion) EnterTransition.None togetherWith ExitTransition.None
                else {
                    val sign = if (targetState > initialState) 1 else -1
                    (fadeIn(tween(230)) + slideInHorizontally(tween(260)) { sign * it / 6 }) togetherWith
                        (fadeOut(tween(140)) + slideOutHorizontally(tween(160)) { -sign * it / 8 })
                }
            }, label = "Welcome") { page ->
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(vertical = if (compact) 8.dp else 22.dp),
                verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 16.dp, Alignment.CenterVertically)) {
                Text(welcomePages[page].first, fontFamily = KadanFonts.Fredoka,
                    fontWeight = FontWeight.SemiBold, fontSize = if (compact) 30.sp else 36.sp, lineHeight = if (compact) 33.sp else 39.sp,
                    color = colors.onBackground, modifier = Modifier.semantics { heading() })
                Text(welcomePages[page].second, style = MaterialTheme.typography.bodyLarge,
                    color = colors.onSurfaceVariant)
                if (page == 5) {
                    WelcomeChoices("Mulai dengan", listOf("Tugas", "Fokus", "Knote"), goal) {
                        goal = it
                        setup?.edit()?.putString("welcome_goal", it)?.apply()
                    }
                    val names = listOf("Sistem", "Terang", "Gelap", "Monokrom")
                    WelcomeChoices("Tema", names, names[theme.ordinal]) { onTheme(ThemeMode.entries[names.indexOf(it)]) }
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("Kurangi animasi", Modifier.weight(1f), color = colors.onBackground)
                        Switch(reduceMotion, onMotion, Modifier.semantics { contentDescription = "Kurangi animasi" })
                    }
                    if(setup!=null && com.azerostudio.kadan.ecosystem.Features.accounts) {
                        Text("Profil opsional untuk Android dan web. Tugas dan Knote tetap lokal.", color=colors.onSurfaceVariant)
                        Row { TextButton({account="signup"}){Text("Buat akun")};TextButton({account="signin"}){Text("Masuk")} }
                        TextButton({onFinish(goal)}){Text("Lanjutkan tanpa akun")}
                    }
                } else WelcomeScene(page, reduceMotion)
            }
        }
        Row(Modifier.widthIn(max = 510.dp).fillMaxWidth().padding(vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            if (step > 0) IconButton({ move(step - 1) }, Modifier.size(52.dp).background(colors.surfaceContainerHigh, CircleShape)) {
                Icon(painterResource(KadanIcons.ArrowLeft.solid), "Kembali", Modifier.size(20.dp), tint = colors.onSurface)
            }
            Button(onClick = { if (step == 5) onFinish(goal) else move(step + 1) },
                modifier = Modifier.weight(1f).heightIn(min = 54.dp), shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(LocalAppearance.current.Accent, LocalAppearance.current.OnAccent)) {
                Text(if (step == 5) "Mulai pakai Kadan" else "Lanjut", fontWeight = FontWeight.ExtraBold)
                Spacer(Modifier.width(10.dp))
                Icon(painterResource(KadanIcons.ArrowRight.solid), null, Modifier.size(16.dp))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WelcomeChoices(title: String, options: List<String>, selected: String, choose: (String) -> Unit) {
    Column {
        Text(title, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            options.forEach { value ->
                val active = selected == value
                Surface(onClick = { choose(value) }, modifier = Modifier.heightIn(min = 48.dp).semantics {
                    this.selected = active
                }, shape = RoundedCornerShape(16.dp),
                    color = if (active) LocalAppearance.current.Accent else MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = if (active) LocalAppearance.current.OnAccent else MaterialTheme.colorScheme.onSurface) {
                    Box(Modifier.padding(horizontal = 13.dp), contentAlignment = Alignment.Center) {
                        Text(value, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

// Preview state is deliberately ephemeral. No repository, timer, alarm or blocker is started.
@Composable
private fun WelcomeScene(page: Int, reduce: Boolean) {
    var state by remember(page) { mutableIntStateOf(0) }
    val colors = MaterialTheme.colorScheme

    val palette = LocalAppearance.current
    val tint = if (colors.surface.luminance() < .5f) palette.AccentSoft else palette.AccentDeep
    val rise = remember(page) { Animatable(if (reduce) 1f else 0f) }
    LaunchedEffect(page, reduce) {
        if (reduce) rise.snapTo(1f) else rise.animateTo(1f, tween(440, easing = FastOutSlowInEasing))
    }
    Box(Modifier.fillMaxWidth().heightIn(min = 250.dp).graphicsLayer {
        translationY = (1f - rise.value) * 18.dp.toPx()
        alpha = .65f + .35f * rise.value
    }, contentAlignment = Alignment.Center) {
        if (page == 0) {
            Image(painterResource(R.drawable.kadan_pose_waving), "Maskot Ember", Modifier.size(210.dp), colorFilter = if (palette.mono) com.azerostudio.kadan.ui.theme.silverFilter else null)
        } else {
            Surface(Modifier.fillMaxWidth().padding(4.dp), color = colors.surfaceContainerLow,
                contentColor = colors.onSurface, shadowElevation = 5.dp, shape = RoundedCornerShape(26.dp)) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(listOf("", "CONTOH  /  HARI INI", "SIMULASI  /  FOKUS", "CONTOH  /  KNOTE", "PRATINJAU  /  STREAK")[page],
                        style = MaterialTheme.typography.labelMedium, color = tint, letterSpacing = 1.sp)
                    when (page) {
                        1 -> listOf("08.00" to "Baca satu bab", "10.30" to "Susun presentasi", "16.00" to "Jalan sore")
                            .forEachIndexed { i, (time, task) ->
                                val checked = state and (1 shl i) != 0
                                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                                    .clickable { state = state xor (1 shl i) }.heightIn(min = 48.dp),
                                    verticalAlignment = Alignment.CenterVertically) {
                                    Text(time, style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
                                    Spacer(Modifier.width(12.dp))
                                    Text(task, Modifier.weight(1f), fontWeight = FontWeight.Bold)
                                    if (checked) Icon(painterResource(KadanIcons.CircleCheck.solid),
                                        "Selesai", Modifier.size(22.dp), tint = tint)
                                    else Box(Modifier.size(22.dp).border(2.dp, colors.outline, CircleShape)
                                        .semantics { contentDescription = "Belum selesai" })
                                }
                            }
                        2 -> {
                            var seconds by remember { mutableIntStateOf(25 * 60) }
                            LaunchedEffect(state, reduce) {
                                if (state == 0) seconds = 25 * 60
                                else while (!reduce && seconds > 0) {
                                    kotlinx.coroutines.delay(1000)
                                    seconds--
                                }
                            }
                            Box(Modifier.align(Alignment.CenterHorizontally).size(146.dp), contentAlignment = Alignment.Center) {
                                Canvas(Modifier.fillMaxSize()) {
                                    drawCircle(colors.outlineVariant, style = androidx.compose.ui.graphics.drawscope.Stroke(4.dp.toPx()))
                                    drawArc(palette.Accent, -90f, rise.value * 360f * seconds / 1500f, false,
                                        style = androidx.compose.ui.graphics.drawscope.Stroke(5.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round))
                                }
                                Text("%02d:%02d".format(seconds / 60, seconds % 60), fontFamily = KadanFonts.Fredoka, fontSize = 32.sp)
                            }
                            TextButton(onClick = { state = 1 - state }) {
                                Text(if (state == 0) "Coba blokir media sosial" else "Media sosial diblokir · Buka", color = tint)
                            }
                        }
                        3 -> {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Ide akhir pekan", Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                                IconButton({ state = 1 - state }) {
                                    Icon(painterResource(KadanIcons.Pin.solid), if (state == 0) "Sematkan" else "Lepas sematan",
                                        tint = if (state == 0) colors.outline else tint, modifier = Modifier.size(20.dp))
                                }
                            }
                            Text("Cari tempat tenang untuk membaca. Bawa kopi dan buku sketsa.", fontFamily = KadanFonts.Sentient)
                            Text(if (state == 0) "Ketuk pin untuk menyematkan" else "Disematkan", color = tint)
                        }
                        4 -> {
                            val tier = StreakFlameTier.entries[state]
                            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { EmberFlame(tier, false, reduce) }
                            TextButton(onClick = { state = (state + 1) % StreakFlameTier.entries.size },
                                modifier = Modifier.align(Alignment.CenterHorizontally)) {
                                Text("${tier.label} · ${tier.minDays.coerceAtLeast(1)} hari   →", color = tint)
                            }
                        }
                    }
                }
            }
        }
    }
}
