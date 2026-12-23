package com.azerostudio.kadan.ui

import com.azerostudio.kadan.data.Category
import com.azerostudio.kadan.data.Task
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime

/*
 * Mode teks Tambah tugas (v2.0.4): satu baris bahasa Indonesia
 * natural dibaca jadi field tugas. Contoh:
 *   "PR matematika besok jam 7 malam prioritas tinggi"
 *   "Beli susu hari ini jam 16.30 kategori belanja"
 *   "Olahraga lari tiap hari jam 5 pagi"
 *   "Meeting client lusa jam 10.00 ulangi mingguan"
 *
 * Murni Kotlin + java.time (tanpa Android) supaya bisa diuji
 * sebagai logic test di luar emulator. Parser tidak pernah
 * menebak diam-diam: field yang tidak disebut eksplisit tetap
 * null, dan UI menampilkan hasil bacaan sebagai chip yang bisa
 * diubah sebelum Simpan.
 *
 * Aturan ringkas:
 * - Tanggal: hari ini / besok / lusa / nama hari (kemunculan
 *   berikutnya, ketat sesudah hari ini) / tanggal N (bulan ini,
 *   atau bulan depan kalau sudah lewat).
 * - Jam: HH:MM, HH.MM, "jam 7", "jam 7 malam/pagi/siang/sore",
 *   "pukul 19.30", idiom "setengah 8" = 07.30.
 * - Prioritas: "prioritas tinggi/sedang/rendah" (juga "prio …"),
 *   "urgent/mendesak" = Tinggi.
 * - Ulangi: "ulangi harian/mingguan/bulanan/hari kerja",
 *   "tiap/setiap hari|minggu|bulan", "tiap 2 hari", "tiap 3 hari".
 * - Kategori: eksplisit "kategori X" / "#x" (dihapus dari judul),
 *   atau kata kunci isi (beli -> Belanja, client -> Client,
 *   olahraga -> Kesehatan, hafalan -> Ibadah, …). Kata kunci isi
 *   TIDAK dihapus dari judul ("Beli susu" tetap "Beli susu").
 * - Judul = sisa teks setelah frasa tanggal/jam/prioritas/ulangi/
 *   kategori eksplisit dibuang, dibersihkan dari kata penghubung
 *   di tepi ("tolong", "ingatkan aku", "jangan lupa", …).
 */
internal data class ParsedTaskText(
    val title: String,
    /** Epoch day, atau null kalau tanggal tidak disebut. */
    val dueDateEpochDay: Long? = null,
    /** Menit sejak tengah malam, atau null kalau jam tidak disebut. */
    val dueTimeMinutes: Int? = null,
    /** Task.PRIORITY_*, atau null kalau tidak disebut. */
    val priority: Int? = null,
    /** Label kategori (bawaan/custom), atau null. */
    val categoryLabel: String? = null,
    /** Task.RECURRENCE_*, atau null kalau tidak disebut. */
    val recurrence: String? = null
)

internal object TaskTextParser {

    private val WEEKDAYS: List<Pair<String, DayOfWeek>> = listOf(
        "senin" to DayOfWeek.MONDAY,
        "selasa" to DayOfWeek.TUESDAY,
        "rabu" to DayOfWeek.WEDNESDAY,
        "kamis" to DayOfWeek.THURSDAY,
        "jumat" to DayOfWeek.FRIDAY,
        "jum'at" to DayOfWeek.FRIDAY,
        "sabtu" to DayOfWeek.SATURDAY,
        "minggu" to DayOfWeek.SUNDAY
    )

