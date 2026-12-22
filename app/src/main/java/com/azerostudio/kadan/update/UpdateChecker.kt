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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

/**
 * In-app update (v1.5.4): checks the latest GitHub Release of
 * azerodesign/kadan, compares its tag with this build's version, and
 * when a newer APK asset exists, downloads it and hands it to the
 * system installer. No silent installs — Android always asks the user.
 */
data class AvailableUpdate(val version: String, val apkUrl: String, val notes: String)

sealed interface UpdateResult {
    data class Available(val info: AvailableUpdate) : UpdateResult
    data object UpToDate : UpdateResult
    data class Failed(val message: String) : UpdateResult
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
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val a = assets.getJSONObject(i)
                    if (a.optString("name").endsWith(".apk", ignoreCase = true)) {
                        apkUrl = a.optString("browser_download_url")
                        break
                    }
                }
            }
            when {
                tag.isBlank() || apkUrl.isBlank() ->
                    UpdateResult.Failed("Release terbaru belum ada APK-nya")
                isNewer(tag, BuildConfig.VERSION_NAME) ->
                    UpdateResult.Available(AvailableUpdate(tag, apkUrl, json.optString("body")))
                else -> UpdateResult.UpToDate
            }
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

    suspend fun downloadAndInstall(
        context: Context,
        info: AvailableUpdate,
        onProgress: (fraction: Float, downloaded: Long, total: Long) -> Unit = { _, _, _ -> }
    ): String? =
        withContext(Dispatchers.IO) {
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
                    !context.packageManager.canRequestPackageInstalls()
                ) {
                    val settings = Intent(
                        Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                        Uri.parse("package:${context.packageName}")
                    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(settings)
                    return@withContext "Izinkan Kadan install aplikasi dulu, lalu tekan update lagi"
                }
                val dir = File(context.cacheDir, "updates").apply { mkdirs() }
                val apk = File(dir, "kadan-${info.version}.apk")
                val conn = (URL(info.apkUrl).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 15_000
                    readTimeout = 30_000
                    setRequestProperty("User-Agent", "Kadan/${BuildConfig.VERSION_NAME}")
                }
                val total = conn.contentLengthLong
                var downloaded = 0L
                conn.inputStream.use { input ->
                    apk.outputStream().use { output ->
                        val buffer = ByteArray(64 * 1024)
                        while (true) {
                            val read = input.read(buffer)
                            if (read < 0) break
                            output.write(buffer, 0, read)
                            downloaded += read
                            val fraction = if (total > 0) downloaded.toFloat() / total else -1f
                            onProgress(fraction, downloaded, total)
                        }
                    }
                }
                val uri = FileProvider.getUriForFile(
                    context, "${context.packageName}.fileprovider", apk
                )
                val install = Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(uri, "application/vnd.android.package-archive")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(install)
                null
            } catch (e: Exception) {
                e.message ?: "Download update gagal"
            }
        }
}
