package com.azerostudio.kadan.ecosystem

import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest
import java.util.UUID

internal fun uid()=UUID.randomUUID().toString()
internal fun hashText(text:String)=MessageDigest.getInstance("SHA-256").digest(text.toByteArray())
    .joinToString(""){"%02x".format(it)}
internal fun JSONArray.objects()=(0 until length()).map{getJSONObject(it)}
internal fun JSONObject.fields()=keys().asSequence().toList()
internal fun canonical(value:Any?):String=when(value){
    is JSONObject -> value.fields().sorted().joinToString(",","{","}"){JSONObject.quote(it)+":"+canonical(value.get(it))}
    is JSONArray -> (0 until value.length()).joinToString(",","[","]"){canonical(value.get(it))}
    is String -> JSONObject.quote(value)
    null -> "null"
    else -> value.toString()
}

internal data class LocalRow(val key:String,val body:JSONObject){
    val kind=key.substringBefore(':')
    val hash=hashText(canonical(body))
}

internal class Conflict:Exception()
internal class AccountMismatch:Exception()
internal class InvalidSnapshot:Exception()

/**
 * One owner per local dataset. The pending batch must be committed before network I/O.
 * A late reply may acknowledge only the exact bytes sent. Changed rows remain dirty.
 */
internal class Exchange(private val owner:String,val state:JSONObject){
    init{
        UUID.fromString(owner)
        if(!state.has("owner") && !state.has("index"))state.put("owner",owner).put("schema",1).put("cursor",0).put("index",JSONObject())
        if(state.getString("owner")!=owner)throw AccountMismatch()
        require(state.getInt("schema")==1)
    }
    private val index=state.getJSONObject("index")
    private val cursor get()=state.getLong("cursor")
    private fun metadata(key:String)=index.optJSONObject(key)?:JSONObject()
        .put("id",if(key.startsWith("streak:") || key=="preference:theme")
            UUID.nameUUIDFromBytes("$owner|$key".toByteArray()).toString() else uid()).put("rev",0).also{index.put(key,it)}
    fun prepare(rows:List<LocalRow>, pullOnly:Boolean=false):JSONObject {
        state.optJSONObject("pending")?.let{return it}
        val local=rows.associateBy{it.key}
        val changes=JSONArray()
        var bytes=0
        if(!pullOnly)for(key in index.fields().toSet()+local.keys){
            val row=local[key]
            val m=metadata(key)
            if(m.optString("hash","")==row?.hash.orEmpty())continue
            val change=JSONObject().put("id",m.getString("id")).put("op",uid())
                .put("kind",key.substringBefore(':')).put("base",m.getLong("rev"))
                .put("removed",row==null).put("body",row?.body?:JSONObject.NULL)
            val length=change.toString().toByteArray().size
            require(length<=120000)
            if(changes.length()>=32 || bytes+length>520000)break
            bytes+=length
            changes.put(change)
        }
        return JSONObject().put("action","exchange").put("cursor",cursor).put("changes",changes)
            .also{state.put("pending",it)}
    }

    /** Caller wraps apply, record writes and checkpoint persistence in one Room transaction. */
    suspend fun accept(reply:JSONObject,rows:List<LocalRow>,preserveBoth:Boolean=false,
                       apply:suspend (String,String?,JSONObject?)->String):Boolean {
        val batch=state.getJSONObject("pending")
        require(batch.getLong("cursor")==cursor)
        val changes=batch.getJSONArray("changes").objects().associateBy{it.getString("op")}
        val answers=reply.getJSONArray("results").objects()
        require(answers.map{it.getString("op")}.toSet()==changes.keys && answers.size==changes.size)
        val disputed=answers.any{it.optBoolean("conflict")}
        if(disputed && !preserveBoth)throw Conflict()
        // The server may accept other changes within the batch. Reconcile those receipts
        // before pulling the contested revisions, even when they span multiple pages.
        if(disputed)state.put("recovering",true)
        val keys=index.fields().associateBy{index.getJSONObject(it).getString("id")}.toMutableMap()
        val local=rows.associateBy{it.key}
        for(answer in answers){
            if(answer.optBoolean("conflict"))continue
            val change=changes.getValue(answer.getString("op"))
            val key=keys.getValue(change.getString("id"))
            val body=change.optJSONObject("body")
            val rev=answer.getLong("rev")
            require(rev>change.getLong("base"))
            metadata(key).put("rev",rev).put("hash",body?.let{hashText(canonical(it))}.orEmpty())
        }
        val head=reply.getLong("head")
        require(head>=cursor)
        for(remote in reply.getJSONArray("rows").objects()){
            val rev=remote.getLong("rev")
            require(rev>cursor && rev<=head)
            val id=UUID.fromString(remote.getString("id")).toString()
            val kind=remote.getString("kind")
            val old=keys[id]
            val m=old?.let(::metadata)
            val body=remote.optJSONObject("body")
            require((body==null)==remote.getBoolean("removed"))
            if(old!=null)require(old.substringBefore(':')==kind)
            if(rev>(m?.getLong("rev")?:0) && (old!=null||body!=null)){
                val hash=body?.let{hashText(canonical(it))}.orEmpty()
                val same=local[old]?.hash.orEmpty()==hash
                if(!same && old!=null && m!!.optString("hash")!=local[old]?.hash.orEmpty()){
                    if(!preserveBoth || kind !in setOf("task","note"))throw Conflict()
                    val original=local[old]?.body
                    if(original!=null){
                        val copy=JSONObject(original.toString())
                        copy.put("title",copy.getString("title")+" · Salinan "+uid().take(8))
                        apply(kind,null,copy)
                    }
                }
                val exact=if(old==null)rows.filter{it.kind==kind && it.hash==hash} else emptyList()
                if(exact.size>1)throw Conflict()
                val key=when {
                    same && old!=null->old
                    exact.size==1->exact.single().key.also{
                        if(index.has(it)&&metadata(it).getLong("rev")>0)throw Conflict()
                    }
                    else->apply(kind,old,body)
                }
                if(key.substringBefore(':')!=kind)throw Conflict()
                metadata(key).put("rev",rev).put("id",id).put("hash",hash)
                keys[id]=key
            }
            state.put("cursor",rev)
        }
        if(cursor==head)state.remove("recovering")
        state.remove("pending")
        return cursor<head || changes.isNotEmpty()
    }
}

internal object Recovery {
    fun point(rows:List<LocalRow>):JSONObject{
        val data=JSONArray()
        rows.forEach{data.put(JSONObject().put("kind",it.kind).put("body",it.body))}
        val text=data.toString()
        return JSONObject().put("version",1).put("id",uid()).put("hash",hashText(text)).put("payload",text)
    }
    fun decode(point:JSONObject):List<LocalRow>{
        val text=point.getString("payload")
        if(point.getInt("version")!=1 || hashText(text)!=point.getString("hash"))throw InvalidSnapshot()
        return JSONArray(text).objects().mapIndexed{i,v->LocalRow(v.getString("kind")+":$i",v.getJSONObject("body"))}
    }
}
