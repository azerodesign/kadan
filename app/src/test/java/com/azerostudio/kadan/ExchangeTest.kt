package com.azerostudio.kadan.ecosystem

import com.azerostudio.kadan.ui.theme.*
import androidx.room.Room
import com.azerostudio.kadan.data.*
import kotlinx.coroutines.runBlocking
import org.json.*
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.IOException

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[34])
@org.robolectric.annotation.GraphicsMode(org.robolectric.annotation.GraphicsMode.Mode.NATIVE)
class ExchangeTest {
    private val owner=uid()
    private val ctx get()=RuntimeEnvironment.getApplication()
    private val dbs=mutableListOf<KadanDatabase>()
    private fun database()=Room.inMemoryDatabaseBuilder(ctx,KadanDatabase::class.java)
        .allowMainThreadQueries().build().also{dbs.add(it)}
    @After fun close(){dbs.forEach{it.close()}}
    private class Server:CloudTransport{
        var head=0
        var interrupt=false
        val rows=linkedMapOf<String,JSONObject>()
        private val ack=mutableMapOf<String,JSONObject>()
        val chunks=mutableMapOf<Int,String>()
        lateinit var backup:JSONObject
        override suspend fun post(request:JSONObject):JSONObject{
            when(request.getString("action")){
                "upload"->{chunks[request.getInt("part")]=request.getString("data");return JSONObject()}
                "parts"->return JSONObject().put("parts",JSONArray(chunks.keys.toList()))
                "download"->return JSONObject().put("data",chunks.getValue(request.getInt("part")))
                "backup"->{backup=request;return JSONObject()}
                "restore"->return backup
            }
            val answers=JSONArray()
            for(change in request.getJSONArray("changes").objects()){
                val id=change.getString("id")
                val op=change.getString("op")
                answers.put(ack.getOrPut(op){
                    val r=JSONObject().put("op",op)
                    if((rows[id]?.getInt("rev")?:0)!=change.getInt("base"))r.put("conflict",true)
                    else{
                        rows[id]=JSONObject(change.toString()).put("rev",++head)
                        r.put("rev",head)
                    }
                })
            }
            if(interrupt && answers.length()>0){interrupt=false;throw IOException()}
            val delta=JSONArray()
            rows.values.filter{it.getInt("rev")>request.getInt("cursor")}.sortedBy{it.getInt("rev")}.take(1).forEach{delta.put(it)}
            return JSONObject().put("head",head).put("results",answers).put("rows",delta)
        }
    }

    @Test fun offlineRetryMergeConflictAndAccountSwitch()=runBlocking{
        val server=Server()
        val a=database();val b=database()
        val left=CloudEngine(ctx,a,owner,server);val right=CloudEngine(ctx,b,owner,server)
        val n=Note(title="Diary",body="original",pinned=true)
        a.noteDao().insert(n);b.noteDao().insert(n)
        a.noteDao().insert(Note(title="Second"))
        a.taskDao().insert(Task(title="Finished",category="Work",dueDate=20000,isDone=true))
        left.enable();server.interrupt=true
        assertTrue(runCatching{left.sync()}.exceptionOrNull() is IOException)
        CloudEngine(ctx,a,owner,server).sync()
        assertEquals(3,server.head)
        right.enable();right.sync()
        assertEquals(3,server.head)
        assertEquals(2,b.noteDao().getAll().size)
        assertTrue(b.taskDao().getAll().single().isDone)
        b.noteDao().delete(b.noteDao().findByTitle("Second")!!)
        right.sync();left.sync()
        assertEquals(1,a.noteDao().getAll().size)
        a.noteDao().update(a.noteDao().getAll().single().copy(body="left"))
        b.noteDao().update(b.noteDao().getAll().single().copy(body="right"))
        left.sync()
        assertTrue(runCatching{right.sync()}.exceptionOrNull() is Conflict)
        assertEquals("right",b.noteDao().getAll().single().body)
        right.sync(preserveBoth=true)
        left.sync()
        for(db in listOf(a,b))assertEquals(setOf("left","right"),db.noteDao().getAll().map{it.body}.toSet())
        val copy=b.noteDao().getAll().single{it.body=="right"}
        b.noteDao().update(copy.copy(body="survivor"))
        a.noteDao().delete(a.noteDao().getAll().single{it.body=="right"})
        left.sync()
        assertTrue(runCatching{right.sync()}.exceptionOrNull() is Conflict)
        right.sync(preserveBoth=true)
        left.sync()
        for(db in listOf(a,b))assertEquals(setOf("left","survivor"),db.noteDao().getAll().map{it.body}.toSet())
        assertTrue(runCatching{CloudEngine(ctx,b,uid(),server).enable()}.exceptionOrNull() is AccountMismatch)
    }
    @Test fun recoveryMergeAndIntegrity()=runBlocking{
        val server=Server()
        val a=database();val b=database()
        a.noteDao().insert(Note(title="First",body="original"))
        CloudEngine(ctx,a,owner,server).backup()
        val engine=CloudEngine(ctx,b,owner,server)
        val id=server.backup.getString("id")
        val hash=server.backup.getString("hash")
        assertEquals(1,engine.restore(id,hash,false))
        assertTrue(b.noteDao().getAll().isEmpty())
        assertEquals(1,engine.restore(id,hash,true))
        assertEquals(0,engine.restore(id,hash,true))
        server.backup.put("payload","[]")
        assertTrue(runCatching{engine.restore(id,hash,true)}.exceptionOrNull() is InvalidSnapshot)
        assertEquals("original",b.noteDao().getAll().single().body)
    }