    // Urutan = kekhususan: yang lebih spesifik dicek dulu
    // (client sebelum bisnis, pr sebelum sekolah, …).
    private val CATEGORY_KEYWORDS: List<Pair<Category, List<String>>> = listOf(
        Category.CLIENT to listOf("client", "klien"),
        Category.PR to listOf("pr", "pekerjaan rumah", "homework"),
        Category.BELANJA to listOf("beli", "belanja", "checkout", "check out"),
        Category.KESEHATAN to listOf(
            "olahraga", "gym", "lari", "jogging", "renang", "workout",
            "dokter", "obat", "vitamin", "sehat", "futsal", "badminton"
        ),
        Category.IBADAH to listOf(
            "sholat", "salat", "ngaji", "tahfidz", "hafalan", "masjid",
            "ibadah", "puasa", "dzikir", "wirid", "tadarus"
        ),
        Category.PEKERJAAN_BISNIS to listOf(
            "bisnis", "invoice", "orderan", "jualan", "toko", "stok",
            "pengiriman", "ekspedisi"
        ),
        Category.PEKERJAAN_SEKOLAH to listOf(
            "sekolah", "kelas", "ujian", "ulangan", "presentasi",
            "praktikum", "belajar", "materi"
        ),
        Category.RUTINITAS to listOf("rutinitas", "rutin"),
        Category.PRIBADI to listOf("pribadi", "personal"),
        Category.PLAN to listOf("plan", "rencana"),
        Category.LAINNYA to listOf("lainnya")
    )

