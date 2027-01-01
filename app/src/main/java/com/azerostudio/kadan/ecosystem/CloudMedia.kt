package com.azerostudio.kadan.ecosystem

import android.content.Context
import android.graphics.BitmapFactory
import com.azerostudio.kadan.data.*
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.security.MessageDigest
import java.util.Base64
import org.json.JSONArray
import org.json.JSONObject

/** Content-addressed, never accept filenames from the network. */
internal class CloudMedia(context:Context,private val rpc:suspend(JSONObject)->JSONObject){
    private val directory=File(context.filesDir,"knote_images")
    private val sources=mutableMapOf<String,File>()
    private val digestByFile=mutableMapOf<Triple<File,Long,Long>,String>()
    private val pattern=Regex("[a-f0-9]{64}")
    private val chunk=524288
    private fun digest(file:File):String {
        val md=MessageDigest.getInstance("SHA-256")
        file.inputStream().use { stream->
            val buf=ByteArray(65536)
            while(true){
                val n=stream.read(buf)
                if(n<0)break
                md.update(buf,0,n)
            }
        }
        return md.digest().joinToString(""){"%02x".format(it)}
    }
    private fun checkImage(file:File){
        val options=BitmapFactory.Options().apply{inJustDecodeBounds=true}
        BitmapFactory.decodeFile(file.path,options)
        require(options.outMimeType in setOf("image/png","image/jpeg","image/webp") &&
            options.outWidth>0 && options.outHeight>0 && options.outWidth.toLong()*options.outHeight<=64000000)
    }
    fun row(note:Note):LocalRow{
        val list=note.attachmentList()
        if(list.isEmpty())return note.row()
        if(list.size>20 || note.attachments.isNotBlank() && list.size!=note.attachments.split(',').size)throw AttachmentRequired()
        val body=note.copy(imagePath="",attachments="").row().body
        val photos=JSONArray()
        for(photo in list){
            val file=File(directory,photo.fileName)
            if(file.canonicalFile.parentFile!=directory.canonicalFile || !file.isFile || file.length() !in 1L..5242880L)
                throw AttachmentRequired()
            val hash=digestByFile.getOrPut(Triple(file,file.length(),file.lastModified())){checkImage(file);digest(file)}
            sources[hash]=file
            photos.put(JSONObject().put("hash",hash).put("bytes",file.length())
                .put("width",photo.width.name).put("align",photo.align.name).put("caption",photo.caption))
        }
        return LocalRow("note:${note.id}",body.put("photos",photos))
    }
    private fun file(hash:String):File{
        require(pattern.matches(hash))
        return File(directory,"cloud_$hash.img")
    }
    /** Pin immutable bytes before committing a checkpoint/outbox. A later edit can remove the
     * original reference while the process is offline. Never replace an original attachment. */
    fun pin(bodies: List<JSONObject>){
        val photos=bodies.flatMap{it.optJSONArray("photos")?.objects().orEmpty()}.distinctBy{it.getString("hash")}
        for(photo in photos){
            val hash=photo.getString("hash")
            val dst=file(hash)
            if(dst.isFile){
                if(digest(dst)!=hash)throw AttachmentRequired()
                continue
            }
            val src=sources[hash]?:throw AttachmentRequired()
            require(directory.usableSpace>src.length()+1024*1024)
            val tmp=File.createTempFile("checkpoint_",".part",directory)
            try{
                src.inputStream().use{input->tmp.outputStream().use{out->input.copyTo(out);out.fd.sync()}}
                if(digest(tmp)!=hash)throw AttachmentRequired()
                Files.move(tmp.toPath(),dst.toPath(),StandardCopyOption.ATOMIC_MOVE)
            }finally{tmp.delete()}
        }
    }

    fun note(body:JSONObject,id:Long):Note{
        if(!body.has("photos"))return body.note(id)
        val photos=body.getJSONArray("photos").objects().map{p->
            val hash=p.getString("hash")
            val f=file(hash)
            require(f.isFile && digest(f)==hash)
            NoteAttachment(f.name,width=PhotoWidth.valueOf(p.getString("width")),
                align=PhotoAlign.valueOf(p.getString("align")),caption=p.getString("caption"))
        }
        val clean=JSONObject(body.toString()).apply{remove("photos")}
        val result=clean.note(id).copy(imagePath=photos.first().fileName,attachments=encodeAttachments(photos))
        require(canonical(row(result).body)==canonical(body))
        return result
    }
    suspend fun transfer(bodies:List<JSONObject>,upload:Boolean) {
        val photos=bodies.flatMap{it.optJSONArray("photos")?.objects().orEmpty()}.distinctBy{it.getString("hash")}
        for(photo in photos){
            val hash=photo.getString("hash")
            val dest=file(hash)
            val size=photo.getInt("bytes")
            require(size in 1..5242880)
            fun request(action:String)=JSONObject().put("action",action).put("hash",hash)
            if(upload){
                val present=rpc(request("parts")).getJSONArray("parts")
                val parts=(0 until present.length()).map{present.getInt(it)}
                val source=dest.takeIf{it.isFile}?:sources[hash]?:throw AttachmentRequired()
                require(digest(source)==hash)
                source.inputStream().use { input->
                    var count=0
                    while(count*chunk<size){
                        val bytes=ByteArray(minOf(chunk,size-count*chunk))
                        java.io.DataInputStream(input).readFully(bytes)
                        if(count !in parts)rpc(request("upload").put("part",count).put("data",Base64.getEncoder().encodeToString(bytes)))
                        count++
                    }
                }
            }else{
                if(dest.isFile && digest(dest)==hash)continue
                check(directory.isDirectory||directory.mkdirs())
                require(directory.usableSpace>size+1024*1024)
                val tmp=File.createTempFile("cloud_",".part",directory)
                try{
                    tmp.outputStream().use { stream->
                        var count=0
                        while(count*chunk<size){
                            val response=rpc(request("download").put("part",count))
                            val bytes=Base64.getDecoder().decode(response.getString("data"))
                            require(bytes.size==minOf(chunk,size-count*chunk))
                            stream.write(bytes)
                            count++
                        }
                        stream.fd.sync()
                    }
                    require(digest(tmp)==hash)
                    checkImage(tmp)
                    Files.move(tmp.toPath(),dest.toPath(),StandardCopyOption.ATOMIC_MOVE)
                }finally{tmp.delete()}
            }
        }
    }
}
