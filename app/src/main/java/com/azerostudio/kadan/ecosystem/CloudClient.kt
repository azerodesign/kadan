package com.azerostudio.kadan.ecosystem

import android.app.job.*
import android.content.*
import android.os.PersistableBundle
import com.azerostudio.kadan.BuildConfig
import com.azerostudio.kadan.data.KadanDatabase
import java.io.File
import kotlinx.coroutines.*
import org.json.JSONObject

/** Account and installation are scoped separately from telemetry. No serial number or Android ID. */
internal class CloudClient(private val ctx:Context,val owner:String){
    private val api=IdentityClient(ctx)
    val engine=CloudEngine(ctx,KadanDatabase.get(ctx),owner,CloudTransport { request ->
        check(Features.sync)
        api.request("cloud",JSONObject().put("request",request))
    },CloudPreferences(ctx))
    suspend fun call(action:String,query:JSONObject=JSONObject())=engine.call(query.put("action",action))
    suspend fun connect():JSONObject {
        val installation=withContext(Dispatchers.IO) {
            val f=File(ctx.noBackupFilesDir,"cloud-install-v1")
            synchronized(CloudClient::class.java){
                if(!f.exists())f.writeText(uid())
                f.readText()
            }
        }
        return call("connect",JSONObject().put("platform","android").put("installation",installation)
            .put("build",BuildConfig.VERSION_NAME).put("label","Android"))
    }
}

class CloudJob:JobService(){
    private val running=mutableMapOf<Int,Job>()
    override fun onStartJob(params:JobParameters):Boolean {
        if(!Features.sync)return false
        val owner=params.extras.getString("owner")?:return false
        val key=params.jobId
        if(key !in setOf(SYNC,BACKUP) || running[key]?.isActive==true)return false
        running[key]=CoroutineScope(Dispatchers.Main+SupervisorJob()).launch{
            var retry=false
            try {
                val actual=IdentityClient(applicationContext).request("read")
                if(actual.optString("error")=="offline")throw CloudFailure("offline")
                if(actual.optJSONObject("profile")?.optString("id")!=owner){
                    schedule(applicationContext,owner,params.jobId,false)
                    return@launch
                }
                val client=CloudClient(applicationContext,owner)
                client.call("devices")
                if(params.jobId==BACKUP)client.engine.backup()
                else if(client.engine.enabled()){client.engine.sync();LeagueClient.refresh(applicationContext)}
            } catch(e:CancellationException){throw e}
            catch(e:CloudFailure){retry=e.reason=="offline"}
            catch(_:Exception){retry=false}
            finally{
                if(running[key]===coroutineContext[Job])running.remove(key)
                if(isActive)jobFinished(params,retry)
            }
        }
        return true
    }
    override fun onStopJob(params:JobParameters):Boolean{running.remove(params.jobId)?.cancel();return false}
    companion object {
        const val SYNC=3249201
        const val BACKUP=3249202
        fun active(ctx:Context,owner:String,id:Int)=ctx.getSystemService(JobScheduler::class.java)
            ?.getPendingJob(id)?.extras?.getString("owner")==owner
        fun schedule(ctx:Context,owner:String,id:Int,enable:Boolean){
            val scheduler=checkNotNull(ctx.getSystemService(JobScheduler::class.java))
            if(!enable){scheduler.cancel(id);return}
            check(Features.sync)
            val info=JobInfo.Builder(id,ComponentName(ctx,CloudJob::class.java))
                .setExtras(PersistableBundle().apply{putString("owner",owner)})
                .setPersisted(true).setRequiresBatteryNotLow(true)
                .setRequiredNetworkType(if(id==BACKUP)JobInfo.NETWORK_TYPE_UNMETERED else JobInfo.NETWORK_TYPE_ANY)
                .setPeriodic(if(id==BACKUP)86400000L else 3600000L)
                .setBackoffCriteria(60000L,JobInfo.BACKOFF_POLICY_EXPONENTIAL).build()
            check(scheduler.schedule(info)==JobScheduler.RESULT_SUCCESS)
        }
    }
}