    fun parse(
        input: String,
        today: LocalDate,
        customCategoryLabels: List<String> = emptyList(),
        // Jam sekarang buat frasa relatif ("30 menit lagi").
        // Null = frasa relatif tidak ditafsirkan (uji lama tetap).
        now: LocalDateTime? = null
    ): ParsedTaskText {
        val original = input.trim()
        if (original.isEmpty()) return ParsedTaskText(title = "")
        val lower = original.lowercase()
        // Rentang teks yang sudah "dimakan" parser (frasa tanggal,
        // jam, dst.) — dibuang dari judul di akhir.
        val consumed = mutableListOf<IntRange>()

        fun consume(match: MatchResult) {
            consumed += match.range
        }

        fun find(pattern: String): MatchResult? =
            Regex(pattern).find(lower)

        // --- Ulangi (sebelum tanggal: "tiap hari" bukan "hari ini") ---
        var recurrence: String? = null
        val recurrencePatterns: List<Pair<String, String>> = listOf(
            """\b(?:ulangi|ulang|diulang)\s+hari\s+kerja\b""" to Task.RECURRENCE_HARI_KERJA,
            """\b(?:tiap|setiap)\s+hari\s+kerja\b""" to Task.RECURRENCE_HARI_KERJA,
            """\b(?:ulangi|ulang|diulang)\s+(?:tiap\s+)?2\s+hari\b""" to Task.RECURRENCE_2_HARI,
            """\b(?:tiap|setiap)\s+2\s+hari\b""" to Task.RECURRENCE_2_HARI,
            """\b(?:ulangi|ulang|diulang)\s+(?:tiap\s+)?3\s+hari\b""" to Task.RECURRENCE_3_HARI,
            """\b(?:tiap|setiap)\s+3\s+hari\b""" to Task.RECURRENCE_3_HARI,
            """\b(?:ulangi|ulang|diulang)\s+harian\b""" to Task.RECURRENCE_HARIAN,
            """\b(?:tiap|setiap)\s+hari\b""" to Task.RECURRENCE_HARIAN,
            """\b(?:ulangi|ulang|diulang)\s+mingguan\b""" to Task.RECURRENCE_MINGGUAN,
            """\b(?:tiap|setiap)\s+minggu\b""" to Task.RECURRENCE_MINGGUAN,
            """\b(?:ulangi|ulang|diulang)\s+bulanan\b""" to Task.RECURRENCE_BULANAN,
            """\b(?:tiap|setiap)\s+bulan\b""" to Task.RECURRENCE_BULANAN
        )
        for ((pattern, value) in recurrencePatterns) {
            val match = find(pattern) ?: continue
            recurrence = value
            consume(match)
            break
        }

        // --- Prioritas ---
        var priority: Int? = null
        val priorityMatch = find(
            """\b(?:prioritas|prio)\s+(tinggi|sedang|rendah)\b"""
        )
        if (priorityMatch != null) {
            priority = when (priorityMatch.groupValues[1]) {
                "tinggi" -> Task.PRIORITY_TINGGI
                "rendah" -> Task.PRIORITY_RENDAH
                else -> Task.PRIORITY_SEDANG
            }
            consume(priorityMatch)
        } else {
            val urgent = find("""\b(urgent|mendesak)\b""")
            if (urgent != null) {
                priority = Task.PRIORITY_TINGGI
                consume(urgent)
            }
        }

        // --- Relatif dari sekarang (v2.0.11): "30 menit lagi",
        // "dalam 2 jam", "sejam lagi", "setengah jam lagi". ---
        var relativeDue: LocalDateTime? = null
        if (now != null) {
            val relPatterns: List<Pair<String, (MatchResult) -> Long>> = listOf(
                """\bsetengah\s+jam\s+lagi\b""" to { 30L },
                """\bsejam\s+lagi\b""" to { 60L },
                // Menit telanjang tanpa "lagi"/"dalam" = durasi
                // ("latihan 30 menit"), bukan pengingat relatif.
                """\b(\d{1,3})\s+menit\s+lagi\b""" to
                    { it.groupValues[1].toLong() },
                """\bdalam\s+(\d{1,3})\s+menit\b""" to
                    { it.groupValues[1].toLong() },
                """\b(?:dalam\s+)?(\d{1,2})\s+jam\s+lagi\b""" to
                    { it.groupValues[1].toLong() * 60 },
                """\bdalam\s+(\d{1,2})\s+jam\b""" to
                    { it.groupValues[1].toLong() * 60 }
            )
            for ((pattern, minutes) in relPatterns) {
                val match = find(pattern) ?: continue
                val mins = minutes(match)
                if (mins in 1..(7 * 24 * 60)) {
                    relativeDue = now.plusMinutes(mins)
                    consume(match)
                }
                break
            }
        }

        // --- Tanggal ---
        var dueDate: LocalDate? = null
        // "besok malam jam 7" / "nanti malam": bagian hari dari
        // frasa tanggal dipakai untuk jam tanpa qualifier, atau
        // jadi jam default kalau jam tidak disebut sama sekali.
        var pendingDayPart: String? = null
        val monthNames = listOf(
            "januari", "februari", "maret", "april", "mei", "juni",
            "juli", "agustus", "september", "oktober", "november", "desember"
        )
        val datePatterns: List<Pair<String, (MatchResult) -> LocalDate>> = listOf(
            """\b(\d{1,2})\s+(januari|februari|maret|april|mei|juni|juli|agustus|september|oktober|november|desember)(?:\s+(\d{4}))?\b""" to { match ->
                val day = match.groupValues[1].toInt().coerceIn(1, 31)
                val month = monthNames.indexOf(match.groupValues[2]) + 1
                val year = match.groupValues[3].toIntOrNull()
                var candidate = LocalDate.of(
                    year ?: today.year, month,
                    minOf(day, LocalDate.of(year ?: today.year, month, 1).lengthOfMonth())
                )
                if (year == null && candidate.isBefore(today)) {
                    candidate = candidate.plusYears(1)
                }
                candidate
            },
            """\bpekan\s+depan\b""" to { today.plusDays(7) },
            """\bbulan\s+depan\b""" to { today.plusMonths(1) },
            """\blusa(?:\s+(pagi|siang|sore|malam))?\b""" to { today.plusDays(2) },
            """\bbesok(?:\s+(pagi|siang|sore|malam))?\b""" to { today.plusDays(1) },
            """\bnanti\s+(pagi|siang|sore|malam)\b""" to { today },
            """\b(pagi|siang|sore|malam)\s+ini\b""" to { today },
            """\bhari\s+ini\b""" to { today },
            """\b(?:tanggal|tgl\.?)\s+(\d{1,2})\b""" to { match ->
                val day = match.groupValues[1].toInt().coerceIn(1, 31)
                var candidate = today.withDayOfMonth(
                    minOf(day, today.lengthOfMonth())
                )
                if (candidate.isBefore(today)) {
                    val next = today.plusMonths(1)
                    candidate = next.withDayOfMonth(minOf(day, next.lengthOfMonth()))
                }
                candidate
            }
        )
        for ((pattern, resolve) in datePatterns) {
            val match = find(pattern) ?: continue
            dueDate = resolve(match)
            pendingDayPart = match.groupValues.getOrNull(1)
                ?.takeIf { it in DAY_PARTS }
            consume(match)
            break
        }
        if (dueDate == null) {
            // Nama hari: "senin", "hari senin", "senin depan".
            // "minggu" ambigu (pekan vs Ahad): hanya dianggap hari
            // kalau ada penanda "hari minggu"/"minggu depan" atau
            // berdiri sendiri tanpa "tiap/setiap/ulangi" (itu sudah
            // dimakan pola ulangi di atas).
            for ((name, dayOfWeek) in WEEKDAYS) {
                val pattern = if (name == "minggu") {
                    """\b(?:hari\s+minggu|minggu\s+depan)(?:\s+(pagi|siang|sore|malam))?\b"""
                } else {
                    """\b(?:hari\s+)?${Regex.escape(name)}(?:\s+depan)?(?:\s+(pagi|siang|sore|malam))?\b"""
                }
                val match = find(pattern) ?: continue
                if (consumed.any { it.first <= match.range.last && match.range.first <= it.last }) {
                    continue
                }
                var delta = (dayOfWeek.value - today.dayOfWeek.value + 7) % 7
                if (delta == 0) delta = 7
                dueDate = today.plusDays(delta.toLong())
                pendingDayPart = match.groupValues.getOrNull(1)
                    ?.takeIf { it in DAY_PARTS }
                consume(match)
                break
            }
        }

        // --- Jam ---
        // Jam dieja (v2.0.11): "jam tujuh malam", "setengah delapan".
        val wordHours = mapOf(
            "satu" to 1, "dua" to 2, "tiga" to 3, "empat" to 4,
            "lima" to 5, "enam" to 6, "tujuh" to 7, "delapan" to 8,
            "sembilan" to 9, "sepuluh" to 10, "sebelas" to 11,
            "dua belas" to 12
        )
        var dueTimeMinutes: Int? = null
        // Idiom "setengah 8" = 07.30, "setengah 8 malam" = 19.30.
        val halfMatch = find(
            """\b(?:jam\s+|pukul\s+)?setengah\s+(\d{1,2})(?:\s+(pagi|siang|sore|malam))?\b"""
        )
        if (halfMatch != null) {
            val hour = halfMatch.groupValues[1].toInt()
            if (hour in 1..12) {
                val base = (hour - 1 + 24) % 24
                dueTimeMinutes = applyDayPart(base, halfMatch.groupValues[2]) * 60 + 30
                consume(halfMatch)
            }
        }
        if (dueTimeMinutes == null) {
            val spelled = find(
                """\b(?:jam\s+)?setengah\s+(dua belas|sebelas|sepuluh|sembilan|delapan|tujuh|enam|lima|empat|tiga|dua|satu)(?:\s+(pagi|siang|sore|malam))?\b"""
            ) ?: find(
                """\bjam\s+(dua belas|sebelas|sepuluh|sembilan|delapan|tujuh|enam|lima|empat|tiga|dua|satu)(?:\s+(pagi|siang|sore|malam))?\b"""
            )
            if (spelled != null) {
                val hour12 = wordHours[spelled.groupValues[1]]
                if (hour12 != null) {
                    val isHalf = spelled.value.contains("setengah")
                    val base = if (isHalf) (hour12 - 1 + 24) % 24 else hour12
                    dueTimeMinutes = applyDayPart(
                        base, spelled.groupValues[2]
                    ) * 60 + if (isHalf) 30 else 0
                    consume(spelled)
                }
            }
        }
        if (dueTimeMinutes == null) {
            // "jam 19:30" / "pukul 7.05" / "19:30" / "jam 7 malam" /
            // "jam 7" / "7 malam". Angka telanjang tanpa penanda
            // jam/qualifier TIDAK dianggap jam ("PR bab 7" aman).
            val timeMatch = find(
                """\b(?:jam|pukul)\s+(\d{1,2})(?:[:.](\d{2}))?(?:\s+(pagi|siang|sore|malam))?\b"""
            ) ?: find(
                """\b(\d{1,2})[:.](\d{2})(?:\s+(pagi|siang|sore|malam))?\b"""
            ) ?: find(
                """\b(\d{1,2})\s+(pagi|siang|sore|malam)\b"""
            )
            if (timeMatch != null) {
                val groups = timeMatch.groupValues
                val rawHour = groups[1].toIntOrNull()
                // Pola ketiga tidak punya grup menit; bedakan dari
                // apakah grup 2 berupa qualifier.
                val minuteGroup = groups.getOrElse(2) { "" }
                val qualifier = when {
                    groups.getOrElse(3) { "" }.isNotEmpty() -> groups[3]
                    minuteGroup in DAY_PARTS -> minuteGroup
                    else -> ""
                }
                val minute = minuteGroup.toIntOrNull() ?: 0
                if (rawHour != null && rawHour in 0..23 && minute in 0..59 &&
                    // "jam 25" / menit liar bukan jam; "7.30" tanpa
                    // penanda juga harus masuk akal sebagai jam.
                    (qualifier.isEmpty() || rawHour in 1..12)
                ) {
                    val hour = when {
                        qualifier.isNotEmpty() -> applyDayPart(rawHour, qualifier)
                        pendingDayPart != null && rawHour in 1..12 ->
                            applyDayPart(rawHour, pendingDayPart!!)
                        else -> rawHour
                    }
                    dueTimeMinutes = hour * 60 + minute
                    consume(timeMatch)
                }
            }
        }

        if (dueTimeMinutes == null && pendingDayPart != null) {
            // "besok pagi" tanpa jam = 07.00, "nanti malam" = 19.00
            // (sama dengan chip cepat di form Biasa).
            dueTimeMinutes = when (pendingDayPart) {
                "pagi" -> 7 * 60
                "siang" -> 12 * 60
                "sore" -> 16 * 60
                else -> 19 * 60
            }
        }

        if (relativeDue != null) {
            dueDate = relativeDue.toLocalDate()
            dueTimeMinutes = relativeDue.hour * 60 + relativeDue.minute
        }

        // --- Kategori ---
        var categoryLabel: String? = null
        // Eksplisit: "kategori belanja", "#belanja", "kategori PR".
        val explicit = find("""\b(?:kategori|kat\.?)\s+([a-z][a-z ]{0,24})""")
            ?: find("""#([a-z][a-z ]{0,24})""")
        if (explicit != null) {
            val wanted = explicit.groupValues[1].trim()
            val known = (Category.entries.map { it.label } + customCategoryLabels)
            // Ambil label terpanjang yang jadi awalan teks sesudah
            // "kategori" ("kategori pekerjaan sekolah besok" ->
            // Pekerjaan Sekolah, sisa "besok" tetap tanggal).
            val matchedLabel = known
                .filter { wanted == it.lowercase() || wanted.startsWith(it.lowercase() + " ") }
                .maxByOrNull { it.length }
            if (matchedLabel != null) {
                categoryLabel = matchedLabel
                val start = explicit.range.first
                val end = explicit.range.first +
                    (explicit.value.length - wanted.length) + matchedLabel.length - 1
                consumed += start..end
            }
        }
        if (categoryLabel == null) {
            // Custom dulu (nama pilihan user sendiri), lalu kata
            // kunci bawaan. Tidak menghapus apa pun dari judul.
            categoryLabel = customCategoryLabels.firstOrNull { label ->
                label.isNotBlank() &&
                    Regex("""\b${Regex.escape(label.lowercase())}\b""")
                        .containsMatchIn(lower)
            }
        }
        if (categoryLabel == null) {
            for ((category, keywords) in CATEGORY_KEYWORDS) {
                val hit = keywords.any { keyword ->
                    Regex("""\b${Regex.escape(keyword)}\b""").containsMatchIn(lower)
                }
                if (hit) {
                    categoryLabel = category.label
                    break
                }
            }
        }

        // --- Judul: sisa teks di luar rentang yang dimakan ---
        val title = cleanTitle(original, consumed)
        return ParsedTaskText(
            title = title,
            dueDateEpochDay = dueDate?.toEpochDay(),
            dueTimeMinutes = dueTimeMinutes,
            priority = priority,
            categoryLabel = categoryLabel,
            recurrence = recurrence
        )
    }

