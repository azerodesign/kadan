package com.azerostudio.kadan.community

import android.content.Context
import android.util.AtomicFile
import com.azerostudio.kadan.BuildConfig
import java.io.File
import java.net.URL
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.UUID
import javax.net.ssl.HttpsURLConnection
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONObject

internal interface CommunityApi {
    fun heartbeat(id: String, secret: String, version: String)
    fun erase(id: String, secret: String): Boolean
    fun stats(): JSONObject
}

internal class SupabaseCommunity(private val key: String) : CommunityApi {
    private fun post(method: String, body: JSONObject): String {
        check(key.isNotBlank())
        val url = "https://iwqeuwgmmflqeiuaffdr.supabase.co/rest/v1/rpc/kadan_$method"
        val conn = URL(url).openConnection() as HttpsURLConnection
        try {
            conn.instanceFollowRedirects = false
            conn.connectTimeout = 4000
            conn.readTimeout = 6000
            conn.requestMethod = "POST"
            conn.setRequestProperty("apikey", key)
            conn.setRequestProperty("Content-Type", "application/json")
            conn.doOutput = true
            val bytes = body.toString().toByteArray()
            conn.setFixedLengthStreamingMode(bytes.size)
            conn.outputStream.use { it.write(bytes) }
            check(conn.responseCode == 200)
            return conn.inputStream.bufferedReader().use { it.readText().trim() }
        } finally {
            conn.disconnect()
        }
    }

    private fun identity(id: String, secret: String) =
        JSONObject().put("p_id", id).put("p_secret", secret)

    override fun heartbeat(id: String, secret: String, version: String) {
        val channel = version.substringAfter('-', "stable").substringBefore('.')
        post("heartbeat", identity(id, secret).put("p_version", version).put("p_channel", channel))
    }

    override fun erase(id: String, secret: String) = post("erase", identity(id, secret)) == "true"
    override fun stats() = JSONObject(post("stats", JSONObject()))
}

internal data class Consent(val enabled: Boolean = false, val canErase: Boolean = false)
internal data class CommunityReport(val status: String, val data: JSONObject? = null)

internal class ActivityStore(dir: File, private val api: CommunityApi) {
    private val file = AtomicFile(File(dir, "community-v1.json"))
    private fun read() = if (file.baseFile.exists()) JSONObject(String(file.readFully())) else JSONObject()

    private fun save(state: JSONObject) {
        val stream = file.startWrite()
        try {
            stream.write(state.toString().toByteArray())
            file.finishWrite(stream)
        } catch (e: Exception) {
            file.failWrite(stream)
            throw e
        }
    }

    fun consent(): Consent = read().let { Consent(it.optBoolean("enabled"), it.has("id")) }

    fun enable(value: Boolean) {
        val state = read()
        if (value && !state.has("id")) {
            state.put("id", UUID.randomUUID().toString()).put("secret", UUID.randomUUID().toString())
        }
        save(state.put("enabled", value))
    }

    fun record(day: LocalDate) {
        val state = read()
        if (!state.optBoolean("enabled") || day.toString() <= state.optString("day")) return
        // Reserve before IO. A timeout must not trigger retries on every touch.
        save(state.put("day", day.toString()))
        api.heartbeat(state.getString("id"), state.getString("secret"), BuildConfig.VERSION_NAME)
    }

    fun erase() {
        enable(false)
        val state = read()
        check(api.erase(state.getString("id"), state.getString("secret")))
        save(JSONObject().put("day", state.optString("day")))
    }
}

internal object Telemetry {
    private val api = SupabaseCommunity(BuildConfig.COMMUNITY_KEY)
    val configured get() = BuildConfig.COMMUNITY_KEY.isNotEmpty()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val lock = Mutex()
    @Volatile private var checked: LocalDate? = null

    private suspend fun <T> access(context: Context, block: ActivityStore.() -> T): T =
        withContext(Dispatchers.IO) {
            lock.withLock { ActivityStore(context.noBackupFilesDir, api).block() }
        }

    fun used(context: Context) {
        if (!configured) return
        val day = LocalDate.now(ZoneOffset.UTC)
        if (day == checked) return
        checked = day
        val app = context.applicationContext
        scope.launch { runCatching { access(app) { record(day) } } }
    }

    suspend fun consent(context: Context) = access(context) { consent() }
    suspend fun change(context: Context, enabled: Boolean?, eraseData: Boolean = false) {
        access(context) {
            if (eraseData) erase() else enable(requireNotNull(enabled))
        }
        if (enabled == true) {
            checked = null
            used(context)
        }
    }

    suspend fun report(context: Context, force: Boolean) = withContext(Dispatchers.IO) {
        if (!configured) return@withContext CommunityReport("Aktivitas komunitas belum tersedia")
        val cache = File(context.cacheDir, "community-stats.json")
        val previous = runCatching { JSONObject(cache.readText()) }.getOrNull()
        if (!force && previous != null && System.currentTimeMillis() - cache.lastModified() in 0L..900_000L)
            return@withContext CommunityReport("Data tersimpan · belum diperbarui", previous)
        try {
            val fresh = api.stats()
            check(fresh.getJSONArray("days").length() == 30)
            runCatching { cache.writeText(fresh.toString()) }
            CommunityReport("Terhubung", fresh)
        } catch (_: Exception) {
            CommunityReport(if (previous == null) "Layanan belum dapat dijangkau" else "Offline · data terakhir", previous)
        }
    }
}
