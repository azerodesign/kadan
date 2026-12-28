package com.azerostudio.kadan.ui

import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color
import com.azerostudio.kadan.R
import com.azerostudio.kadan.data.Category
import com.azerostudio.kadan.ui.theme.CategoryAccentBelanja
import com.azerostudio.kadan.ui.theme.CategoryAccentBisnis
import com.azerostudio.kadan.ui.theme.CategoryAccentClient
import com.azerostudio.kadan.ui.theme.CategoryAccentIbadah
import com.azerostudio.kadan.ui.theme.CategoryAccentKesehatan
import com.azerostudio.kadan.ui.theme.CategoryAccentLainnya
import com.azerostudio.kadan.ui.theme.CategoryAccentPR
import com.azerostudio.kadan.ui.theme.CategoryAccentPribadi
import com.azerostudio.kadan.ui.theme.CategoryAccentPlan
import com.azerostudio.kadan.ui.theme.CategoryAccentRutinitas
import com.azerostudio.kadan.ui.theme.CategoryAccentSekolah
import com.azerostudio.kadan.ui.theme.KadanIcons

/*
 * Ikon kategori (v1.7.0 custom, v1.9.12 bawaan diperlengkap).
 * Yang disimpan di database untuk kategori custom adalah kunci teksnya
 * (mis. "alarm"), bukan resource id, supaya stabil antar-build.
 * Kategori bawaan: tiap label punya ikon vektor + warna aksen sendiri
 * (literal warna hanya di ui/theme/Color.kt), dipakai chip kategori
 * di sheet Tambah tugas supaya variasi kategori kebaca sekilas.
 */
internal data class CategoryIconOption(val key: String, val label: String, @DrawableRes val res: Int)

internal val CategoryIconOptions: List<CategoryIconOption> = listOf(
    CategoryIconOption("checklist", "Checklist", KadanIcons.Tasks.solid),
    CategoryIconOption("alarm", "Alarm", KadanIcons.Bell.solid),
    CategoryIconOption("kalender", "Kalender", R.drawable.ic_cat_plan),
    CategoryIconOption("timer", "Timer", KadanIcons.Timer.solid),
    CategoryIconOption("fokus", "Fokus", KadanIcons.Session.solid),
    CategoryIconOption("note", "Note", KadanIcons.Note.solid),
    CategoryIconOption("sekolah", "Sekolah", R.drawable.ic_cat_school),
    CategoryIconOption("bisnis", "Bisnis", R.drawable.ic_cat_briefcase),
    CategoryIconOption("client", "Client", R.drawable.ic_cat_people),
    CategoryIconOption("pribadi", "Pribadi", R.drawable.ic_cat_person),
    CategoryIconOption("sehat", "Kesehatan", R.drawable.ic_cat_heart),
    CategoryIconOption("ibadah", "Ibadah", R.drawable.ic_cat_mosque),
    CategoryIconOption("belanja", "Belanja", R.drawable.ic_cat_bag),
    CategoryIconOption("ulangi", "Ulangi", R.drawable.ic_cat_repeat),
    CategoryIconOption("bendera", "Bendera", KadanIcons.Flag.solid),
    CategoryIconOption("stats", "Statistik", KadanIcons.Chart.solid),
    CategoryIconOption("graph", "Grafik", KadanIcons.Chart.solid),
    CategoryIconOption("pin", "Pin", KadanIcons.Pin.solid),
    CategoryIconOption("malam", "Malam", KadanIcons.Moon.solid),
    CategoryIconOption("database", "Database", KadanIcons.Database.solid),
    CategoryIconOption("layers", "Layers", KadanIcons.Layers.solid),
    CategoryIconOption("smartphone", "HP", R.drawable.ic_kadan_smartphone),
    CategoryIconOption("notifikasi", "Notifikasi", KadanIcons.Bell.solid)
)

@DrawableRes
internal fun categoryIconRes(key: String): Int =
    CategoryIconOptions.firstOrNull { it.key == key }?.res ?: KadanIcons.Tasks.solid

/** Ikon vektor kategori bawaan (label persis seperti di Category). */
@DrawableRes
internal fun builtinCategoryIconRes(label: String): Int = when (label) {
    Category.PR.label -> KadanIcons.Tasks.solid
    Category.PEKERJAAN_SEKOLAH.label -> R.drawable.ic_cat_school
    Category.PEKERJAAN_BISNIS.label -> R.drawable.ic_cat_briefcase
    Category.PLAN.label -> R.drawable.ic_cat_plan
    Category.RUTINITAS.label -> R.drawable.ic_cat_repeat
    Category.CLIENT.label -> R.drawable.ic_cat_people
    Category.PRIBADI.label -> R.drawable.ic_cat_person
    Category.KESEHATAN.label -> R.drawable.ic_cat_heart
    Category.IBADAH.label -> R.drawable.ic_cat_mosque
    Category.BELANJA.label -> R.drawable.ic_cat_bag
    else -> R.drawable.ic_cat_grid
}

/** Warna aksen ikon kategori bawaan; custom ikut aksen Lainnya. */
internal fun builtinCategoryAccent(label: String): Color = when (label) {
    Category.PR.label -> CategoryAccentPR
    Category.PEKERJAAN_SEKOLAH.label -> CategoryAccentSekolah
    Category.PEKERJAAN_BISNIS.label -> CategoryAccentBisnis
    Category.PLAN.label -> CategoryAccentPlan
    Category.RUTINITAS.label -> CategoryAccentRutinitas
    Category.CLIENT.label -> CategoryAccentClient
    Category.PRIBADI.label -> CategoryAccentPribadi
    Category.KESEHATAN.label -> CategoryAccentKesehatan
    Category.IBADAH.label -> CategoryAccentIbadah
    Category.BELANJA.label -> CategoryAccentBelanja
    else -> CategoryAccentLainnya
}