    private val DAY_PARTS = setOf("pagi", "siang", "sore", "malam")

    /** "7 malam" -> 19, "12 siang" -> 12, "12 malam" -> 0, dst. */
    private fun applyDayPart(hour12: Int, dayPart: String): Int = when (dayPart) {
        "pagi" -> if (hour12 == 12) 0 else hour12
        "siang" -> if (hour12 == 12) 12 else hour12 + 12
        "sore" -> if (hour12 == 12) 12 else hour12 + 12
        "malam" -> if (hour12 == 12) 0 else hour12 + 12
        else -> hour12
    }

    private val LEADING_FILLERS = listOf(
        "tolong ingatkan aku", "tolong ingetin aku", "ingatkan aku",
        "ingetin aku", "ingatkan saya", "ingetin gw", "ingetin gue",
        "ingatkan gw", "ingatkan gue", "remind me to", "remind me",
        "jangan lupa", "tolong", "buatin tugas", "tambahin tugas",
        "catetin", "catat", "ingatkan", "ingetin", "aku mau",
        "saya mau", "mau"
    )
    private val EDGE_CONNECTORS = setOf(
        "di", "pada", "jam", "pukul", "tanggal", "untuk", "buat",
        "yang", "dan", "lalu", "terus", "ya", "dong", "deh", "ini", "lagi"
    )

