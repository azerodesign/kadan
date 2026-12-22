package com.azerostudio.kadan.ui

import androidx.annotation.DrawableRes
import com.azerostudio.kadan.R

/*
 * Pilihan ikon kategori custom (v1.7.0): hanya drawable yang sudah ada
 * di repo, tidak ada aset baru. Yang disimpan di database adalah kunci
 * teksnya (mis. "alarm"), bukan resource id, supaya stabil antar-build.
 */
internal data class CategoryIconOption(val key: String, val label: String, @DrawableRes val res: Int)

internal val CategoryIconOptions: List<CategoryIconOption> = listOf(
    CategoryIconOption("checklist", "Checklist", R.drawable.ic_kadan_checklist),
    CategoryIconOption("alarm", "Alarm", R.drawable.ic_kadan_alarm),
    CategoryIconOption("kalender", "Kalender", R.drawable.ic_dashboard_calendar_today),
    CategoryIconOption("timer", "Timer", R.drawable.ic_dashboard_timer),
    CategoryIconOption("fokus", "Fokus", R.drawable.ic_kadan_focus),
    CategoryIconOption("note", "Note", R.drawable.ic_kadan_note),
    CategoryIconOption("stats", "Statistik", R.drawable.ic_kadan_stats),
    CategoryIconOption("graph", "Grafik", R.drawable.ic_kadan_graph),
    CategoryIconOption("pin", "Pin", R.drawable.ic_kadan_pin),
    CategoryIconOption("malam", "Malam", R.drawable.ic_kadan_night),
    CategoryIconOption("database", "Database", R.drawable.ic_kadan_database),
    CategoryIconOption("layers", "Layers", R.drawable.ic_kadan_layers),
    CategoryIconOption("smartphone", "HP", R.drawable.ic_kadan_smartphone),
    CategoryIconOption("notifikasi", "Notifikasi", R.drawable.ic_kadan_notifications)
)

@DrawableRes
internal fun categoryIconRes(key: String): Int =
    CategoryIconOptions.firstOrNull { it.key == key }?.res ?: R.drawable.ic_kadan_checklist
