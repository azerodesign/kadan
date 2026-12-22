package com.azerostudio.kadan.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.azerostudio.kadan.BuildConfig
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.json.JSONObject

/**
 * In-app update (v1.5.4, progress nyata sejak v1.5.9): checks the latest
 * GitHub Release of azerodesign/kadan, compares its tag with this build's
 * version, and when a newer APK asset exists, downloads it — reporting
 * real byte progress, speed and ETA the whole way — verifies the file,
 * then hands it to the system installer. No silent installs — Android
 * always asks the user.
 */
data class AvailableUpdate(
    val version: String,
    val apkUrl: String,
    val notes: String,
    /** Ukuran APK dari metadata release GitHub; 0 kalau tidak diketahui. */
    val sizeBytes: Long = 0L
)

sealed interface UpdateResult {
    data class Available(val info: AvailableUpdate) : UpdateResult
    data object UpToDate : UpdateResult
    data class Failed(val message: String) : UpdateResult
}

/** Fase unduhan yang ditampilkan ke user, biar tidak pernah terasa diam. */
enum class DownloadPhase { DOWNLOADING, VERIFYING, READY }

data class DownloadProgress(
    val phase: DownloadPhase,
    val downloadedBytes: Long,
    /** Total byte; -1 kalau server tidak kasih Content-Length dan ukuran asset tidak diketahui. */
    val totalBytes: Long,
    /** Kecepatan rata-rata bergerak, byte/detik; 0 kalau belum bisa dihitung. */
    val speedBytesPerSec: Long,
    /** Estimasi sisa detik; null kalau belum masuk akal dihitung. */
    val etaSeconds: Long?
) {
    /** 0f..1f, atau null kalau total tidak diketahui (bar indeterminate). */
    val fraction: Float?
        get() = if (totalBytes > 0) {
            (downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
        } else null

    val percent: Int? get() = fraction?.let { (it * 100).toInt() }
}

sealed interface DownloadOutcome {
    data class Ready(val apk: File) : DownloadOutcome
    data class Failed(val message: String) : DownloadOutcome
}

object UpdateChecker {
    private const val LATEST_RELEASE =
        "https://api.github.com/repos/azerodesign/kadan/releases/latest"

    suspend fun check(): UpdateResult = withContext(Dispatchers.IO) {
        try {
            val conn = (URL(LATEST_RELEASE).openConnection() as HttpURLConnection).apply {
                connectTimeout = 10_000
                readTimeout = 10_000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "Kadan/${BuildConfig.VERSION_NAME}")
            }
            if (conn.responseCode != 200) {
                return@withContext UpdateResult.Failed("GitHub balas ${conn.responseCode}")
            }
            val json = JSONObject(conn.inputStream.bufferedReader().readText())
            val tag = json.optString("tag_name").removePrefix("v").trim()
            val assets = json.optJSONArray("assets")
            var apkUrl = ""
            var apkSize = 0L
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val a = assets.getJSONObject(i)
                    if (a.optString("name").endsWith(".apk", ignoreCase = true)) {
                        apkUrl = a.optString("browser_download_url")
                        apkSize = a.optLong("size", 0L)
                        break
                    }
                }
            }
            when {
                tag.isBlank() || apkUrl.isBlank() ->
                    UpdateResult.Failed("Release terbaru belum ada APK-nya")
                isNewer(tag, BuildConfig.VERSION_NAME) ->
                    UpdateResult.Available(
                        AvailableUpdate(tag, apkUrl, json.optString("body"), apkSize)
                    )
                else -> UpdateResult.UpToDate
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            UpdateResult.Failed(e.message ?: "Tidak bisa cek update")
        }
    }

    /** Numeric dotted compare: "1.5.10" > "1.5.9". */
    internal fun isNewer(remote: String, local: String): Boolean {
        val r = remote.split(".").map { it.filter(Char::isDigit).toIntOrNull() ?: 0 }
        val l = local.split(".").map { it.filter(Char::isDigit).toIntOrNull() ?: 0 }
        for (i in 0 until maxOf(r.size, l.size)) {
            val a = r.getOrElse(i) { 0 }
            val b = l.getOrElse(i) { 0 }
            if (a != b) return a > b
        }
        return false
    }

    /**
     * Download + verifikasi + buka installer, sambil melaporkan progress
     * nyata lewat [onProgress] (di-throttle ~150 ms / tiap persen berubah,
     * biar UI tidak jank). Bisa dibatalkan: cancel coroutine-nya, file
     * parsial dibuang. Kegagalan jaringan di tengah jalan dilaporkan
     * jujur lewat [DownloadOutcome.Failed], bukan diam.
     */
    suspend fun downloadAndInstall(
        context: Context,
        info: AvailableUpdate,
        onProgress: (DownloadProgress) -> Unit
    ): DownloadOutcome = withContext(Dispatchers.IO) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
                !context.packageManager.canRequestPackageInstalls()
            ) {
                val settings = Intent(
                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:${context.packageName}")
                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(settings)
                return@withContext DownloadOutcome.Failed(
                    "Izinkan Kadan install aplikasi dulu, lalu tekan update lagi"
                )
            }

            val dir = File(context.cacheDir, "updates").apply { mkdirs() }
            val apk = File(dir, "kadan-${info.version}.apk")
            val partial = File(dir, "kadan-${info.version}.apk.part")
            partial.delete()

            val conn = (URL(info.apkUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 15_000
                readTimeout = 30_000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "Kadan/${BuildConfig.VERSION_NAME}")
            }
            try {
                if (conn.responseCode !in 200..299) {
                    return@withContext DownloadOutcome.Failed(
                        "Server balas ${conn.responseCode} saat download"
                    )
                }
                // Content-Length dari respons final (setelah redirect GitHub);
                // fallback ukuran asset dari API kalau server tidak kasih.
                val total = conn.contentLengthLong.takeIf { it > 0 }
                    ?: info.sizeBytes.takeIf { it > 0 }
                    ?: -1L

                var downloaded = 0L
                var lastEmitAt = 0L
                var lastEmitPercent = -1
                var speedWindowStart = System.currentTimeMillis()
                var speedWindowBytes = 0L
                var speed = 0L

                // Progress SELALU dikirim di Main thread (v1.6.1): callback
                // ini menulis state Compose, dan menulisnya dari thread IO
                // bikin update gampang ter-coalesce/kehilangan frame —
                // bar-nya kelihatan diam padahal download jalan. Di Main,
                // tiap emit pasti jadi recompose di frame berikutnya.
                suspend fun emit(phase: DownloadPhase, force: Boolean = false) {
                    val now = System.currentTimeMillis()
                    val percent = if (total > 0) (downloaded * 100 / total).toInt() else -1
                    if (!force && now - lastEmitAt < 90) return
                    if (!force && percent == lastEmitPercent && now - lastEmitAt < 400) return
                    lastEmitAt = now
                    lastEmitPercent = percent
                    val eta = if (total > downloaded && speed > 0) {
                        (total - downloaded) / speed
                    } else null
                    val progress = DownloadProgress(phase, downloaded, total, speed, eta)
                    withContext(Dispatchers.Main) { onProgress(progress) }
                }

                emit(DownloadPhase.DOWNLOADING, force = true)
                conn.inputStream.use { input ->
                    partial.outputStream().use { output ->
                        val buffer = ByteArray(64 * 1024)
                        while (true) {
                            currentCoroutineContext().ensureActive()
                            val read = input.read(buffer)
                            if (read < 0) break
                            output.write(buffer, 0, read)
                            downloaded += read

                            // Kecepatan: rata-rata bergerak per jendela ~500 ms,
                            // dihaluskan EMA biar angkanya tidak loncat-loncat.
                            val now = System.currentTimeMillis()
                            val windowMs = now - speedWindowStart
                            if (windowMs >= 500) {
                                val instant =
                                    (downloaded - speedWindowBytes) * 1000 / windowMs
                                speed = if (speed == 0L) instant
                                else (speed * 2 + instant) / 3
                                speedWindowStart = now
                                speedWindowBytes = downloaded
                            }
                            emit(DownloadPhase.DOWNLOADING)
                        }
                    }
                }
                emit(DownloadPhase.DOWNLOADING, force = true)

                // --- Verifikasi: ukuran pas + file beneran APK versi itu ---
                withContext(Dispatchers.Main) {
                    onProgress(
                        DownloadProgress(DownloadPhase.VERIFYING, downloaded, total, speed, null)
                    )
                }
                currentCoroutineContext().ensureActive()
                if (downloaded <= 0L) {
                    partial.delete()
                    return@withContext DownloadOutcome.Failed(
                        "Download kosong, coba lagi"
                    )
                }
                if (total > 0 && downloaded != total) {
                    partial.delete()
                    return@withContext DownloadOutcome.Failed(
                        "Download tidak lengkap ($downloaded dari $total byte), coba lagi"
                    )
                }
                @Suppress("DEPRECATION")
                val archive = context.packageManager
                    .getPackageArchiveInfo(partial.absolutePath, 0)
                if (archive == null) {
                    partial.delete()
                    return@withContext DownloadOutcome.Failed(
                        "File update rusak, coba download lagi"
                    )
                }
                if (archive.packageName != context.packageName) {
                    partial.delete()
                    return@withContext DownloadOutcome.Failed(
                        "File update bukan Kadan, download dibatalkan"
                    )
                }

                apk.delete()
                if (!partial.renameTo(apk)) {
                    partial.copyTo(apk, overwrite = true)
                    partial.delete()
                }
                withContext(Dispatchers.Main) {
                    onProgress(
                        DownloadProgress(DownloadPhase.READY, downloaded, total, speed, 0L)
                    )
                }
                install(context, apk)
                DownloadOutcome.Ready(apk)
            } finally {
                conn.disconnect()
            }
        } catch (e: CancellationException) {
            File(context.cacheDir, "updates/kadan-${info.version}.apk.part").delete()
            throw e
        } catch (e: Exception) {
            File(context.cacheDir, "updates/kadan-${info.version}.apk.part").delete()
            DownloadOutcome.Failed(e.message ?: "Download update gagal")
        }
    }

    /** Buka installer sistem buat APK yang sudah terunduh + terverifikasi. */
    fun install(context: Context, apk: File) {
        val uri = FileProvider.getUriForFile(
            context, "${context.packageName}.fileprovider", apk
        )
        val install = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(install)
    }
}
