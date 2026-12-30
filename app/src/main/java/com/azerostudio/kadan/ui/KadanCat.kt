package com.azerostudio.kadan.ui

import com.azerostudio.kadan.ui.theme.LocalAppearance

import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.azerostudio.kadan.R
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

/*
 * Kucing Kadan — variasi bentuk + ekspresi (v2.0.13).
 *
 * Dulu semua tempat memakai satu PNG yang sama.
 * Sekarang ada sembilan varian maskot Ember resmi
 * (ic_kadan_cat_*): beda ekspresi (senang, terbuka, ngantuk,
 * fokus, selebrasi, penasaran, jatuh cinta, cool, malu), beda
 * bentuk/pose (telinga menekuk, paw terangkat, ekor, loaf,
 * jambul), dan beda aksesori (lonceng, bulan+Zzz, kacamata,
 * kacamata hitam+daun, pin hati, tanda tanya, kilau).
 * Paletnya sama dengan maskot asli: putih/ice, telinga + syal
 * biru, wajah navy — jadi tetap terasa satu kucing.
 *
 * Vector murni: ringan, tajam di semua ukuran, dan bisa dipakai
 * RemoteViews widget (setImageViewResource) juga.
 */
enum class KadanCatVariant(val resId: Int, val label: String) {
    HAPPY(R.drawable.kadan_pose_waving, "Kucing Kadan senang"),
    OPEN(R.drawable.kadan_pose_waving, "Kucing Kadan menyapa"),
    SLEEPY(R.drawable.kadan_pose_sleeping, "Kucing Kadan ngantuk"),
    FOCUS(R.drawable.kadan_pose_focus, "Kucing Kadan fokus"),
    CELEBRATE(R.drawable.kadan_pose_celebration, "Kucing Kadan selebrasi"),
    CURIOUS(R.drawable.kadan_pose_thinking, "Kucing Kadan penasaran"),
    LOVE(R.drawable.kadan_pose_celebration, "Kucing Kadan jatuh cinta"),
    COOL(R.drawable.kadan_pose_resting, "Kucing Kadan cool"),
    SHY(R.drawable.kadan_pose_reading, "Kucing Kadan malu-malu")
}

/**
 * Varian "hari ini": berganti tiap hari (deterministik dari
 * tanggal Asia/Jakarta) dan sadar jam — malam hari kucingnya
 * ngantuk. Dipakai maskot header + widget supaya kucingnya
 * terasa hidup, bukan stiker yang sama terus.
 */
fun kadanCatForNow(
    date: LocalDate = LocalDate.now(ZoneId.of("Asia/Jakarta")),
    time: LocalTime = LocalTime.now(ZoneId.of("Asia/Jakarta"))
): KadanCatVariant {
    if (time.hour >= 22 || time.hour < 5) return KadanCatVariant.SLEEPY
    val rotation = listOf(
        KadanCatVariant.HAPPY,
        KadanCatVariant.OPEN,
        KadanCatVariant.CURIOUS,
        KadanCatVariant.COOL,
        KadanCatVariant.LOVE,
        KadanCatVariant.SHY,
        KadanCatVariant.CELEBRATE
    )
    return rotation[(date.toEpochDay() % rotation.size).toInt()]
}

/** Varian deterministik dari seed (mis. id knote) — stabil per item. */
fun kadanCatForSeed(seed: Long): KadanCatVariant {
    val all = KadanCatVariant.entries
    return all[((seed % all.size) + all.size).toInt() % all.size]
}

@Composable
fun KadanCat(
    variant: KadanCatVariant,
    modifier: Modifier = Modifier,
    contentDescription: String? = null
) {
    Image(
        colorFilter = LocalAppearance.current.artFilter,
        painter = painterResource(variant.resId),
        contentDescription = contentDescription,
        contentScale = ContentScale.Fit,
        modifier = modifier
    )
}
