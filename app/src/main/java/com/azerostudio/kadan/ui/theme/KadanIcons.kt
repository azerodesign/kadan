package com.azerostudio.kadan.ui.theme

import androidx.annotation.DrawableRes
import com.azerostudio.kadan.R

/*
 * Centralized icon registry Kadan Ember (v3.2.3-snapshot.1).
 * Ikon utama = Font Awesome Free 6.7.2 lokal (vector drawable fa_*,
 * lisensi CC BY 4.0 di assets/licenses/FontAwesomeFree-LICENSE.txt).
 * Regular = navigasi/sekunder, Solid = active/primary/status.
 * Konsep tanpa varian regular di FA Free fallback ke solid yang sama
 * (konsisten, bukan campur family lain). Maskot kucing 3D + logo
 * tetap aset brand terpisah, bukan ikon UI. Tanpa emoji ikon UI.
 * Tahap 2 (v3.2.3 Snapshot 1): registry ini SATU-SATUNYA sumber ikon
 * FA di seluruh halaman — call site wajib KadanIcons.<Konsep>.regular/
 * .solid/.forState(active), dilarang R.drawable.fa_* langsung di luar
 * file ini. Pengecualian terdokumentasi (bukan ikon UI FA): logo +
 * maskot brand, ikon kategori kustom ic_cat_*, ikon info perangkat
 * ic_dev_*, sel/dot widget, dan ic_stat_kadan notifikasi.
 * Ukuran standar: nav 22dp, aksi 24dp, inline 16-18dp (padding call site).
 */
data class KadanIcon(@DrawableRes val regular: Int, @DrawableRes val solid: Int) {
    @DrawableRes fun forState(active: Boolean): Int = if (active) solid else regular
}

object KadanIcons {
    val Home = KadanIcon(R.drawable.fa_home_regular, R.drawable.fa_home_solid)
    val Tasks = KadanIcon(R.drawable.fa_tasks_solid, R.drawable.fa_tasks_solid)
    val Calendar = KadanIcon(R.drawable.fa_calendar_regular, R.drawable.fa_calendar_solid)
    val Note = KadanIcon(R.drawable.fa_note_regular, R.drawable.fa_note_solid)
    val Session = KadanIcon(R.drawable.fa_session_regular, R.drawable.fa_session_solid)
    val Settings = KadanIcon(R.drawable.fa_settings_solid, R.drawable.fa_settings_solid)
    val Search = KadanIcon(R.drawable.fa_search_solid, R.drawable.fa_search_solid)
    val Bell = KadanIcon(R.drawable.fa_bell_regular, R.drawable.fa_bell_solid)
    val Flame = KadanIcon(R.drawable.fa_flame_solid, R.drawable.fa_flame_solid)
    val Check = KadanIcon(R.drawable.fa_check_solid, R.drawable.fa_check_solid)
    val Plus = KadanIcon(R.drawable.fa_plus_solid, R.drawable.fa_plus_solid)
    val Trash = KadanIcon(R.drawable.fa_trash_regular, R.drawable.fa_trash_solid)
    val Edit = KadanIcon(R.drawable.fa_edit_regular, R.drawable.fa_edit_solid)
    val Pin = KadanIcon(R.drawable.fa_pin_solid, R.drawable.fa_pin_solid)
    val Flag = KadanIcon(R.drawable.fa_flag_regular, R.drawable.fa_flag_solid)
    val Star = KadanIcon(R.drawable.fa_star_regular, R.drawable.fa_star_solid)
    val Heart = KadanIcon(R.drawable.fa_heart_regular, R.drawable.fa_heart_solid)
    val User = KadanIcon(R.drawable.fa_user_regular, R.drawable.fa_user_solid)
    val ChevronRight = KadanIcon(R.drawable.fa_chevron_right_solid, R.drawable.fa_chevron_right_solid)
    val ChevronDown = KadanIcon(R.drawable.fa_chevron_down_solid, R.drawable.fa_chevron_down_solid)
    val ArrowLeft = KadanIcon(R.drawable.fa_arrow_left_solid, R.drawable.fa_arrow_left_solid)
    val ArrowRight = KadanIcon(R.drawable.fa_arrow_right_solid, R.drawable.fa_arrow_right_solid)
    val Close = KadanIcon(R.drawable.fa_close_solid, R.drawable.fa_close_solid)
    val Eye = KadanIcon(R.drawable.fa_eye_regular, R.drawable.fa_eye_solid)
    val Moon = KadanIcon(R.drawable.fa_moon_regular, R.drawable.fa_moon_solid)
    val Sun = KadanIcon(R.drawable.fa_sun_regular, R.drawable.fa_sun_solid)
    val Chart = KadanIcon(R.drawable.fa_chart_solid, R.drawable.fa_chart_solid)
    val Trophy = KadanIcon(R.drawable.fa_trophy_solid, R.drawable.fa_trophy_solid)
    val Snowflake = KadanIcon(R.drawable.fa_snowflake_regular, R.drawable.fa_snowflake_solid)
    val Database = KadanIcon(R.drawable.fa_database_solid, R.drawable.fa_database_solid)
    val Layers = KadanIcon(R.drawable.fa_layers_solid, R.drawable.fa_layers_solid)
    val Text = KadanIcon(R.drawable.fa_text_solid, R.drawable.fa_text_solid)
    val Timer = KadanIcon(R.drawable.fa_timer_solid, R.drawable.fa_timer_solid)
    val Play = KadanIcon(R.drawable.fa_play_solid, R.drawable.fa_play_solid)
    val Pause = KadanIcon(R.drawable.fa_pause_solid, R.drawable.fa_pause_solid)
    val Send = KadanIcon(R.drawable.fa_send_regular, R.drawable.fa_send_solid)
    val Chat = KadanIcon(R.drawable.fa_chat_regular, R.drawable.fa_chat_solid)
    val More = KadanIcon(R.drawable.fa_more_solid, R.drawable.fa_more_solid)
    val Info = KadanIcon(R.drawable.fa_info_solid, R.drawable.fa_info_solid)
    val CircleCheck = KadanIcon(R.drawable.fa_circle_check_regular, R.drawable.fa_circle_check_solid)
    val CalendarCheck = KadanIcon(R.drawable.fa_calendar_check_regular, R.drawable.fa_calendar_check_solid)
    val Copy = KadanIcon(R.drawable.fa_copy_regular, R.drawable.fa_copy_solid)
    val Share = KadanIcon(R.drawable.fa_share_solid, R.drawable.fa_share_solid)
    val Download = KadanIcon(R.drawable.fa_download_solid, R.drawable.fa_download_solid)
    val Image = KadanIcon(R.drawable.fa_image_regular, R.drawable.fa_image_solid)
    val Camera = KadanIcon(R.drawable.fa_camera_solid, R.drawable.fa_camera_solid)
    val Link = KadanIcon(R.drawable.fa_link_solid, R.drawable.fa_link_solid)
    val Bold = KadanIcon(R.drawable.fa_bold_solid, R.drawable.fa_bold_solid)
    val Italic = KadanIcon(R.drawable.fa_italic_solid, R.drawable.fa_italic_solid)
    val ListUl = KadanIcon(R.drawable.fa_list_ul_solid, R.drawable.fa_list_ul_solid)
    val ListOl = KadanIcon(R.drawable.fa_list_ol_solid, R.drawable.fa_list_ol_solid)
    val Heading = KadanIcon(R.drawable.fa_heading_solid, R.drawable.fa_heading_solid)
    val Strikethrough = KadanIcon(R.drawable.fa_strikethrough_solid, R.drawable.fa_strikethrough_solid)
}
