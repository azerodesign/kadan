package com.azerostudio.kadan.community

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.azerostudio.kadan.BuildConfig
import com.azerostudio.kadan.ui.theme.kadanDataStore
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.json.JSONArray

/*
 * Statistik komunitas (v3.2.3-snapshot.2).
 *
 * Sumber yang dipakai: jumlah unduhan APK dari GitHub Releases,
 * dihitung dari endpoint publik GitHub. Ini BUKAN jumlah pengguna
 * aktif dan tidak pernah ditampilkan sebagai MAU.
 *
 * Cache 6 jam di DataStore supaya membuka halaman tidak memanggil
 * API setiap kali. Tidak ada analytics, tidak ada device id, tidak
 * ada isi task/knote yang dikirim ke mana pun: hanya satu GET ke
 * api.github.com, tanpa header identitas pengguna.
 */
data class DownloadStats(
    val totalDownloads: Long,
    val releasesCounted: Int,
    val updatedAtMillis: Long,
    val fromCache: Boolean
)

sealed interface CommunityStats {
    /** Data unduhan tersedia. Active users sengaja null: belum ada backend. */
    data class Ready(val downloads: DownloadStats) : CommunityStats
    data class Unavailable(val reason: String) : CommunityStats
}

object CommunityStatsRepository {
    private const val OWNER = "azerodesign"
    private const val REPO = "kadan"
    private const val RELEASES = "https://api.github.com/repos/$OWNER/$REPO/releases?per_page=100"
    private const val CACHE_TTL_MS = 6 * 60 * 60 * 1000L

    private val CACHE_TOTAL = longPreferencesKey("community_downloads_total")
    private val CACHE_COUNT = longPreferencesKey("community_downloads_releases")
    private val CACHE_AT = longPreferencesKey("community_downloads_at_v2")
    private val CACHE_ERROR = stringPreferencesKey("community_downloads_error")

    /** Baca cache lebih dulu; jaringan hanya kalau cache kosong/kedaluwarsa. */
    suspend fun load(context: Context, forceRefresh: Boolean = false): CommunityStats =
        withContext(Dispatchers.IO) {
            val prefs = context.kadanDataStore.data.first()
            val cachedAt = prefs[CACHE_AT] ?: 0L
            val cachedTotal = prefs[CACHE_TOTAL] ?: 0L
            val cachedCount = prefs[CACHE_COUNT] ?: 0L
            val fresh = System.currentTimeMillis() - cachedAt < CACHE_TTL_MS
            if (!forceRefresh && fresh && cachedAt > 0L) {
                return@withContext CommunityStats.Ready(
                    DownloadStats(
                        totalDownloads = cachedTotal,
                        releasesCounted = cachedCount.toInt(),
                        updatedAtMillis = cachedAt,
                        fromCache = true
                    )
                )
            }
            // Jaringan gagal tapi cache lama ada: tetap tampilkan cache,
            // tandai fromCache supaya UI bisa bilang "data lama".
            val fetched = fetchTotals()
            if (fetched != null) {
                context.kadanDataStore.edit {
                    it[CACHE_TOTAL] = fetched.first
                    it[CACHE_COUNT] = fetched.second.toLong()
                    it[CACHE_AT] = System.currentTimeMillis()
                    it.remove(CACHE_ERROR)
                }
                CommunityStats.Ready(
                    DownloadStats(
                        totalDownloads = fetched.first,
                        releasesCounted = fetched.second,
                        updatedAtMillis = System.currentTimeMillis(),
                        fromCache = false
                    )
                )
            } else if (cachedAt > 0L) {
                CommunityStats.Ready(
                    DownloadStats(
                        totalDownloads = cachedTotal,
                        releasesCounted = cachedCount.toInt(),
                        updatedAtMillis = cachedAt,
                        fromCache = true
                    )
                )
            } else {
                CommunityStats.Unavailable("GitHub tidak bisa dihubungi dari perangkat ini")
            }
        }

    /** Total unduhan semua APK di semua release. Null kalau jaringan gagal. */
    private fun fetchTotals(): Pair<Long, Int>? {
        var total = 0L
        val releases = mutableSetOf<Long>()
        var page = 1
        while (true) {
            val array = fetchPage(page++) ?: return null
            for (i in 0 until array.length()) {
                val release = array.optJSONObject(i) ?: return null
                if (release.optBoolean("draft") || !releases.add(release.optLong("id"))) continue
                val assets = release.optJSONArray("assets") ?: continue
                for (j in 0 until assets.length()) {
                    val asset = assets.optJSONObject(j) ?: continue
                    if (asset.optString("name").endsWith(".apk", ignoreCase = true))
                        total += asset.optLong("download_count", 0L)
                }
            }
            if (array.length() < 100) return total to releases.size
        }
    }

    private fun fetchPage(page: Int): JSONArray? = try {
        val conn = (URL("$RELEASES&page=$page").openConnection() as HttpURLConnection).apply {
            connectTimeout = 10_000
            readTimeout = 10_000
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "Kadan/${BuildConfig.VERSION_NAME}")
        }
        try {
            check(conn.responseCode == 200)
            val body = conn.inputStream.bufferedReader().readText()
            JSONArray(body)
        } finally {
            conn.disconnect()
        }
    } catch (_: Exception) {
        null
    }
}
