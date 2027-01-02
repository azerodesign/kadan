package com.azerostudio.kadan.ecosystem
import com.azerostudio.kadan.data.*
import kotlinx.coroutines.*
import java.io.File
import org.json.*
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.safeDrawingPadding
class QaActivity: androidx.activity.ComponentActivity(){
 override fun onCreate(state:android.os.Bundle?){
    super.onCreate(state)
    if(intent.getStringExtra("op")=="screen"){
        setContent{
            com.azerostudio.kadan.ui.theme.KadanTheme(darkTheme=true){
                androidx.compose.material3.Surface(androidx.compose.ui.Modifier.safeDrawingPadding()) {
                    com.azerostudio.kadan.ui.LeagueEntry("11111111-1111-4111-8111-111111111111")
                }
            }
        }
        return
    }
    val app=applicationContext
    CoroutineScope(Dispatchers.IO).launch{
      val result=runCatching{
        val op=intent.getStringExtra("op")!!
        val id="11111111-1111-4111-8111-111111111111"
        File(filesDir,"port").writeText(intent.getStringExtra("port")!!)
        val c=CloudClient(app,id)
        val db=KadanDatabase.get(app)
        val notes=db.noteDao()
        val e=c.engine
        when(op){
            "a","b"->{
                c.connect()
                if(op=="a"){
                    notes.insert(Note(title="QA Diary",body="from Android"))
                    db.taskDao().insert(Task(title="QA Task",category="Work",dueDate=20000,isDone=true))
                    val f=File(filesDir,"knote_images/fixture.webp")
                    f.parentFile!!.mkdirs()
                    resources.openRawResource(com.azerostudio.kadan.R.drawable.kit_mascot_pose_working).use{f.writeBytes(it.readBytes())}
                    notes.insert(Note(title="QA Photo",imagePath=f.name,attachments=encodeAttachments(listOf(NoteAttachment(f.name)))))
                }
                e.enable();e.sync()
                if(op=="a")e.backup()
                check(db.taskDao().getAll().single().isDone)
                val image=File(filesDir,"knote_images/"+notes.findByTitle("QA Photo")!!.imagePath)
                check(image.readBytes().contentEquals(resources.openRawResource(com.azerostudio.kadan.R.drawable.kit_mascot_pose_working).use{it.readBytes()}))
            }
            "join"->check(LeagueClient.load(app,id,"join",JSONObject()).getInt("xp")==0)
            "complete"->{
                val task=db.taskDao().getAll().single{it.title=="A task"}
                db.taskDao().update(task.copy(isDone=true))
                e.sync()
            }
            "receipt"->{
                e.sync()
                check(db.taskDao().getAll().single{it.title=="A task"}.isDone)
                val r=LeagueClient.load(app,id,"read",JSONObject())
                check(r.getInt("xp")==10 && r.getInt("sparks")==0 && r.getJSONArray("board").length()==0)
            }
            "edit"->{
                notes.update(notes.findByTitle("QA Diary")!!.copy(body="edited via A"))
                db.taskDao().insert(Task(title="A task",category="Work",dueDate=20000))
                e.sync()
            }
            "offline"->{
                notes.update(notes.findByTitle("QA Diary")!!.copy(body="offline"))
                check(runCatching{e.sync()}.isFailure)
            }
            "reconcile"->{
                check(runCatching{e.sync()}.exceptionOrNull() is Conflict)
                e.sync(true)
                check(notes.getAll().any{it.body=="offline"})
                check(notes.findByTitle("QA Diary")!!.body=="edited via A")
                check(db.taskDao().getAll().any{it.title=="A task"})
            }
            "schedule"->CloudJob.schedule(app,id,CloudJob.SYNC,true)
            "verify"->check(notes.getAll().any{it.body=="offline"} && db.taskDao().getAll().any{it.title=="A task"})
            "history"->{
                val pt=c.call("history").getJSONArray("history").getJSONObject(0)
                val key=pt.getString("id");val hash=pt.getString("hash")
                notes.delete(notes.findByTitle("QA Photo")!!)
                check(e.restore(key,hash,false)>=1)
                check(e.restore(key,hash,true)>=1)
                check(notes.findByTitle("QA Photo")!=null)
                check(notes.findByTitle("QA Diary")!!.body=="edited via A")
                check(notes.getAll().any{it.body=="from Android"})
                check(e.restore(key,hash,true)==0)
            }
            "switch"->check(runCatching{e.enable()}.exceptionOrNull() is AccountMismatch)
            else->error("invalid")
        }
        "PASS "+op
      }.getOrElse{it.javaClass.simpleName+" "+((it as? CloudFailure)?.reason?:"")+" "+it.stackTrace.take(3).map{f->f.fileName to f.lineNumber}}
      File(filesDir,"result").writeText(result)
      withContext(Dispatchers.Main){finish()}
    }
 }
}
