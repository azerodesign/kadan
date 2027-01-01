package com.azerostudio.kadan.ecosystem

import android.content.Context
import androidx.room.withTransaction
import com.azerostudio.kadan.data.*
import com.azerostudio.kadan.notifications.ReminderScheduler
import com.azerostudio.kadan.widget.KadanWidgetProvider
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.UUID

internal fun interface CloudTransport { suspend fun post(request:JSONObject):JSONObject }
internal class CloudFailure(val reason:String):IOException()

/** Private staging client. No background work or file writes before explicit consent. */
internal class CloudEngine(private val ctx:Context,private val db:KadanDatabase,private val owner:String,
                           private val transport:CloudTransport,private val preferences:CloudPreferences?=null) {
    private companion object { val serial=Mutex() }
    private val media=CloudMedia(ctx,::call)
    private val sql get()=db.openHelper.writableDatabase

    init{UUID.fromString(owner)}
    private fun state():JSONObject {
        sql.execSQL("CREATE TABLE IF NOT EXISTS kadan_exchange_v1(singleton INTEGER PRIMARY KEY CHECK(singleton=1),state TEXT NOT NULL)")
        return sql.query("SELECT state FROM kadan_exchange_v1 WHERE singleton=1").use {
            if(it.moveToFirst())JSONObject(it.getString(0)) else JSONObject()
        }.also{if(it.has("owner") && it.getString("owner")!=owner)throw AccountMismatch()}
    }
    private fun store(s:JSONObject) {
        val value=s.toString()
        require(value.toByteArray().size<1500000)
        sql.execSQL("INSERT OR REPLACE INTO kadan_exchange_v1(singleton,state) VALUES(1,?)",arrayOf(value))
    }
    private suspend fun rows()=db.taskDao().getAll().map{it.row()}+
        db.noteDao().getAll().map(media::row)+db.customCategoryDao().observeAll().first().map{it.row()}+
        preferences?.rows().orEmpty()

    private suspend fun project(){
        val queue=db.withTransaction{state().optJSONObject("projection")}?:return
        checkNotNull(preferences).project(queue)
        db.withTransaction{val s=state();s.remove("projection");store(s)}
    }

    suspend fun call(data:JSONObject):JSONObject {
        val request=data.put("schema",1).put("account",owner)
        require(request.toString().toByteArray().size<900000)
        val response=transport.post(request)
        if(response.has("error"))throw CloudFailure(response.getString("error"))
        return response
    }

    suspend fun review():Pair<Int,Long>{
        val n=db.withTransaction{state();rows().size}
        val incoming=call(JSONObject().put("action","exchange").put("cursor",0).put("changes",JSONArray()))
        return n to incoming.getLong("head")
    }

    private suspend fun checkpoint(data:List<LocalRow>) {
        media.pin(data.map{it.body})
        val value=Recovery.point(data).toString()
        require(value.toByteArray().size<=16*1024*1024)
        val file=localFile()
        val stream=file.startWrite()
        try {stream.write(value.toByteArray());file.finishWrite(stream)}
        catch(e:Exception){file.failWrite(stream);throw e}
        require(file.readFully().contentEquals(value.toByteArray()))
    }

    suspend fun enable()=withContext(Dispatchers.IO){serial.withLock{
        db.withTransaction{
            val s=state()
            if(!s.optBoolean("enabled"))checkpoint(rows())
            if(!s.has("owner")){
                Exchange(owner,s)
                s.put("initial",true)
            }
            store(s.put("enabled",true))
        }
    }}
    suspend fun enabled()=db.withTransaction{state().optBoolean("enabled")}
    suspend fun disable()=serial.withLock{db.withTransaction{store(state().put("enabled",false))}}

    private suspend fun apply(kind:String,key:String?,body:JSONObject?,after:MutableList<()->Unit>,state:JSONObject):String {
        if(kind=="streak" || kind=="preference"){
            val name=checkNotNull(preferences).stage(state,kind,body)
            if(key!=null && key!=name)throw InvalidSnapshot()
            return name
        }
        val id=key?.substringAfter(':')?.toLong()?:0L
        val local=when(kind){
            "task"->{
                val dao=db.taskDao()
                val current=dao.getById(id)
                if(body==null){
                    dao.delete(current?:throw Conflict())
                    after.add{ReminderScheduler.cancelDue(ctx,id)}
                    id
                } else {
                    val item=body.task(id)
                    if(current==null && dao.getAll().any{it.title==item.title && it.dueDate==item.dueDate &&
                            it.dueTimeMinutes==item.dueTimeMinutes})throw Conflict()
                    val actual=if(current==null)dao.insert(item) else {dao.update(item);id}
                    after.add{
                        ReminderScheduler.cancelDue(ctx,actual)
                        if(!item.isDone)ReminderScheduler.scheduleDue(ctx,item.copy(id=actual))
                    }
                    actual
                }
            }
            "note"->{
                val dao=db.noteDao()
                val current=dao.getById(id)
                if(body==null){
                    dao.delete(current?:throw Conflict())
                    after.add{ReminderScheduler.cancelNoteReminder(ctx,id)}
                    id
                } else {
                    val item=media.note(body,id)
                    if(dao.findByTitle(item.title)?.id?.let{it!=id}==true)throw Conflict()
                    val actual=if(current==null)dao.insert(item) else {dao.update(item);id}
                    after.add{
                        ReminderScheduler.cancelNoteReminder(ctx,actual)
                        if(item.reminderAt>System.currentTimeMillis() && item.trashedAt==0L)
                            ReminderScheduler.scheduleNoteReminder(ctx,item.copy(id=actual))
                    }
                    actual
                }
            }
            "category"->{
                val item=body?.category(id)?:throw Conflict()
                val dao=db.customCategoryDao()
                if(id!=0L || dao.observeAll().first().any{it.label.equals(item.label,true)})throw Conflict()
                dao.insert(item)
            }
            else->throw InvalidSnapshot()
        }
        return "$kind:$local"
    }

    suspend fun sync(preserveBoth:Boolean=false)=withContext(Dispatchers.IO){serial.withLock{
        project()
        if(preserveBoth)db.withTransaction{check(state().optBoolean("enabled"));checkpoint(rows())}
        repeat(32){
            val pending=db.withTransaction{
                val s=state()
                check(s.optBoolean("enabled"))
                val x=Exchange(owner,s)
                // Pull before assigning new IDs. Identical records on another device share the same ID.
                val batch=x.prepare(rows(),s.optBoolean("initial") || s.optBoolean("recovering"))
                media.pin(batch.getJSONArray("changes").objects().mapNotNull{it.optJSONObject("body")})
                store(s)
                batch
            }
            media.transfer(pending.getJSONArray("changes").objects().mapNotNull{it.optJSONObject("body")},true)
            val response=call(pending)
            media.transfer(response.getJSONArray("rows").objects().mapNotNull{it.optJSONObject("body")},false)
            val after=mutableListOf<()->Unit>()
            val again=db.withTransaction{
                val s=state()
                check(s.optBoolean("enabled"))
                val x=Exchange(owner,s)
                val more=x.accept(response,rows(),preserveBoth){kind,key,body->apply(kind,key,body,after,s)}
                val initial=s.optBoolean("initial")
                if(initial && !more)s.remove("initial")
                store(s)
                more || initial || s.has("projection") || x.prepare(rows()).getJSONArray("changes").length()>0
            }
            project()
            after.forEach{it()}
            if(after.isNotEmpty())KadanWidgetProvider.requestUpdate(ctx)
            if(!again)return@withLock
        }
        throw CloudFailure("pending")
    }}

    suspend fun backup()=withContext(Dispatchers.IO){serial.withLock{
        project()
        val point=db.withTransaction{
            val s=state()
            if(!s.has("owner")){
                Exchange(owner,s)
                store(s.put("initial",true))
            }
            Recovery.point(rows())
        }
        media.transfer(Recovery.decode(point).map{it.body},true)
        call(point.put("action","backup"))
    }}

    private fun localFile()=android.util.AtomicFile(java.io.File(ctx.noBackupFilesDir,"recovery-$owner.json"))

    suspend fun recoveryPoint():JSONObject?=withContext(Dispatchers.IO){serial.withLock{
        db.withTransaction{state()}
        val file=localFile()
        if(!file.baseFile.isFile)return@withLock null
        val point=JSONObject(String(file.readFully()))
        val entries=Recovery.decode(point)
        JSONObject().put("id",point.getString("id")).put("hash",point.getString("hash"))
            .put("local",true).put("entries",entries.size).put("time",file.baseFile.lastModified())
    }}

    suspend fun restore(id:String,hash:String,confirm:Boolean,localOnly:Boolean=false):Int=withContext(Dispatchers.IO){serial.withLock{
        project()
        val point=if(localOnly)JSONObject(String(localFile().readFully()))
            else call(JSONObject().put("action","restore").put("id",id))
        require(point.getString("id")==id && point.getString("hash")==hash)
        val data=Recovery.decode(point)
        db.withTransaction{state()}
        if(confirm && !localOnly)media.transfer(data.map{it.body},false)
        val after=mutableListOf<()->Unit>()
        val n=db.withTransaction{
            val s=state()
            if(s.has("pending"))throw Conflict()
            val local=rows()
            val present=local.map{it.hash}.toMutableSet()
            // Reserve names for this whole batch, including rows not yet inserted.
            val titles=local.filter{it.kind=="note"}.map{it.body.getString("title").lowercase()}.toMutableSet()
            val add=data.mapNotNull { row ->
                if(row.kind=="preference" && local.any{it.kind=="preference"}) return@mapNotNull null
                if(row.hash in present) return@mapNotNull null
                var candidate=row
                if(row.kind=="note"){
                    val title=row.body.getString("title")
                    if(!titles.add(title.lowercase())){
                        val copy="$title · Salinan ${row.hash.take(12)}"
                        candidate=LocalRow(row.key,JSONObject(row.body.toString()).put("title",copy))
                        if(candidate.hash in present) return@mapNotNull null
                        if(!titles.add(copy.lowercase())) throw Conflict()
                    }
                }
                present.add(candidate.hash)
                candidate
            }
            if(confirm && add.isNotEmpty()){
                // Keep the original recovery file if validation of any row fails.
                val before=local.toList()
                add.forEach{apply(it.kind,null,it.body,after,s)}
                checkpoint(before)
                store(s.put("owner",owner).put("schema",1).apply {
                    if(!has("index"))put("index",JSONObject()).put("cursor",0).put("initial",true)
                })
            }
            add.size
        }
        project()
        after.forEach{it()}
        if(after.isNotEmpty())KadanWidgetProvider.requestUpdate(ctx)
        n
    }}
}
