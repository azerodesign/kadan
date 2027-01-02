package com.azerostudio.kadan.update

import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.azerostudio.kadan.BuildConfig
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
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
    val sizeBytes: Long = 0L,
    val channel: ReleaseChannel = ReleaseChannel.STABLE,
    val sha256: String? = null,
    val versionCode: Int? = null
)

enum class ReleaseChannel(val label: String) {
    STABLE("Stable"), RC("Release Candidate"), SNAPSHOT("Snapshot");

    companion object {
        fun read(context: Context): ReleaseChannel = runCatching {
            valueOf(context.getSharedPreferences("kadan_updates", Context.MODE_PRIVATE)
                .getString("channel", STABLE.name) ?: STABLE.name)
        }.getOrDefault(STABLE)

        fun save(context: Context, channel: ReleaseChannel) {
            context.getSharedPreferences("kadan_updates", Context.MODE_PRIVATE).edit()
                .putString("channel", channel.name).apply()
        }

        /** Background checks are enabled by default; manual checks remain available when disabled. */
        fun automaticChecksEnabled(context: Context): Boolean = context
            .getSharedPreferences("kadan_updates", Context.MODE_PRIVATE)
            .getBoolean("automatic_checks", true)

        fun saveAutomaticChecks(context: Context, enabled: Boolean) {
            context.getSharedPreferences("kadan_updates", Context.MODE_PRIVATE).edit()
                .putBoolean("automatic_checks", enabled).apply()
        }
    }
}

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
    private const val RELEASES =
        "https://api.github.com/repos/azerodesign/kadan/releases?per_page=100"

    suspend fun check(
        context: Context,
        channel: ReleaseChannel = ReleaseChannel.read(context)
    ): UpdateResult = withContext(Dispatchers.IO) {
        try {
            val conn = (URL(RELEASES).openConnection() as HttpURLConnection).apply {
                connectTimeout = 10_000
                readTimeout = 10_000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "Kadan/${BuildConfig.VERSION_NAME}")
            }
            val releases = try {
                if (conn.responseCode != 200) {
                    return@withContext UpdateResult.Failed("GitHub balas ${conn.responseCode}")
                }
                org.json.JSONArray(conn.inputStream.bufferedReader().use { it.readText() })
            } finally {
                conn.disconnect()
            }
            val candidate = (0 until releases.length()).asSequence().mapNotNull { index ->
                val release = releases.optJSONObject(index) ?: return@mapNotNull null
                if (release.optBoolean("draft", true)) return@mapNotNull null
                val tag = release.optString("tag_name").removePrefix("v").trim()
                if (!eligible(tag, release.optBoolean("prerelease", true), channel) ||
                    !advances(tag, release.optString("body"), channel,
                        BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE)) return@mapNotNull null
                val assets = release.optJSONArray("assets") ?: return@mapNotNull null
                val apk = (0 until assets.length()).asSequence().mapNotNull { assets.optJSONObject(it) }
                    .firstOrNull { it.optString("name").endsWith(".apk", ignoreCase = true) }
                    ?: return@mapNotNull null
                val digest = apk.optString("digest").removePrefix("sha256:")
                    .takeIf { it.matches(Regex("(?i)[a-f0-9]{64}")) }
                    ?: Regex("(?i)sha-?256[^a-f0-9]*([a-f0-9]{64})")
                        .find(release.optString("body"))?.groupValues?.getOrNull(1)?.lowercase()
                AvailableUpdate(
                    version = tag,
                    apkUrl = apk.optString("browser_download_url"),
                    notes = release.optString("body"),
                    sizeBytes = apk.optLong("size", 0L),
                    channel = channel,
                    sha256 = digest,
                    versionCode = releaseCode(release.optString("body"))
                )
            }.filter { it.apkUrl.isNotBlank() }
                .maxWithOrNull { left, right ->
                    val byBuild = (left.versionCode ?: 0).compareTo(right.versionCode ?: 0)
                    if (byBuild != 0) byBuild else compareVersions(left.version, right.version)
                }
            if (candidate == null) UpdateResult.UpToDate else UpdateResult.Available(candidate.copy(notes = displayNotes(candidate.notes)))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            UpdateResult.Failed(e.message ?: "Tidak bisa cek update")
        }
    }

    // Preserve the original body for build and digest checks. Only format the selected version.
    internal fun displayNotes(body: String): String {
        val metadata = Regex("(?i)^(?:- )?(?:code|versionCode|versionName|size|sha-?256)\\s*[:=].*")
        val link = Regex("""\[([^\]]+)]\(https?://[^)]+\)""")
        return body.lineSequence().map { it.trim() }
            .filterNot(metadata::matches)
            .map { line -> link.replace(line.trimStart('#').trimStart()) { it.groupValues[1] }
                .replace("**", "").replace("`", "") }
            .joinToString("\n").trim()
    }

    private data class ParsedVersion(val numbers: List<Int>, val stage: Int, val stageNumber: Int)

    private fun parseVersion(value: String): ParsedVersion? {
        val match = Regex("^v?(\\d+(?:\\.\\d+)*)(?:-(snapshot|rc)\\.(\\d+))?$", RegexOption.IGNORE_CASE)
            .matchEntire(value.trim()) ?: return null
        val numbers = match.groupValues[1].split('.').map { it.toIntOrNull() ?: return null }
        val stage = when (match.groupValues[2].lowercase()) { "snapshot" -> 0; "rc" -> 1; else -> 2 }
        return ParsedVersion(numbers, stage, match.groupValues[3].toIntOrNull() ?: 0)
    }

    internal fun eligible(version: String, prerelease: Boolean, channel: ReleaseChannel): Boolean {
        val parsed = parseVersion(version) ?: return false
        return when (channel) {
            ReleaseChannel.STABLE -> !prerelease && parsed.stage == 2
            ReleaseChannel.RC -> parsed.stage == 1 && prerelease || parsed.stage == 2 && !prerelease
            ReleaseChannel.SNAPSHOT -> prerelease == (parsed.stage != 2)
        }
    }

    // Production releases carry an explicit Android build number. An opt-in
    // snapshot can follow stable on the same patch. Never offer a lower code.
    internal fun advances(tag: String, body: String, channel: ReleaseChannel,
                          current: String, installedCode: Int): Boolean {
        if (parseVersion(tag) == null) return false
        val code = releaseCode(body)
        if (code != null) return code > installedCode &&
            (channel == ReleaseChannel.SNAPSHOT || parseVersion(tag)!!.stage >=
                if (channel == ReleaseChannel.STABLE) 2 else 1)
        // Only legacy clients predating build metadata use semantic fallback.
        return installedCode < 76 && compareVersions(tag, current) > 0
    }

    internal fun releaseCode(body: String): Int? =
        Regex("(?im)^(?:- )?(?:versionCode|code)=([0-9]+)[ \t]*\r?$")
            .find(body)?.groupValues?.get(1)?.toIntOrNull()

    /** Numeric SemVer ordering with Snapshot < RC < Stable. */
    internal fun compareVersions(left: String, right: String): Int {
        val a = parseVersion(left) ?: return -1
        val b = parseVersion(right) ?: return 1
        for (i in 0 until maxOf(a.numbers.size, b.numbers.size)) {
            val av = a.numbers.getOrElse(i) { 0 }
            val bv = b.numbers.getOrElse(i) { 0 }
            if (av != bv) return av.compareTo(bv)
        }
        if (a.stage != b.stage) return a.stage.compareTo(b.stage)
        return a.stageNumber.compareTo(b.stageNumber)
    }

    internal fun isNewer(remote: String, local: String): Boolean = compareVersions(remote, local) > 0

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

            val dir = File(context.filesDir, "updates")
            fun allowed() = info.channel == ReleaseChannel.read(context) &&
                eligible(info.version, '-' in info.version, info.channel) &&
                info.apkUrl.startsWith("https://github.com/azerodesign/kadan/releases/download/")
            if (!allowed()) return@withContext DownloadOutcome.Failed("Periksa kembali kanal pembaruan.")
            val digest = info.sha256?.lowercase()?.takeIf { it.matches(Regex("[a-f0-9]{64}")) }
                ?: return@withContext DownloadOutcome.Failed("Bukti integritas APK belum tersedia. Periksa lagi nanti.")
            if (info.sizeBytes !in 1L..268435456L || info.versionCode == null)
                return@withContext DownloadOutcome.Failed("Informasi APK belum lengkap.")
            UpdateFiles.exclusive(dir, info.sizeBytes) { partial ->
            val apk = File(dir, "kadan-${info.versionCode}-$digest.apk")
                val conn = (URL(info.apkUrl).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 15_000
                    readTimeout = 30_000
                    instanceFollowRedirects = true
                    setRequestProperty("User-Agent", "Kadan/${BuildConfig.VERSION_NAME}")
                }
                try {
                    if (conn.responseCode != 200) {
                        return@exclusive DownloadOutcome.Failed(
                            "Server balas ${conn.responseCode} saat download"
                        )
                    }
                    // Content-Length dari respons final (setelah redirect GitHub);
                    // fallback ukuran asset dari API kalau server tidak kasih.
                    val total = conn.contentLengthLong.takeIf { it > 0 }
                        ?: info.sizeBytes.takeIf { it > 0 }
                        ?: -1L

                    if (info.sizeBytes > 0 && total != info.sizeBytes)
                        return@exclusive DownloadOutcome.Failed("Ukuran APK berubah. Periksa pembaruan lagi.")
                    UpdateFiles.requireSpace(dir.usableSpace, total.coerceAtLeast(0))
                    var downloaded = 0L
                    var lastEmitAt = 0L
                    var lastEmitPercent = -1
                    var speedWindowStart = android.os.SystemClock.elapsedRealtime()
                    var speedWindowBytes = 0L
                    var speed = 0L

                    // Progress SELALU dikirim di Main thread (v1.6.1): callback
                    // ini menulis state Compose, dan menulisnya dari thread IO
                    // bikin update gampang ter-coalesce/kehilangan frame —
                    // bar-nya kelihatan diam padahal download jalan. Di Main,
                    // tiap emit pasti jadi recompose di frame berikutnya.
                    suspend fun emit(phase: DownloadPhase, force: Boolean = false) {
                        val now = android.os.SystemClock.elapsedRealtime()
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
                                if (total > 0 && downloaded + read > total)
                                    return@exclusive DownloadOutcome.Failed("Ukuran APK tidak sesuai.")
                                output.write(buffer, 0, read)
                                downloaded += read

                                // Kecepatan: rata-rata bergerak per jendela ~500 ms,
                                // dihaluskan EMA biar angkanya tidak loncat-loncat.
                                val now = android.os.SystemClock.elapsedRealtime()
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
                            output.fd.sync()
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
                        return@exclusive DownloadOutcome.Failed(
                            "Download kosong, coba lagi"
                        )
                    }
                    if (total > 0 && downloaded != total) {
                        partial.delete()
                        return@exclusive DownloadOutcome.Failed(
                            "Download tidak lengkap ($downloaded dari $total byte), coba lagi"
                        )
                    }
                    if (sha256(partial) != digest) {
                        partial.delete()
                        return@exclusive DownloadOutcome.Failed("Checksum SHA-256 APK tidak cocok")
                    }
                    @Suppress("DEPRECATION")
                    val archive = context.packageManager
                        .getPackageArchiveInfo(
                            partial.absolutePath,
                            PackageManager.GET_SIGNING_CERTIFICATES or PackageManager.GET_SIGNATURES
                        )
                    if (archive == null) {
                        partial.delete()
                        return@exclusive DownloadOutcome.Failed(
                            "File update rusak, coba download lagi"
                        )
                    }
                    if (archive.packageName != context.packageName) {
                        partial.delete()
                        return@exclusive DownloadOutcome.Failed(
                            "File update bukan Kadan, download dibatalkan"
                        )
                    }
                    val archiveCode = if (Build.VERSION.SDK_INT >= 28) archive.longVersionCode else archive.versionCode.toLong()
                    if (archiveCode <= BuildConfig.VERSION_CODE.toLong() ||
                        archiveCode != info.versionCode.toLong()) {
                        partial.delete()
                        return@exclusive DownloadOutcome.Failed("versionCode APK bukan versi lebih baru")
                    }
                    if (archive.versionName?.removePrefix("v") != info.version.removePrefix("v")) {
                        partial.delete()
                        return@exclusive DownloadOutcome.Failed("Versi APK tidak cocok dengan metadata release")
                    }
                    @Suppress("DEPRECATION")
                    val installed = context.packageManager.getPackageInfo(
                        context.packageName,
                        PackageManager.GET_SIGNING_CERTIFICATES or PackageManager.GET_SIGNATURES
                    )
                    if (signerDigests(installed) != signerDigests(archive) ||
                        signerDigests(archive) != setOf("13c191350bfaa8f3dda238a327952a2552ceeca2c175374a323218bee6184c20")) {
                        partial.delete()
                        return@exclusive DownloadOutcome.Failed("Sertifikat penanda APK tidak cocok dengan instalasi Kadan")
                    }

                    if (!allowed()) return@exclusive DownloadOutcome.Failed("Kanal berubah. Periksa pembaruan lagi.")
                    UpdateFiles.commit(partial, apk, downloaded)
                    withContext(Dispatchers.Main) {
                        onProgress(
                            DownloadProgress(DownloadPhase.READY, downloaded, total, speed, 0L)
                        )
                    }
                    currentCoroutineContext().ensureActive()
                    install(context, apk, info, true)
                    DownloadOutcome.Ready(apk)
                } finally {
                    conn.disconnect()
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: UpdateFiles.Busy) {
            DownloadOutcome.Failed("Unduhan lain sedang berjalan.")
        } catch (_: UpdateFiles.Full) {
            DownloadOutcome.Failed("Ruang penyimpanan tidak cukup. Kosongkan ruang lalu coba lagi.")
        } catch (_: java.net.SocketTimeoutException) {
            DownloadOutcome.Failed("Koneksi terputus. Coba lagi saat jaringan stabil.")
        } catch (_: Exception) {
            DownloadOutcome.Failed("Unduhan gagal. Periksa jaringan dan ruang penyimpanan, lalu coba lagi.")
        }
    }

    /** Buka installer sistem buat APK yang sudah terunduh + terverifikasi. */
    internal suspend fun install(context: Context, apk: File, info: AvailableUpdate, session:Boolean=false) = withContext(Dispatchers.IO) {
        val digest = requireNotNull(info.sha256).lowercase()
        require(digest.matches(Regex("[a-f0-9]{64}")))
        require(apk.canonicalFile == File(context.filesDir, "updates/kadan-${info.versionCode}-$digest.apk"))
        val resolver = context.contentResolver
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", apk)
        // Verify exactly what a package installer will read, including retries.
        requireNotNull(resolver.openFileDescriptor(uri, "r")).use {
            require(it.statSize == info.sizeBytes)
        }
        check(info.channel == ReleaseChannel.read(context))
        if(session){
            InstallSession.stage(context,uri,info.sizeBytes,digest)
            return@withContext
        }
        requireNotNull(resolver.openInputStream(uri)).use {
            UpdateFiles.verifyStream(it, info.sizeBytes, digest)
        }
        withContext(Dispatchers.Main) {
            check(info.channel == ReleaseChannel.read(context))
            context.startActivity(Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                clipData = android.content.ClipData.newRawUri("Kadan APK", uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            })
        }
    }

    @Suppress("DEPRECATION")
    private fun signerDigests(info: PackageInfo): Set<String> {
        @Suppress("DEPRECATION")
        val signatures = if (Build.VERSION.SDK_INT >= 28) info.signingInfo?.apkContentsSigners else info.signatures
        return signatures.orEmpty().map { sha256(it.toByteArray()) }.toSet()
    }

    private fun sha256(file: File): String = file.inputStream().use { input ->
        val digest = MessageDigest.getInstance("SHA-256")
        val buffer = ByteArray(64 * 1024)
        while (true) {
            val count = input.read(buffer)
            if (count < 0) break
            digest.update(buffer, 0, count)
        }
        digest.digest().joinToString("") { "%02x".format(it) }
    }

    private fun sha256(bytes: ByteArray): String = MessageDigest.getInstance("SHA-256")
        .digest(bytes).joinToString("") { "%02x".format(it) }
}
