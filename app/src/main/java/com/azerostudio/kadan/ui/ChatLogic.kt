package com.azerostudio.kadan.ui

import com.azerostudio.kadan.data.Category
import com.azerostudio.kadan.data.Task
import java.time.LocalDate
import java.time.LocalDateTime

/*
 * Mode chat mini-AI lokal (v2.2.0): ngobrol bahasa Indonesia santai
 * buat bikin pengingat, tanpa API AI/cloud. Otaknya deterministik:
 * TaskTextParser membaca kalimat, file ini memegang draft aktif +
 * koreksi multi-turn ("ganti alarm", "majukan 30 menit", "bukan
 * hari ini, besok", "jam 9 aja") dan pertanyaan tugas ("besok gue
 * ada tugas apa?").
 *
 * Aturan keras:
 * - Draft BELUM disimpan sebelum user konfirmasi (tombol Simpan /
 *   ketik "simpan"). Engine ini tidak menyentuh database sama
 *   sekali; UI yang menyimpan lewat KadanViewModel.saveTask.
 * - Ambigu tidak ditebak: "nanti malem" tanpa jam -> tanya jam
 *   berapa. Parser memang punya jam default bagian hari (19.00),
 *   tapi mode chat sengaja tidak memakainya diam-diam.
 * - Validator lokal yang mutusin final: jam yang sudah lewat hari
 *   ini digeser ke besok dan itu ditulis terang di konfirmasi.
 *
 * Murni Kotlin + java.time supaya bisa diuji unit test.
 */

internal data class ChatDraft(
    val title: String,
    val dueDateEpochDay: Long,
    val dueTimeMinutes: Int,
    val reminderMode: Int = Task.REMINDER_NOTIFIKASI,
    val categoryLabel: String = Category.LAINNYA.label,
    val priority: Int = Task.PRIORITY_SEDANG,
    val recurrence: String = Task.RECURRENCE_NONE,
    val reminderOffsetMinutes: Int = 0
) {
    fun dateTime(): LocalDateTime = LocalDate.ofEpochDay(dueDateEpochDay)
        .atTime(dueTimeMinutes / 60, dueTimeMinutes % 60)
}

internal sealed interface ChatOutcome {
    /** Draft siap dikonfirmasi; tampilkan kartu + Simpan/Ubah/Batal. */
    data class Confirm(val draft: ChatDraft, val note: String? = null) : ChatOutcome

    /** Info kurang/ambigu: tanya, jangan nebak. */
    data class Ask(val text: String) : ChatOutcome

    /** Jawaban pertanyaan tugas / info biasa. */
    data class Answer(val text: String) : ChatOutcome

    /** Draft dibatalkan. */
    data class Cancelled(val text: String) : ChatOutcome

    /** User bilang simpan lewat teks; UI menyimpan draft ini. */
    data class Save(val draft: ChatDraft) : ChatOutcome
}

