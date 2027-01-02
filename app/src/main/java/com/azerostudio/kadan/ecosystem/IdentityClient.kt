package com.azerostudio.kadan.ecosystem

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.AtomicFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONObject
import java.io.File
import java.net.URL
import java.security.KeyStore
import javax.crypto.Cipher
import android.security.keystore.KeyPermanentlyInvalidatedException
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.net.ssl.HttpsURLConnection

private const val alias="kadan.identity.v1"
private val serial=Mutex()
private val allowed=setOf("__Host-kadan-access","__Host-kadan-refresh","__Host-kadan-pending")

/** Store only host-scoped cookie values. The AndroidKeyStore key never leaves the device. */
private class IdentityVault(context:Context) {
    private val file=AtomicFile(File(context.noBackupFilesDir,alias))
    private fun key():SecretKey {
        val keys=KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        return keys.getKey(alias,null) as? SecretKey ?: KeyGenerator.getInstance("AES","AndroidKeyStore").apply {
            init(KeyGenParameterSpec.Builder(alias,KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setKeySize(256).setBlockModes("GCM").setEncryptionPaddings("NoPadding").build())
        }.generateKey()
    }
    fun read():JSONObject {
        if(!file.baseFile.exists()) return JSONObject()
        return try {
            val data=file.readFully()
            if (data.size < 28) { file.delete(); return JSONObject() }
            val cipher=Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE,key(),GCMParameterSpec(128,data,0,12))
            JSONObject(String(cipher.doFinal(data,12,data.size-12),Charsets.UTF_8))
        } catch (_:KeyPermanentlyInvalidatedException) {
            file.delete()
            KeyStore.getInstance("AndroidKeyStore").apply { load(null); deleteEntry(alias) }
            JSONObject()
        } catch (_:javax.crypto.AEADBadTagException) { file.delete(); JSONObject() }
    }
    fun write(jar:JSONObject) {
        if(jar.length()==0){ file.delete();return }
        val cipher=Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE,key())
        require(cipher.iv.size==12)
        val bytes=cipher.iv+cipher.doFinal(jar.toString().toByteArray())
        val out=file.startWrite()
        try {out.write(bytes);file.finishWrite(out)}catch(e:Exception){file.failWrite(out);throw e}
    }
}

internal fun expireCookies(jar:JSONObject, now:Long):Boolean {
    var changed=false
    for(name in allowed) if(jar.has(name) && now >= jar.optLong(name+".until",0)) {
        jar.remove(name);jar.remove(name+".until")
        changed=true
    }
    return changed
}

internal fun applyCookies(jar:JSONObject,headers:List<String>,now:Long=System.currentTimeMillis()) {
    for(line in headers) {
        val name=line.substringBefore('=')
        if(name !in allowed) continue
        val value=line.substringAfter('=').substringBefore(';')
        val limit=if(name.endsWith("-pending"))600L else 2592000L
        val age=line.split(';').map{it.trim()}.firstOrNull{it.startsWith("Max-Age=",true)}
            ?.substringAfter('=')?.toLongOrNull()?.coerceIn(0,limit)?:limit
        if(value.isEmpty()||age==0L) {
            jar.remove(name); jar.remove(name+".until")
        } else if(value.length<=8192 && value.all { it.code in 33..126 }) {
            jar.put(name,value).put(name+".until",now+age*1000L)
        }
    }
}

internal class IdentityClient(context:Context) {
    private val app=context.applicationContext
    private val vault=IdentityVault(app)
    /** Send only the short-lived bearer to the same Supabase Auth project. No cookie forwarding. */
    suspend fun league(req:JSONObject):JSONObject=withContext(Dispatchers.IO){
        val key=com.azerostudio.kadan.BuildConfig.COMMUNITY_KEY
        if(!Features.league || key.isBlank())return@withContext JSONObject().put("error","unavailable")
        for(attempt in 0..1){
            val result=serial.withLock {
                val token=vault.read().optString("__Host-kadan-access")
                if(token.isEmpty())return@withLock null
                val conn=URL("https://iwqeuwgmmflqeiuaffdr.supabase.co/rest/v1/rpc/kadan_league_v1").openConnection() as HttpsURLConnection
                try{
                    conn.instanceFollowRedirects=false
                    conn.connectTimeout=8500;conn.readTimeout=15000
                    conn.requestMethod="POST";conn.doOutput=true;conn.useCaches=false
                    conn.setRequestProperty("Content-Type","application/json")
                    conn.setRequestProperty("apikey",key)
                    conn.setRequestProperty("Authorization","Bearer $token")
                    conn.outputStream.use{it.write(JSONObject().put("req",req).toString().toByteArray())}
                    when(conn.responseCode){
                        200->JSONObject(conn.inputStream.bufferedReader().use{it.readText()})
                        401,403->null
                        else->JSONObject().put("error","unavailable")
                    }
                }catch(e:java.io.IOException){JSONObject().put("error","offline")}
                finally{conn.disconnect()}
            }
            if(result!=null)return@withContext result
            if(attempt==0 && request("read").optJSONObject("profile")?.optString("id")!=req.optString("account"))break
        }
        JSONObject().put("error","expired")
    }

    suspend fun request(op:String,body:JSONObject=JSONObject()):JSONObject=withContext(Dispatchers.IO) {
        serial.withLock {
            try {
                // Suspend scheduled cloud work at an account boundary, including failed/offline sign-out.
                if(Features.sync && op in setOf("logout","delete","revoke","verify")){
                    LeagueClient.forget(app)
                    for(job in listOf(CloudJob.SYNC, CloudJob.BACKUP))CloudJob.schedule(app,"",job,false)
                }
                val jar=vault.read()
                if(expireCookies(jar,System.currentTimeMillis()))vault.write(jar)
                if(op=="read"&&jar.length()==0) return@withLock JSONObject()
                val connection=URL("https://kadan.my.id/api/identity").openConnection() as HttpsURLConnection
                try {
                    connection.apply {
                        instanceFollowRedirects=false
                        connectTimeout=10000;readTimeout=30000;useCaches=false
                        requestMethod="POST";doOutput=true
                        setRequestProperty("Content-Type","application/json")
                        setRequestProperty("X-Kadan-Client","android")
                        if(jar.length()>0)setRequestProperty("Cookie",allowed.filter(jar::has).joinToString("; ") { it+"="+jar.getString(it) })
                        outputStream.use{it.write(body.put("op",op).toString().toByteArray())}
                    }
                    val status=connection.responseCode
                    val headers=connection.headerFields.entries.filter{it.key.equals("Set-Cookie",true)}.flatMap{it.value}
                    if(headers.isNotEmpty()) {applyCookies(jar,headers);vault.write(jar)}
                    val stream=if(status in 200..299)connection.inputStream else connection.errorStream
                    JSONObject(requireNotNull(stream).bufferedReader().use{it.readText()})
                } finally { connection.disconnect() }
            } catch(e:kotlinx.coroutines.CancellationException){ throw e }
            catch(_:Exception){JSONObject().put("error","offline")}
        }
    }
}
