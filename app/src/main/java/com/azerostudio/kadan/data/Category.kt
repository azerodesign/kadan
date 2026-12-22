package com.azerostudio.kadan.data

/*
 * Kategori bawaan Kadan, dalam Bahasa Indonesia.
 * Lima pertama adalah kategori v1 yang terkunci (PR, Pekerjaan
 * Sekolah, Pekerjaan Bisnis, Plan, Rutinitas) — labelnya TIDAK boleh
 * diganti karena tersimpan sebagai teks polos di Room. PR adalah
 * kategori prioritas: dapat nudge capture hari kerja 15:15 dan
 * diurutkan pertama di hitungan "Hari Ini".
 *
 * v1.9.12: ditambah Client, Pribadi, Kesehatan, Ibadah, Belanja,
 * Lainnya supaya variasi kategori cukup untuk pelajar + freelancer
 * tanpa harus bikin kategori custom dulu. Kategori lama tidak ada
 * yang dihapus/di-rename, jadi data lama aman. Ikon + warna aksen
 * tiap kategori ada di ui/CategoryIcons.kt.
 */
enum class Category(val label: String) {
    PR("PR"),
    PEKERJAAN_SEKOLAH("Pekerjaan Sekolah"),
    PEKERJAAN_BISNIS("Pekerjaan Bisnis"),
    PLAN("Plan"),
    RUTINITAS("Rutinitas"),
    CLIENT("Client"),
    PRIBADI("Pribadi"),
    KESEHATAN("Kesehatan"),
    IBADAH("Ibadah"),
    BELANJA("Belanja"),
    LAINNYA("Lainnya");

    companion object {
        fun fromLabel(label: String): Category =
            entries.firstOrNull { it.label == label } ?: PLAN
    }
}