internal class ChatEngine(
    private val customCategoryLabels: List<String> = emptyList()
) {
    var draft: ChatDraft? = null
        private set

    // Draft setengah jadi yang lagi ditanya jamnya (ambigu).
    private var pending: PendingDraft? = null

    private data class PendingDraft(
        val title: String,
        val dueDateEpochDay: Long?,
        val dayPart: String?,
        val reminderMode: Int,
        val categoryLabel: String,
        val priority: Int,
        val recurrence: String,
        val reminderOffsetMinutes: Int,
        // "besok jam 8" tanpa pagi/malam: jam 1-11 yang belum jelas
        // 08.00 atau 20.00 — ditanya dulu, tidak ditebak (v3.2.1).
        val ambiguousHour: Int? = null,
        val ambiguousMinute: Int = 0
    )

    fun cancel() {
        draft = null
        pending = null
    }

    /** Dipanggil UI sesudah tombol Simpan: ambil draft + bersihkan. */
    fun takeDraftForSave(): ChatDraft? {
        val current = draft
        draft = null
        pending = null
        return current
    }

    fun handle(input: String, now: LocalDateTime, tasks: List<Task>): ChatOutcome {
        val text = input.trim()
        if (text.isEmpty()) return ChatOutcome.Ask("Ketik dulu ya — mis. \"ingetin gw jam 8 malem update muse\".")
        val lower = text.lowercase().replace(Regex("""\bmalem\b"""), "malam")
        val today = now.toLocalDate()

        // Sapaan + obrolan ringan: dijawab kontekstual dari data
        // lokal, jujur rule-based (bukan LLM). Draft tidak disentuh.
        smallTalk(lower, now, tasks)?.let { return ChatOutcome.Answer(it) }

        // Pertanyaan tugas selalu dijawab dari data, draft tidak disentuh.
        queryAnswer(lower, today, tasks)?.let { return ChatOutcome.Answer(it) }

        // Lagi ditanya jam (ambigu) -> jawaban jam melengkapi draft.
        pending?.let { return completePending(it, text, lower, now) }

        draft?.let { active ->
            correction(active, text, lower, now)?.let { return it }
            // Bukan koreksi: kalau kalimatnya perintah pengingat baru,
            // draft lama diganti; selain itu ingatkan draft masih aktif.
            if (!looksLikeNewReminder(lower)) {
                return ChatOutcome.Confirm(
                    active,
                    "Draft ini masih aktif. Ketik koreksinya (\"ganti alarm\", " +
                        "\"majukan 30 menit\", \"besok aja\"), \"simpan\", atau \"batal\"."
                )
            }
        }
        return newReminder(text, lower, now)
    }

    private fun smallTalk(lower: String, now: LocalDateTime, tasks: List<Task>): String? {
        val today = now.toLocalDate()
        val openToday = tasks.count { !it.isDone && it.dueDate == today.toEpochDay() }
        val greeting = when (now.hour) {
            in 4..10 -> "pagi"
            in 11..14 -> "siang"
            in 15..18 -> "sore"
            else -> "malam"
        }
        return when {
            Regex("""^(halo|hai|hei|hey|hello|p|ping|assalamualaikum)\b""")
                .containsMatchIn(lower) && lower.length <= 24 ->
                "Halo, selamat $greeting! " + if (openToday > 0) {
                    "Hari ini masih ada $openToday tugas belum selesai. " +
                        "Mau aku ingetin sesuatu? Ketik mis. \"ingetin gw jam 8 malem belajar\"."
                } else {
                    "Hari ini belum ada tugas yang belum selesai. " +
                        "Mau bikin pengingat? Ketik mis. \"besok jam 7 pagi bawa buku\"."
                }
            Regex("""\b(makasih|terima kasih|thanks|thank you)\b""").containsMatchIn(lower) &&
                lower.length <= 32 ->
                "Sama-sama! Kalau ada yang perlu diingetin lagi, ketik aja."
            Regex("""\b(siapa kamu|kamu siapa|kamu ai|ini ai|pakai ai|pake ai)\b""")
                .containsMatchIn(lower) ->
                "Aku Mode Chat Kadan: asisten lokal rule-based, offline, " +
                    "tanpa cloud dan tanpa LLM. Aku membaca kalimatmu dengan " +
                    "aturan bahasa Indonesia, lalu menampilkan draft buat " +
                    "kamu konfirmasi sebelum disimpan."
            Regex("""^(oke|ok|sip|mantap|gas|siap)[.!]?$""").containsMatchIn(lower) &&
                draft == null && pending == null ->
                "Siap. Ketik pengingatnya, mis. \"ingetin gw 30 menit lagi minum obat\"."
            else -> null
        }
    }

    // --- Pertanyaan tugas ---

    private fun queryAnswer(lower: String, today: LocalDate, tasks: List<Task>): String? {
        val asksTasks = Regex(
            """\b(ada|punya)\b.*\b(tugas|jadwal|pengingat|reminder|apa)\b""" +
                """|\b(tugas|jadwal|pengingat)\s+(apa|hari ini|besok|lusa)\b""" +
                """|\bh(?:ari ini|besok|lusa)\b.*\bada apa\b"""
        ).containsMatchIn(lower) &&
            (lower.contains("?") || lower.contains("apa") || lower.contains("ada"))
        // Kalimat perintah ("ingetin gw ada tugas besok jam 7") bukan pertanyaan.
        if (!asksTasks || looksLikeNewReminder(lower)) return null
        val (date, label) = when {
            lower.contains("lusa") -> today.plusDays(2) to "Lusa"
            lower.contains("besok") -> today.plusDays(1) to "Besok"
            else -> today to "Hari ini"
        }
        val dayTasks = tasks
            .filter { !it.isDone && it.dueDate == date.toEpochDay() }
            .sortedWith(compareBy({ it.dueTimeMinutes ?: Int.MAX_VALUE }, { it.title.lowercase() }))
        val dateLabel = formatDate(date, today)
        if (dayTasks.isEmpty()) {
            return "$label ($dateLabel) belum ada tugas yang belum selesai. " +
                "Mau aku bikinin pengingat? Ketik aja mis. \"ingetin gw jam 8 malem belajar\"."
        }
        val lines = dayTasks.joinToString("\n") { task ->
            val time = task.dueTimeMinutes?.let { "jam ${formatTime(it)} WIB" } ?: "tanpa jam"
            val mode = when (task.reminderMode) {
                Task.REMINDER_ALARM -> "alarm"
                Task.REMINDER_TEKS -> "mode teks"
                else -> "notif"
            }
            "• ${task.title} — $time ($mode)"
        }
        return "$label ($dateLabel) ada ${dayTasks.size} tugas:\n$lines"
    }

    private fun looksLikeNewReminder(lower: String): Boolean =
        Regex("""\b(ingetin|ingatkan|reminder|remind|catetin|buatin|bikin|tambahin|jadwalin)\b""")
            .containsMatchIn(lower)

    // --- Pengingat baru ---

    private fun newReminder(text: String, lower: String, now: LocalDateTime): ChatOutcome {
        val today = now.toLocalDate()
        val parsed = TaskTextParser.parse(text, today, customCategoryLabels, now)
        if (parsed.title.isBlank()) {
            return ChatOutcome.Ask(
                "Mau diingetin apa? Ketik mis. \"ingetin gw nanti jam 8 malem update muse, notif aja\"."
            )
        }
        val explicitClock = hasExplicitClock(lower)
        if (!explicitClock) {
            // Ambigu: bagian hari / tanggal disebut tapi jam tidak,
            // atau tidak ada petunjuk waktu sama sekali. Tanya.
            val dayPart = DAY_PART_REGEX.find(lower)?.groupValues?.get(1)
            pending = PendingDraft(
                title = parsed.title,
                dueDateEpochDay = parsed.dueDateEpochDay,
                dayPart = dayPart,
                reminderMode = parsed.reminderMode ?: Task.REMINDER_NOTIFIKASI,
                categoryLabel = parsed.categoryLabel ?: Category.LAINNYA.label,
                priority = parsed.priority ?: Task.PRIORITY_SEDANG,
                recurrence = parsed.recurrence ?: Task.RECURRENCE_NONE,
                reminderOffsetMinutes = parsed.reminderOffsetMinutes ?: 0
            )
            val whenLabel = when {
                parsed.dueDateEpochDay == today.plusDays(1).toEpochDay() -> "besok"
                parsed.dueDateEpochDay == today.plusDays(2).toEpochDay() -> "lusa"
                dayPart != null -> "nanti $dayPart"
                parsed.dueDateEpochDay == today.toEpochDay() -> "hari ini"
                else -> null
            }
            return ChatOutcome.Ask(
                if (whenLabel != null) {
                    "Siap, \"${parsed.title}\" $whenLabel. Jam berapa? " +
                        "Ketik mis. \"jam 8 malem\" atau \"20.00\"."
                } else {
                    "Siap, \"${parsed.title}\". Kapan? Ketik mis. " +
                        "\"besok jam 7 pagi\" atau \"30 menit lagi\"."
                }
            )
        }
        val time = parsed.dueTimeMinutes
            ?: return ChatOutcome.Ask("Jamnya belum kebaca. Ketik mis. \"jam 8 malem\" atau \"20.00\".")
        // "besok jam 8" tanpa pagi/malam itu ambigu (08.00 vs 20.00):
        // tanya dulu, jangan diam-diam memilih pagi (v3.2.1).
        ambiguousClock(lower)?.let { (hour, minute) ->
            pending = PendingDraft(
                title = parsed.title,
                dueDateEpochDay = parsed.dueDateEpochDay,
                dayPart = null,
                reminderMode = parsed.reminderMode ?: Task.REMINDER_NOTIFIKASI,
                categoryLabel = parsed.categoryLabel ?: Category.LAINNYA.label,
                priority = parsed.priority ?: Task.PRIORITY_SEDANG,
                recurrence = parsed.recurrence ?: Task.RECURRENCE_NONE,
                reminderOffsetMinutes = parsed.reminderOffsetMinutes ?: 0,
                ambiguousHour = hour,
                ambiguousMinute = minute
            )
            val dayLabel = when (parsed.dueDateEpochDay) {
                today.plusDays(1).toEpochDay() -> "besok"
                today.plusDays(2).toEpochDay() -> "lusa"
                today.toEpochDay() -> "hari ini"
                else -> null
            }
            return ChatOutcome.Ask(
                "Siap, \"${parsed.title}\"${dayLabel?.let { " $it" } ?: ""} jam $hour" +
                    (if (minute > 0) ".%02d".format(minute) else "") +
                    " - pagi atau malam? Ketik \"pagi\" atau \"malam\"."
            )
        }
        val date = parsed.dueDateEpochDay?.let { LocalDate.ofEpochDay(it) } ?: today
        val candidate = ChatDraft(
            title = parsed.title,
            dueDateEpochDay = date.toEpochDay(),
            dueTimeMinutes = time,
            reminderMode = parsed.reminderMode ?: Task.REMINDER_NOTIFIKASI,
            categoryLabel = parsed.categoryLabel ?: Category.LAINNYA.label,
            priority = parsed.priority ?: Task.PRIORITY_SEDANG,
            recurrence = parsed.recurrence ?: Task.RECURRENCE_NONE,
            reminderOffsetMinutes = parsed.reminderOffsetMinutes ?: 0
        )
        val (validated, note) = validate(candidate, now)
        draft = validated
        return ChatOutcome.Confirm(validated, note)
    }

    private fun completePending(
        pendingDraft: PendingDraft,
        text: String,
        lower: String,
        now: LocalDateTime
    ): ChatOutcome {
        if (Regex("""^\s*(batal|cancel|nggak jadi|gak jadi|ga jadi)\b""").containsMatchIn(lower)) {
            pending = null
            return ChatOutcome.Cancelled("Oke, dibatalin. Belum ada yang disimpan.")
        }
        val today = now.toLocalDate()
        // Jawaban klarifikasi pagi/malam: "pagi" / "malam" / "sore" /
        // "siang" saja sudah cukup; jam penuh juga diterima di bawah.
        pendingDraft.ambiguousHour?.let { hour ->
            val part = DAY_PART_REGEX.find(lower)?.groupValues?.get(1)
            if (part != null && !hasExplicitClock(lower)) {
                val resolvedHour = if (part == "pagi") hour else hour + 12
                val date = pendingDraft.dueDateEpochDay
                    ?.let { LocalDate.ofEpochDay(it) } ?: today
                val candidate = ChatDraft(
                    title = pendingDraft.title,
                    dueDateEpochDay = date.toEpochDay(),
                    dueTimeMinutes = resolvedHour * 60 + pendingDraft.ambiguousMinute,
                    reminderMode = pendingDraft.reminderMode,
                    categoryLabel = pendingDraft.categoryLabel,
                    priority = pendingDraft.priority,
                    recurrence = pendingDraft.recurrence,
                    reminderOffsetMinutes = pendingDraft.reminderOffsetMinutes
                )
                pending = null
                val (validated, note) = validate(candidate, now)
                draft = validated
                return ChatOutcome.Confirm(validated, note)
            }
        }
        // Jawaban boleh "jam 8", "8 malem", "20.00", "besok jam 7 pagi",
        // "30 menit lagi". Bagian hari dari pertanyaan ("nanti malem")
        // dipakai kalau jawaban jamnya polos ("jam 8" -> 20.00).
        val probe = if (pendingDraft.dayPart != null &&
            !Regex("""\b(pagi|siang|sore|malam)\b""").containsMatchIn(lower)
        ) {
            "$text ${pendingDraft.dayPart}"
        } else {
            text
        }
        // Jawaban "jam 8" polos (pending tanpa jam ambigu) juga
        // diklarifikasi pagi/malam, bukan diam-diam 08.00.
        if (pendingDraft.ambiguousHour == null && pendingDraft.dayPart == null) {
            ambiguousClock(lower)?.let { (hour, minute) ->
                pending = pendingDraft.copy(
                    ambiguousHour = hour, ambiguousMinute = minute,
                    dueDateEpochDay = TaskTextParser.parse(
                        probe, today, customCategoryLabels, now
                    ).dueDateEpochDay ?: pendingDraft.dueDateEpochDay
                )
                return ChatOutcome.Ask(
                    "Jam $hour" + (if (minute > 0) ".%02d".format(minute) else "") +
                        " pagi atau malam? Ketik \"pagi\" atau \"malam\"."
                )
            }
        }
        val parsed = TaskTextParser.parse(probe, today, customCategoryLabels, now)
        val time = parsed.dueTimeMinutes
        if (time == null || !hasExplicitClock(lower)) {
            return ChatOutcome.Ask(
                "Jamnya belum kebaca. Ketik mis. \"jam 8 malem\", \"20.00\", atau \"30 menit lagi\". " +
                    "Atau ketik \"batal\"."
            )
        }
        val date = parsed.dueDateEpochDay?.let { LocalDate.ofEpochDay(it) }
            ?: pendingDraft.dueDateEpochDay?.let { LocalDate.ofEpochDay(it) }
            ?: today
        val candidate = ChatDraft(
            title = pendingDraft.title,
            dueDateEpochDay = date.toEpochDay(),
            dueTimeMinutes = time,
            reminderMode = parsed.reminderMode ?: pendingDraft.reminderMode,
            categoryLabel = pendingDraft.categoryLabel,
            priority = pendingDraft.priority,
            recurrence = pendingDraft.recurrence,
            reminderOffsetMinutes = pendingDraft.reminderOffsetMinutes
        )
        pending = null
        val (validated, note) = validate(candidate, now)
        draft = validated
        return ChatOutcome.Confirm(validated, note)
    }

    /**
     * Jam 1-11 disebut tanpa pagi/siang/sore/malam dan tanpa format
     * 24 jam (20.00) -> ambigu. Relatif ("30 menit lagi") dan jam
     * 12/13-23 tidak ambigu. Return (jam, menit) atau null.
     */
    private fun ambiguousClock(lower: String): Pair<Int, Int>? {
        if (DAY_PART_REGEX.containsMatchIn(lower)) return null
        // "setengah delapan" = 07.30 atau 19.30, sama ambigu.
        Regex(
            """\bsetengah\s+(\d{1,2}|satu|dua|tiga|empat|lima|enam|tujuh|delapan|sembilan|sepuluh|sebelas)\b"""
        ).find(lower)?.let { half ->
            val named = half.groupValues[1].toIntOrNull()
                ?: WORD_HOURS[half.groupValues[1]] ?: return null
            if (named in 2..12) return (named - 1).coerceAtLeast(1) to 30
            return null
        }
        // Format 24 jam polos ("20.00") tidak ambigu; "jam 8.30" tetap
        // ambigu karena awalan jam + angka 1-11 (ditangani regex bawah).
        if (Regex("""(?<!jam )(?<!pukul )\b\d{1,2}[:.]\d{2}\b""")
                .containsMatchIn(lower) &&
            !Regex("""\b(?:jam|pukul)\s+\d""").containsMatchIn(lower)
        ) return null
        if (Regex("""\b(?:menit|jam)\s+lagi\b|\bdalam\s+\d""").containsMatchIn(lower)) {
            return null
        }
        val match = Regex(
            """\b(?:jam|pukul)\s+(\d{1,2})(?:[.:](\d{2}))?\b""" +
                """|\b(?:jam|pukul)\s+(satu|dua|tiga|empat|lima|enam|tujuh|delapan|sembilan|sepuluh|sebelas)\b"""
        ).find(lower) ?: return null
        val hour = match.groupValues[1].toIntOrNull()
            ?: WORD_HOURS[match.groupValues[3]] ?: return null
        if (hour !in 1..11) return null
        return hour to (match.groupValues[2].toIntOrNull() ?: 0)
    }

    /** Jam eksplisit disebut user (bukan jam default bagian hari parser). */
    private fun hasExplicitClock(lower: String): Boolean =
        Regex(
            """\b(?:jam|pukul)\s+(?:\d{1,2}|satu|dua|tiga|empat|lima|enam|tujuh|delapan|sembilan|sepuluh|sebelas)""" +
                """|\b\d{1,2}[:.]\d{2}\b""" +
                """|\b\d{1,2}\s+(?:pagi|siang|sore|malam)\b""" +
                """|\bsetengah\s+(?:\d{1,2}|satu|dua|tiga|empat|lima|enam|tujuh|delapan|sembilan|sepuluh|sebelas)\b""" +
                """|\b(?:\d{1,3}\s+menit|setengah\s+jam|sejam|\d{1,2}\s+jam)\s+lagi\b""" +
                """|\bdalam\s+\d{1,3}\s+(?:menit|jam)\b"""
        ).containsMatchIn(lower)

    /** Validator final: waktu lewat hari ini -> geser besok, terang-terangan. */
    private fun validate(candidate: ChatDraft, now: LocalDateTime): Pair<ChatDraft, String?> {
        if (candidate.dateTime().isAfter(now)) return candidate to null
        val shifted = candidate.copy(
            dueDateEpochDay = LocalDate.ofEpochDay(candidate.dueDateEpochDay)
                .plusDays(1).toEpochDay()
        )
        // Kalau sesudah digeser masih lewat (tanggalnya memang lampau),
        // taruh besok dari hari ini di jam yang sama.
        val fixed = if (shifted.dateTime().isAfter(now)) {
            shifted
        } else {
            candidate.copy(dueDateEpochDay = now.toLocalDate().plusDays(1).toEpochDay())
        }
        return fixed to "Jam ${formatTime(candidate.dueTimeMinutes)} sudah lewat, " +
            "jadi digeser ke ${formatDate(LocalDate.ofEpochDay(fixed.dueDateEpochDay), now.toLocalDate())}."
    }

    // --- Koreksi draft aktif ---

    private fun correction(
        active: ChatDraft,
        text: String,
        lower: String,
        now: LocalDateTime
    ): ChatOutcome? {
        val today = now.toLocalDate()

        if (Regex("""^\s*(simpan|save|gas|oke|ok|ya|iya|sip|setuju)\s*[.!]?\s*$""")
            .containsMatchIn(lower)
        ) {
            val saved = takeDraftForSave() ?: active
            return ChatOutcome.Save(saved)
        }
        if (Regex("""^\s*(batal|cancel|nggak jadi|gak jadi|ga jadi|hapus draft)\b""")
            .containsMatchIn(lower)
        ) {
            cancel()
            return ChatOutcome.Cancelled("Oke, draft dibatalin. Belum ada yang disimpan.")
        }

        // Majukan/mundurkan: "majukan 30 menit", "mundurin 1 jam",
        // "geser maju 15 menit". Majukan = lebih awal.
        val shift = Regex(
            """\b(majukan|majuin|dimajukan|mundurkan|mundurin|dimundurkan|geser\s+maju|geser\s+mundur)\s+(?:(\d{1,3})\s*(menit|jam)|setengah\s+jam|sejam)\b"""
        ).find(lower)
        if (shift != null) {
            val amount = when {
                shift.value.contains("setengah") -> 30L
                shift.value.contains("sejam") -> 60L
                else -> shift.groupValues[2].toLong() *
                    if (shift.groupValues[3] == "jam") 60 else 1
            }
            val earlier = shift.groupValues[1].contains("maju")
            val moved = active.dateTime().plusMinutes(if (earlier) -amount else amount)
            val updated = active.copy(
                dueDateEpochDay = moved.toLocalDate().toEpochDay(),
                dueTimeMinutes = moved.hour * 60 + moved.minute
            )
            draft = updated
            val warn = if (moved.isAfter(now)) null else
                "Catatan: jam barunya sudah lewat — pengingatnya tidak akan bunyi kalau disimpan begini."
            return ChatOutcome.Confirm(updated, warn)
        }

        // Ganti mode: "ganti alarm", "jadi notif aja", "mode teks".
        val mode = when {
            Regex("""\b(tanpa alarm|ganti (?:ke )?notif|jadi notif|notif(?:ikasi)? aja)\b""")
                .containsMatchIn(lower) -> Task.REMINDER_NOTIFIKASI
            Regex("""\b(mode|layar) teks\b""").containsMatchIn(lower) -> Task.REMINDER_TEKS
            Regex("""\b(ganti (?:ke )?alarm|jadi alarm|pakai alarm|pake alarm|alarm aja)\b""")
                .containsMatchIn(lower) -> Task.REMINDER_ALARM
            else -> null
        }
        if (mode != null && lower.length <= 40) {
            val updated = active.copy(reminderMode = mode)
            draft = updated
            return ChatOutcome.Confirm(updated)
        }

        // Ganti judul: "judulnya Update Muse", "ganti judul jadi X".
        val titleMatch = Regex("""\b(?:ganti judul(?:nya)?(?:\s+jadi)?|judulnya)\s+(.+)$""")
            .find(text.trim())
        if (titleMatch != null) {
            val newTitle = titleMatch.groupValues[1].trim().trim('.', ',')
                .replaceFirstChar { it.uppercaseChar() }
            if (newTitle.isNotBlank()) {
                val updated = active.copy(title = newTitle)
                draft = updated
                return ChatOutcome.Confirm(updated)
            }
        }

        // Ganti hari: "bukan hari ini, besok", "besok aja", "lusa",
        // "hari ini aja". Jam draft dipertahankan.
        val dayOnly = Regex(
            """^(?:bukan\s+hari\s+ini[,\s]*)?(hari\s+ini|besok|lusa)(?:\s+(?:pagi|siang|sore|malam))?(?:\s+aja|\s+saja)?[.!]?$"""
        ).find(lower.trim())
        if (dayOnly != null) {
            val date = when (dayOnly.groupValues[1].replace(Regex("""\s+"""), " ")) {
                "besok" -> today.plusDays(1)
                "lusa" -> today.plusDays(2)
                else -> today
            }
            val updated = active.copy(dueDateEpochDay = date.toEpochDay())
            draft = updated
            val warn = if (updated.dateTime().isAfter(now)) null else
                "Catatan: jamnya sudah lewat hari ini — pengingatnya tidak akan bunyi kalau disimpan begini."
            return ChatOutcome.Confirm(updated, warn)
        }

        // Ganti jam (boleh sekalian hari): "jam 9 aja", "ganti jam 9
        // malem", "besok jam 7 pagi". Kalimat pendek yang isinya
        // waktu doang, bukan perintah baru.
        if (hasExplicitClock(lower) && lower.length <= 48 &&
            !looksLikeNewReminder(lower)
        ) {
            val parsed = TaskTextParser.parse(text, today, customCategoryLabels, now)
            var time = parsed.dueTimeMinutes
            // "jam 9 aja" atas draft jam 20.00 maksudnya 21.00:
            // jam polos tanpa pagi/malam mewarisi bagian hari draft.
            // Kalau user eksplisit bilang pagi/malam, itu yang menang.
            if (time != null && time < 12 * 60 &&
                active.dueTimeMinutes >= 12 * 60 &&
                !Regex("""\b(pagi|siang|sore|malam)\b""").containsMatchIn(lower)
            ) {
                time += 12 * 60
            }
            if (time != null) {
                val date = parsed.dueDateEpochDay?.let { LocalDate.ofEpochDay(it) }
                    ?: LocalDate.ofEpochDay(active.dueDateEpochDay)
                val updated = active.copy(
                    dueDateEpochDay = date.toEpochDay(),
                    dueTimeMinutes = time,
                    reminderMode = parsed.reminderMode ?: active.reminderMode
                )
                draft = updated
                val warn = if (updated.dateTime().isAfter(now)) null else
                    "Catatan: jam barunya sudah lewat — pengingatnya tidak akan bunyi kalau disimpan begini."
                return ChatOutcome.Confirm(updated, warn)
            }
        }

        // Prioritas: "prioritas tinggi" / "jadi prioritas rendah".
        val prio = Regex("""\bprioritas\s+(tinggi|sedang|rendah)\b""").find(lower)
        if (prio != null && lower.length <= 40) {
            val updated = active.copy(
                priority = when (prio.groupValues[1]) {
                    "tinggi" -> Task.PRIORITY_TINGGI
                    "rendah" -> Task.PRIORITY_RENDAH
                    else -> Task.PRIORITY_SEDANG
                }
            )
            draft = updated
            return ChatOutcome.Confirm(updated)
        }
        return null
    }

    companion object {
        private val DAY_PART_REGEX = Regex("""\b(pagi|siang|sore|malam)\b""")
        private val WORD_HOURS = mapOf(
            "satu" to 1, "dua" to 2, "tiga" to 3, "empat" to 4,
            "lima" to 5, "enam" to 6, "tujuh" to 7, "delapan" to 8,
            "sembilan" to 9, "sepuluh" to 10, "sebelas" to 11
        )
        private val DAY_NAMES = listOf(
            "Senin", "Selasa", "Rabu", "Kamis", "Jumat", "Sabtu", "Minggu"
        )
        private val MONTH_NAMES = listOf(
            "Jan", "Feb", "Mar", "Apr", "Mei", "Jun",
            "Jul", "Agu", "Sep", "Okt", "Nov", "Des"
        )

        fun formatTime(minutes: Int): String =
            "%02d.%02d".format(minutes / 60, minutes % 60)

        fun formatDate(date: LocalDate, today: LocalDate): String {
            val base = "${DAY_NAMES[date.dayOfWeek.value - 1]}, " +
                "${date.dayOfMonth} ${MONTH_NAMES[date.monthValue - 1]} ${date.year}"
            return when (date) {
                today -> "$base (hari ini)"
                today.plusDays(1) -> "$base (besok)"
                today.plusDays(2) -> "$base (lusa)"
                else -> base
            }
        }

        fun modeLabel(mode: Int): String = when (mode) {
            Task.REMINDER_ALARM -> "Alarm suara"
            Task.REMINDER_TEKS -> "Pengingat layar penuh"
            else -> "Notifikasi saja"
        }

        /** Teks kartu konfirmasi draft (judul, jadwal WIB, mode). */
        fun describeDraft(draft: ChatDraft, today: LocalDate): String {
            val date = LocalDate.ofEpochDay(draft.dueDateEpochDay)
            val lines = mutableListOf(
                "Judul: ${draft.title}",
                "Jadwal: ${formatDate(date, today)}, jam ${formatTime(draft.dueTimeMinutes)} WIB",
                "Pengingat: ${modeLabel(draft.reminderMode)}" +
                    if (draft.reminderOffsetMinutes > 0) {
                        " (${draft.reminderOffsetMinutes} menit sebelumnya)"
                    } else {
                        ""
                    },
                "Kategori: ${draft.categoryLabel} • Prioritas ${Task.priorityLabel(draft.priority)}"
            )
            Task.recurrenceLabel(draft.recurrence)?.let { lines += it }
            return lines.joinToString("\n")
        }
    }
}