    private fun cleanTitle(original: String, consumed: List<IntRange>): String {
        val builder = StringBuilder(original)
        // Gabungkan rentang tumpang tindih dulu ("malam ini" +
        // "jam 7 malam" berbagi kata "malam"), lalu hapus dari
        // belakang supaya indeks tidak bergeser.
        val merged = mutableListOf<IntRange>()
        for (range in consumed.sortedBy { it.first }) {
            val last = merged.lastOrNull()
            if (last != null && range.first <= last.last + 1) {
                merged[merged.lastIndex] =
                    last.first..maxOf(last.last, range.last)
            } else {
                merged += range
            }
        }
        for (range in merged.sortedByDescending { it.first }) {
            val start = range.first.coerceIn(0, original.length)
            val end = (range.last + 1).coerceIn(start, original.length)
            builder.delete(start, end)
        }
        var text = builder.toString()
            .replace(Regex("""\s+"""), " ")
            .trim(' ', ',', '.', ';', '-', '—')
        val lowerText = text.lowercase()
        for (filler in LEADING_FILLERS) {
            if (lowerText == filler) {
                text = ""
                break
            }
            if (lowerText.startsWith("$filler ")) {
                text = text.substring(filler.length).trim()
                break
            }
        }
        // Kata penghubung yatim di tepi ("PR matematika di" sisa
        // dari "di jam 7 malam", "pada besok" -> "pada").
        var words = text.split(' ').filter { it.isNotBlank() }
        while (words.isNotEmpty() && words.first().lowercase() in EDGE_CONNECTORS) {
            words = words.drop(1)
        }
        while (words.isNotEmpty() && words.last().lowercase() in EDGE_CONNECTORS) {
            words = words.dropLast(1)
        }
        text = words.joinToString(" ").trim(' ', ',', '.', ';', '-')
        if (text.isEmpty()) return ""
        return text.replaceFirstChar { it.uppercaseChar() }
    }
}
