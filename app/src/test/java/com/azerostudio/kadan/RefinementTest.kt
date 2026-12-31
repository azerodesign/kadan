package com.azerostudio.kadan

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import com.azerostudio.kadan.data.*
import com.azerostudio.kadan.ui.notes.*
import com.azerostudio.kadan.experience.*
import com.azerostudio.kadan.ui.theme.*
import java.io.ByteArrayOutputStream
import java.io.File
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.*
import org.robolectric.annotation.*

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk=[34])
class RefinementTest {
    private val context get()=RuntimeEnvironment.getApplication()
    private val renderer=RichDocument(Color.White,Color.Black)
    private fun atEnd(s:String)=TextFieldValue(s,TextRange(s.length))

    @Test fun composeAtCaretAndToggleSelection() {
        for (mark in Mark.entries) {
            val model=Composer("A ",renderer)
            val typed=model.change(atEnd("A "),atEnd("A B"),setOf(mark))
            val next=Composer(typed.text,renderer).change(typed,atEnd("A BC"),setOf(mark))
            assertEquals("A ${mark.start}BC${mark.end}",next.text)
            assertEquals("A BC", Composer(next.text,renderer).display(next).text)
        }
        val selected=TextFieldValue("cat\ndog",TextRange(0,7))
        assertEquals("1. cat\n2. dog",blockFormat(selected,"1. ").text)
        val heading=blockFormat(selected,"# ")
        assertEquals(selected.text,blockFormat(heading,"").text)
        val old=atEnd("- [x] selesai")
        val more=Composer(old.text,renderer).change(old,atEnd("☑ selesai\n"),emptySet())
        assertEquals("- [x] selesai\n- [ ] ",more.text)
    }

    @Test fun offlineAttachmentImportShareAndRestore() {
        val photos=mutableListOf<NoteAttachment>()
        for((index,fmt) in listOf(Bitmap.CompressFormat.PNG,Bitmap.CompressFormat.JPEG,Bitmap.CompressFormat.WEBP_LOSSLESS).withIndex()) {
            val image=Bitmap.createBitmap(if(index==0) 180 else 2200,if(index==0) 540 else 1100,Bitmap.Config.ARGB_8888)
            image.eraseColor(if(index==0)0x66ff3311 else 0xff663344.toInt())
            val file=File(context.cacheDir,"test-$index")
            file.outputStream().use { check(image.compress(fmt,99,it)) }
            image.recycle()
            val name=requireNotNull(importKnoteImage(context,Uri.fromFile(file)))
            val copy=File(context.filesDir,"knote_images/$name")
            assertArrayEquals(file.readBytes(),copy.readBytes())
            val result=requireNotNull(loadNoteBitmap(copy,512))
            assertTrue(maxOf(result.width,result.height)<=512)
            if(index==0) {
                assertTrue(result.hasAlpha)
                assertEquals(3*result.width,result.height)
            } else assertTrue(kotlin.math.abs(result.width-2*result.height)<=1)
            photos.add(NoteAttachment(name,width=PhotoWidth.LARGE,align=PhotoAlign.CENTER,caption="Uji, A:B 😺"))
        }
        val body="**Lama**\n\n- [ ] 2026\n\n| A | B |\n| --- | --- |\n| 1 | 2 |"
        val note=Note(title="Tes",body=body,attachments=encodeAttachments(photos),imagePath=photos.first().fileName,
            label="Lama",pinned=true,createdAt=123,updatedAt=456)
        assertEquals(photos,note.attachmentList())
        val zip=ByteArrayOutputStream()
        KnoteBackup.write(context,listOf(note),zip)
        assertEquals(note,KnoteBackup.read(context,zip.toByteArray().inputStream()).single())
        val payload=JSONObject(String(sharePayload(context,note,true)))
        assertEquals(body,payload.getString("body"))
        assertEquals(3,payload.getJSONArray("images").length())
        assertFalse(payload.toString().contains("Uji,"))
        assertEquals("legacy.png:half,other.jpg",encodeAttachments(parseAttachments("legacy.png:half,other.jpg")))
        assertTrue(parseAttachments("../bad.png").isEmpty())
    }

    @Test fun registryAndMotionGate() {
        for(mode in ThemeMode.entries) for(mood in Mood.entries) {
            val art=requireNotNull(kit.resolve("mascot."+mood.asset,"default",mode))
            assertEquals(mood.res,art.resource)
            assertNotNull(context.getDrawable(art.resource))
        }
        for(onScreen in listOf(true,false)) for(active in listOf(true,false)) for(reduced in listOf(true,false))
            assertEquals(onScreen && active && !reduced,shouldAnimate(onScreen,active,reduced))
        assertNull(capAnchors[Mood.FOCUS])
        assertNotNull(capAnchors[Mood.HAPPY])
    }
}