    @Test fun attachmentIsContentAddressedAndCheckedBeforeRestore()=runBlocking{
        val server=Server()
        val a=database();val b=database()
        val file=java.io.File(ctx.filesDir,"knote_images/fixture.webp")
        file.parentFile!!.mkdirs()
        ctx.resources.openRawResource(com.azerostudio.kadan.R.drawable.kit_mascot_pose_working).use{file.writeBytes(it.readBytes())}
        val image=NoteAttachment(file.name,width=PhotoWidth.SMALL,align=PhotoAlign.END,caption="Working")
        a.noteDao().insert(Note(title="Photo",imagePath=file.name,attachments=encodeAttachments(listOf(image))))
        val sender=CloudEngine(ctx,a,owner,server)
        sender.backup()
        assertFalse(server.backup.getString("payload").contains(file.name))
        val client=CloudEngine(ctx,b,owner,server)
        val id=server.backup.getString("id")
        val hash=server.backup.getString("hash")
        val original=server.chunks.getValue(0)
        server.chunks[0]="YQ=="
        assertTrue(runCatching{client.restore(id,hash,true)}.isFailure)
        assertTrue(b.noteDao().getAll().isEmpty())
        server.chunks[0]=original
        assertEquals(1,client.restore(id,hash,true))
        val received=b.noteDao().getAll().single().attachmentList().single()
        assertEquals(image.copy(fileName=received.fileName),received)
        assertArrayEquals(file.readBytes(),java.io.File(file.parentFile,received.fileName).readBytes())
    }

    @Test fun preferenceProjectionIsIdempotentAndProtectsNewLocalEdits()=runBlocking {
        val prefs=CloudPreferences(ctx)
        ThemePreferences.setThemeMode(ctx,ThemeMode.DARK)
        val s=JSONObject()
        prefs.stage(s,"streak",JSONObject().put("day",20123))
        prefs.stage(s,"preference",JSONObject().put("theme","MONOCHROME"))
        val q=s.getJSONObject("projection")
        prefs.project(q)
        assertEquals("MONOCHROME",prefs.rows().single{it.kind=="preference"}.body.getString("theme"))
        ThemePreferences.setThemeMode(ctx,ThemeMode.LIGHT)
        prefs.project(q)
        assertEquals("LIGHT",prefs.rows().single{it.kind=="preference"}.body.getString("theme"))
        assertEquals(1,prefs.rows().count{it.key=="streak:20123"})
    }

    @Test fun offlineCheckpointSurvivesOriginalFileRemoval()=runBlocking {
        val a=database()
        val file=java.io.File(ctx.filesDir,"knote_images/original.webp")
        file.parentFile!!.mkdirs()
        val bytes=ctx.resources.openRawResource(com.azerostudio.kadan.R.drawable.kit_mascot_pose_working).use{it.readBytes()}
        file.writeBytes(bytes)
        a.noteDao().insert(Note(title="Local",imagePath=file.name,attachments=encodeAttachments(listOf(NoteAttachment(file.name)))))
        val client=CloudEngine(ctx,a,owner,CloudTransport{error("Recovery must not use network")})
        client.enable()
        val p=client.recoveryPoint()!!
        a.noteDao().delete(a.noteDao().getAll().single())
        assertTrue(file.delete())
        val id=p.getString("id");val hash=p.getString("hash")
        assertEquals(1,client.restore(id,hash,false,true))
        assertTrue(a.noteDao().getAll().isEmpty())
        assertEquals(1,client.restore(id,hash,true,true))
        val received=a.noteDao().getAll().single()
        assertArrayEquals(bytes,java.io.File(file.parentFile,received.imagePath).readBytes())
        assertTrue(runCatching{client.restore(id,hash,true,true)}.isFailure)
    }

    @Test fun restoreKeepsEditedDiaryAndAddsOlderCopyOnlyOnce()=runBlocking {
        val server=Server()
        val a=database()
        val engine=CloudEngine(ctx,a,owner,server)
        a.noteDao().insert(Note(title="Diary",body="web edit"))
        server.backup=Recovery.point(listOf(Note(title="DIARY",body="older").row(),Note(title="Other").row()))
        val id=server.backup.getString("id")
        val hash=server.backup.getString("hash")
        assertEquals(2,engine.restore(id,hash,false))
        assertEquals(1,a.noteDao().getAll().size)
        assertEquals(2,engine.restore(id,hash,true))
        assertEquals(0,engine.restore(id,hash,true))
        assertEquals("web edit",a.noteDao().findByTitle("Diary")!!.body)
        assertTrue(a.noteDao().getAll().single{it.body=="older"}.title.startsWith("DIARY · Salinan "))
        assertEquals(3,a.noteDao().getAll().size)
        a.close()
    }

    @Test fun invalidTailRollsBackEarlierRowsAndKeepsPreviousCheckpoint()=runBlocking {
        val server=Server()
        val a=database()
        val engine=CloudEngine(ctx,a,owner,server)
        a.noteDao().insert(Note(title="Local"))
        engine.enable()
        val original=engine.recoveryPoint()!!.getString("hash")
        server.backup=Recovery.point(listOf(Note(title="First").row(),LocalRow("task:10",JSONObject())))
        val id=server.backup.getString("id");val hash=server.backup.getString("hash")
        assertTrue(runCatching{engine.restore(id,hash,true)}.isFailure)
        assertEquals(original,engine.recoveryPoint()!!.getString("hash"))
        assertEquals("Local",a.noteDao().getAll().single().title)
        server.backup.put("version",2)
        assertTrue(runCatching{engine.restore(id,hash,true)}.exceptionOrNull() is InvalidSnapshot)
    }
}
