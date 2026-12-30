package com.azerostudio.kadan.ui

import com.azerostudio.kadan.ui.theme.LocalAppearance

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.azerostudio.kadan.ui.theme.kadanDataStore
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.azerostudio.kadan.R
import com.azerostudio.kadan.data.Task
import java.time.LocalDateTime
import com.azerostudio.kadan.ui.theme.KadanIcons

/*
 * Mode chat (v2.2.0): layar ngobrol buat bikin pengingat pakai
 * bahasa santai. Otak lokal deterministik di ChatLogic — tidak ada
 * panggilan jaringan/AI cloud. Draft hanya disimpan lewat
 * onSaveDraft (KadanViewModel.saveTask, jalur reminder existing)
 * sesudah user menekan Simpan atau mengetik "simpan".
 */

private sealed interface ChatMessage {
    data class User(val text: String) : ChatMessage
    data class Kadan(val text: String) : ChatMessage

    /** Kartu draft aktif; hanya kartu terakhir yang tombolnya hidup. */
    data class DraftCard(val draft: ChatDraft, val note: String?) : ChatMessage

    /** Konfirmasi sesudah simpan + aksi pengaturan bila izin mati. */
    data class Saved(val info: SavedReminderInfo) : ChatMessage
}

private val CHAT_HISTORY_KEY = stringPreferencesKey("chat_history_v1")

private val CHAT_EXAMPLES = listOf(
    "Ingetin gw nanti jam 8 malem update muse, notif aja",
    "Besok jam 7 pagi bawa buku, pakai alarm",
    "30 menit lagi minum obat",
    "Besok gue ada tugas apa?"
)

private val CORRECTION_CHIPS = listOf(
    "Ganti alarm", "Ganti notif", "Majukan 30 menit",
    "Mundurkan 30 menit", "Besok aja", "Batal"
)

