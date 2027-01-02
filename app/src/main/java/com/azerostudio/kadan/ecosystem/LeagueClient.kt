package com.azerostudio.kadan.ecosystem

import android.content.Context
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONObject

/** The client can request a receipt. Only PostgreSQL issues points. */
internal object LeagueClient {
    val revisions=kotlinx.coroutines.flow.MutableStateFlow(0L)
    fun refresh(c:Context){ if(Features.league && owner(c)!=null) revisions.value++ }
    private val jobs=CoroutineScope(SupervisorJob()+Dispatchers.IO)
    private val serial=Mutex()
    private fun prefs(c:Context)=c.getSharedPreferences("league_v1",0)
    fun forget(c:Context){prefs(c).edit().clear().apply();revisions.value++}
    fun owner(c:Context)=prefs(c).getString("owner",null)
    fun pending(c:Context)=prefs(c).getBoolean("pending",false)
    suspend fun call(c:Context,user:String,action:String,fields:JSONObject=JSONObject()):JSONObject {
        check(Features.league)
        val req=fields.put("action",action).put("version",1).put("account",user)
        return try { IdentityClient(c).league(req) }
        catch(e:CancellationException){throw e}
        catch(_:Exception){JSONObject().put("error","offline")}
    }
    suspend fun load(c:Context,user:String,action:String,fields:JSONObject):JSONObject=serial.withLock {
        if(pending(c) && owner(c)==user && action!="leave") settle(c,user)
        val answer=call(c,user,action,fields)
        if(answer.has("active")){
            if(owner(c)!=null && (owner(c)!=user || !answer.getBoolean("active"))) forget(c)
            if(answer.getBoolean("active")) prefs(c).edit().putString("owner",user).apply()
        }
        answer
    }
    fun start(c:Context,seconds:Int){
        if(!Features.league || seconds<1500)return
        val u=owner(c)?:return
        jobs.launch { serial.withLock {
            if(u!=owner(c))return@withLock
            if(pending(c))settle(c,u)
            if(pending(c))return@withLock
            val generation=java.util.UUID.randomUUID().toString()
            prefs(c).edit().putString("session",generation).remove("ticket").apply()
            val ticket=call(c,u,"begin").optString("ticket")
            if(u==owner(c) && prefs(c).getString("session",null)==generation && ticket.isNotEmpty())
                prefs(c).edit().putString("ticket",ticket).apply()
        }}
    }
    private suspend fun settle(c:Context,u:String){
        val key=prefs(c).getString("ticket",null)?:return
        val result=call(c,u,"finish",JSONObject().put("ticket",key))
        if(owner(c)==u && (result.has("xp") || result.optString("error")=="expired"))
            prefs(c).edit().remove("ticket").remove("pending").remove("session").apply()
    }
    fun end(c:Context,completed:Boolean){
        val u=owner(c)?:return
        jobs.launch {serial.withLock {
            if(u!=owner(c) || pending(c))return@withLock
            val ticket=prefs(c).getString("ticket",null)?:return@withLock
            if(!completed){
                prefs(c).edit().remove("ticket").remove("session").apply()
                call(c,u,"cancel",JSONObject().put("ticket",ticket))
            } else {
                prefs(c).edit().putBoolean("pending",true).apply()
                settle(c,u)
                refresh(c)
            }
        }}
    }
}