@Composable
internal fun ChatScreen(
    tasks: List<Task>,
    customCategoryLabels: List<String>,
    notificationsGranted: Boolean = true,
    exactAlarmGranted: Boolean = true,
    onOpenNotificationSettings: () -> Unit = {},
    onOpenExactAlarmSettings: () -> Unit = {},
    onSaveDraft: (ChatDraft, (Task, Boolean) -> Unit) -> Unit,
    onBack: () -> Unit
) {
    androidx.activity.compose.BackHandler { onBack() }
    val engine = remember(customCategoryLabels) { ChatEngine(customCategoryLabels) }
    val messages = remember { mutableStateListOf<ChatMessage>() }
    var input by remember { mutableStateOf("") }
    var draftActive by remember { mutableStateOf(false) }
    var typing by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    // Riwayat percakapan lokal v3.2.1 (DataStore, teks saja).
    LaunchedEffect(Unit) {
        val raw = context.kadanDataStore.data.first()[CHAT_HISTORY_KEY].orEmpty()
        if (messages.isEmpty() && raw.isNotBlank()) {
            raw.lines().takeLast(60).forEach { line ->
                when {
                    line.startsWith("U:") -> messages += ChatMessage.User(line.drop(2))
                    line.startsWith("K:") -> messages += ChatMessage.Kadan(line.drop(2))
                }
            }
        }
    }
    fun persistHistory() {
        val lines = messages.mapNotNull { m ->
            when (m) {
                is ChatMessage.User -> "U:" + m.text.replace("\n", " ")
                is ChatMessage.Kadan -> "K:" + m.text.replace("\n", " ")
                else -> null
            }
        }.takeLast(60)
        scope.launch {
            context.kadanDataStore.edit { it[CHAT_HISTORY_KEY] = lines.joinToString("\n") }
        }
    }
    val listState = rememberLazyListState()
    val inputFocus = remember { FocusRequester() }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) listState.animateScrollToItem(messages.lastIndex)
    }

    // Jalur simpan/jadwal yang sama dengan form (saveTask); konfirmasi
    // memakai teks + dampak izin yang sama persis (SavedReminder.kt).
    fun saveDraft(draft: ChatDraft) {
        onSaveDraft(draft) { saved, exactScheduled ->
            messages += ChatMessage.Saved(
                savedReminderInfo(saved, notificationsGranted, exactAlarmGranted, exactScheduled)
            )
        }
    }

    fun pushOutcome(outcome: ChatOutcome) {
        when (outcome) {
            is ChatOutcome.Confirm -> {
                draftActive = true
                messages += ChatMessage.DraftCard(outcome.draft, outcome.note)
            }
            is ChatOutcome.Ask -> messages += ChatMessage.Kadan(outcome.text)
            is ChatOutcome.Answer -> messages += ChatMessage.Kadan(outcome.text)
            is ChatOutcome.Cancelled -> {
                draftActive = false
                messages += ChatMessage.Kadan(outcome.text)
            }
            is ChatOutcome.Save -> {
                draftActive = false
                saveDraft(outcome.draft)
            }
        }
    }

    fun send(raw: String) {
        val text = raw.trim()
        if (text.isEmpty() || typing) return
        messages += ChatMessage.User(text)
        input = ""
        typing = true
        scope.launch {
            // Indikator memproses ringan; engine lokal tetap
            // deterministik (bukan LLM, tidak berpura-pura).
            delay(350)
            pushOutcome(engine.handle(text, LocalDateTime.now(KadanViewModel.ZONE), tasks))
            typing = false
            persistHistory()
        }
    }

    Column(
        Modifier.fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .imePadding()
    ) {
        // Header
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    painterResource(KadanIcons.ArrowLeft.solid),
                    contentDescription = "Kembali",
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }
            androidx.compose.foundation.Image(androidx.compose.ui.res.painterResource(com.azerostudio.kadan.R.drawable.kadan_pose_thinking), contentDescription = "Maskot Kadan berpikir", modifier = Modifier.size(46.dp), colorFilter = if (LocalAppearance.current.mono) com.azerostudio.kadan.ui.theme.silverFilter else null)
            Column(Modifier.padding(start = 11.dp)) {
                Text(
                    "Mode chat",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    "Asisten lokal • offline, rule-based, tanpa cloud",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (messages.isEmpty()) {
            Column(
                Modifier.weight(1f).fillMaxWidth().padding(horizontal = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                androidx.compose.foundation.Image(androidx.compose.ui.res.painterResource(com.azerostudio.kadan.R.drawable.kadan_pose_thinking), contentDescription = null, modifier = Modifier.size(92.dp), colorFilter = if (LocalAppearance.current.mono) com.azerostudio.kadan.ui.theme.silverFilter else null)
                Spacer(Modifier.height(14.dp))
                Text(
                    "Ngobrol aja, aku yang catat.",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    "Ketik pengingat pakai bahasa santai. Aku tampilkan " +
                        "draft-nya dulu — belum disimpan sebelum kamu konfirmasi. " +
                        "Kalau jamnya ambigu, aku tanya, nggak nebak.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(
                    horizontal = 14.dp, vertical = 10.dp
                ),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                itemsIndexed(messages) { index, message ->
                    val isLast = index == messages.lastIndex
                    when (message) {
                        is ChatMessage.User -> ChatBubble(
                            text = message.text, fromUser = true
                        )
                        is ChatMessage.Kadan -> ChatBubble(
                            text = message.text, fromUser = false
                        )
                        is ChatMessage.Saved -> SavedBubble(
                            info = message.info,
                            onOpenNotificationSettings = onOpenNotificationSettings,
                            onOpenExactAlarmSettings = onOpenExactAlarmSettings
                        )
                        is ChatMessage.DraftCard -> DraftCardView(
                            card = message,
                            // Tombol hanya hidup di kartu draft paling
                            // akhir yang masih aktif.
                            actionsEnabled = isLast && draftActive,
                            onSave = {
                                engine.takeDraftForSave()?.let { saved ->
                                    draftActive = false
                                    saveDraft(saved)
                                }
                            },
                            onEdit = {
                                messages += ChatMessage.Kadan(
                                    "Siap, ketik koreksinya — mis. \"ganti alarm\", " +
                                        "\"majukan 30 menit\", \"bukan hari ini, besok\", " +
                                        "atau \"jam 9 aja\"."
                                )
                                inputFocus.requestFocus()
                            },
                            onCancel = { send("batal") }
                        )
                    }
                }
                if (typing) {
                    item { ChatBubble(text = "Kadan lagi mikir…", fromUser = false) }
                }
            }
        }

        // Chip contoh (kosong) / chip koreksi (draft aktif).
        val chips = if (draftActive) CORRECTION_CHIPS else CHAT_EXAMPLES
        Row(
            Modifier.fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            for (chip in chips) {
                Surface(
                    onClick = { send(chip) },
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    contentColor = MaterialTheme.colorScheme.onSurface
                ) {
                    Text(
                        chip,
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }
        }

        // Input
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                placeholder = { Text("Ingetin gw jam 8 malem…") },
                modifier = Modifier.weight(1f).focusRequester(inputFocus),
                shape = RoundedCornerShape(22.dp),
                maxLines = 3,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { send(input) })
            )
            val canSend = input.isNotBlank()
            Surface(
                onClick = { send(input) },
                shape = CircleShape,
                color = if (canSend) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = if (canSend) MaterialTheme.colorScheme.onPrimary
                else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(50.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        painterResource(KadanIcons.Send.solid),
                        contentDescription = "Kirim",
                        modifier = Modifier.size(23.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ChatBubble(text: String, fromUser: Boolean) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = if (fromUser) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 18.dp, topEnd = 18.dp,
                bottomStart = if (fromUser) 18.dp else 6.dp,
                bottomEnd = if (fromUser) 6.dp else 18.dp
            ),
            color = if (fromUser) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.surfaceContainerLow,
            contentColor = if (fromUser) MaterialTheme.colorScheme.onPrimary
            else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.widthIn(max = 320.dp)
        ) {
            Text(
                text,
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
            )
        }
    }
}

@Composable
private fun SavedBubble(
    info: SavedReminderInfo,
    onOpenNotificationSettings: () -> Unit,
    onOpenExactAlarmSettings: () -> Unit
) {
    val today = java.time.LocalDate.now(KadanViewModel.ZONE)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Start) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 18.dp, topEnd = 18.dp,
                bottomStart = 6.dp, bottomEnd = 18.dp
            ),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            contentColor = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.widthIn(max = 340.dp)
        ) {
            Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                Text(
                    (if (info.warningText() == null) "Pengingat siap: " else "Tersimpan, tapi belum siap muncul: ") +
                        info.summaryText(today),
                    style = MaterialTheme.typography.bodyLarge
                )
                info.warningText()?.let { warning ->
                    Spacer(Modifier.height(6.dp))
                    Text(
                        warning,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                if (info.needsNotificationSettings || info.needsExactAlarmSettings) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (info.needsNotificationSettings) {
                            TextButton(
                                onClick = onOpenNotificationSettings,
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) { Text("Aktifkan notifikasi") }
                        }
                        if (info.needsExactAlarmSettings) {
                            TextButton(
                                onClick = onOpenExactAlarmSettings,
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) { Text("Aktifkan alarm tepat") }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DraftCardView(
    card: ChatMessage.DraftCard,
    actionsEnabled: Boolean,
    onSave: () -> Unit,
    onEdit: () -> Unit,
    onCancel: () -> Unit
) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Start) {
        Card(
            shape = RoundedCornerShape(
                topStart = 18.dp, topEnd = 18.dp,
                bottomStart = 6.dp, bottomEnd = 18.dp
            ),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
            ),
            modifier = Modifier.widthIn(max = 340.dp)
        ) {
            Column(Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        painterResource(
                            if (card.draft.reminderMode == Task.REMINDER_ALARM) {
                                KadanIcons.Bell.solid
                            } else {
                                KadanIcons.Bell.solid
                            }
                        ),
                        contentDescription = null,
                        modifier = Modifier.size(19.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        "Draft pengingat — cek dulu ya",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(start = 7.dp)
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    ChatEngine.describeDraft(
                        card.draft,
                        LocalDateTime.now(KadanViewModel.ZONE).toLocalDate()
                    ),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (card.note != null) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        card.note,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (actionsEnabled) {
                    Spacer(Modifier.height(12.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = onSave,
                            modifier = Modifier.heightIn(min = 44.dp)
                        ) {
                            Icon(
                                painterResource(KadanIcons.Check.solid),
                                contentDescription = null,
                                modifier = Modifier.size(17.dp)
                            )
                            Text("Simpan", Modifier.padding(start = 6.dp))
                        }
                        OutlinedButton(
                            onClick = onEdit,
                            modifier = Modifier.heightIn(min = 44.dp)
                        ) {
                            Icon(
                                painterResource(KadanIcons.Edit.solid),
                                contentDescription = null,
                                modifier = Modifier.size(17.dp)
                            )
                            Text("Ubah", Modifier.padding(start = 6.dp))
                        }
                        TextButton(
                            onClick = onCancel,
                            modifier = Modifier.heightIn(min = 44.dp)
                        ) { Text("Batal") }
                    }
                }
            }
        }
    }
}
