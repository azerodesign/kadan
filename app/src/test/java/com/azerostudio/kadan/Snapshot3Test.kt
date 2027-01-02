package com.azerostudio.kadan

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.TextFieldValue
import com.azerostudio.kadan.data.Note
import com.azerostudio.kadan.ecosystem.*
import com.azerostudio.kadan.ui.notes.*
import com.azerostudio.kadan.ui.theme.appearancePrefs
import com.azerostudio.kadan.widget.*
import java.time.*
import java.util.UUID
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.*

@RunWith(RobolectricTestRunner::class)
class Snapshot3Test {
    private val context get() = RuntimeEnvironment.getApplication()

    @Test fun projectionAndWireRoundTrip() {
        val editor = RichDocument(Color.White,Color.Black)
        for (source in listOf("", "## Pengantar\n**bold** dan *italic* <u>A</u> ~~B~~ 😸\n",
            "- [x] siap\n- [ ] nanti\n> kutipan\n1. satu\n---\n[tautan](https://kadan.my.id)",
            "| kiri | kanan |\n| --- | --- |\n| a | b |\n", "`x`\n```kt\n**literal**\n```\n[[Knote]]")) {
            val view=editor.filter(AnnotatedString(source))
            val forward=(0..source.length).map(view.offsetMapping::originalToTransformed)
            val reverse=(0..view.text.length).map(view.offsetMapping::transformedToOriginal)
            assertTrue(forward.zipWithNext().all { it.first<=it.second })
            assertEquals(view.text.length,forward.last())
            reverse.forEachIndexed { i,v -> assertEquals(i,forward[v]) }
            val note=Note(title="Uji",body=source,pinned=true)
            assertEquals(source,JSONObject(String(sharePayload(context,note,false))).getString("body"))
            val history=EditHistory()
            val old=TextFieldValue(source)
            val next=insertText(old,"A")
            history.record(old,next)
            assertEquals(old,history.undo(next))
            assertEquals(next,history.redo(old))
        }
        assertEquals("Hello",editor.filter(AnnotatedString("**Hello**")).text.text)
    }

    @Test fun tableRoundTripAndSoundFallback() {
        val source=TextFieldValue("legacy")
        val table=tableAt(source).copy(rows=listOf(listOf("a","b"),listOf("1","2")))
        val changed=table.applyTo(source)
        assertTrue(changed.text.endsWith("legacy"))
        val read=tableAt(changed.copy(selection=androidx.compose.ui.text.TextRange(5)))
        assertEquals(table.rows,read.rows)
        assertEquals(changed.text,read.applyTo(changed).text)
        val cfg=com.azerostudio.kadan.notifications.SoundProfile(volume=500,seconds=0)
        cfg.save(context,"")
        val inherited=com.azerostudio.kadan.notifications.SoundProfile.load(context,"work")
        assertEquals(100,inherited.volume)
        assertEquals(5,inherited.seconds)
    }

    @Test fun settingsAreScoped() {
        context.appearancePrefs().edit().putString("style.5","PIXEL").putString("style","GLOW").apply()
        assertEquals("PIXEL",WidgetContext(context,5).widgetOption("style"))
        assertEquals("GLOW",WidgetContext(context,6).widgetOption("style"))
        object:InstanceProvider(){}.onDeleted(context,intArrayOf(5))
        assertEquals("GLOW",WidgetContext(context,5).widgetOption("style"))
    }

    @Test fun syncRequiresRolloutActiveSessionAndConsent() {
        val id=UUID.randomUUID()
        val current=Session.SignedIn(Identity(id,id),Instant.MAX)
        val now=Instant.now()
        assertFalse(maySync(current,false,now))
        assertFalse(maySync(Session.Guest,true,now))
        assertFalse(maySync(Session.Expired,true,now))
        assertFalse(maySync(current.copy(expires=now),true,now))
        assertEquals(BuildConfig.IDENTITY_ENABLED && BuildConfig.ECOSYSTEM_ENABLED,maySync(current,true,now))
        assertEquals(BuildConfig.IDENTITY_ENABLED, Features.accounts)
        assertEquals(BuildConfig.IDENTITY_ENABLED && BuildConfig.ECOSYSTEM_ENABLED, Features.sync)
        assertFalse(Features.publicProfiles)
        assertEquals(Features.sync && BuildConfig.LEAGUE_ENABLED, Features.league)
        assertEquals(Features.league, Features.rewards)
    }

    @Test fun settlementBoundaries() {
        val id=UUID.randomUUID()
        val today=LocalDate.of(2026,1,1)
        val item=Item("card",ItemKind.SEASON_CARD,"art")
        val config=Season("a",Direction.IGNITION,today,today.plusDays(10),listOf(0L,5L),listOf(0L,8L),
            mapOf(Effort.FOCUS_FINISHED to Rate(5,2,1,60)),
            listOf(Reward("free",Track.FREE,5,item),Reward("elite",Track.ELITE,5,item)),1)
        assertThrows(IllegalArgumentException::class.java) { config.copy(levels=listOf(0L,2L,2L)) }
        var proof=VerifiedActivity(id,UUID.randomUUID(),UUID.randomUUID(),today,Effort.FOCUS_FINISHED,59)
        val service=Settlement(object:Authority {
            override fun resolve(owner:UUID,event:UUID)=proof
            override fun contributor(owner:UUID):Contributor?=null
        },config)
        val guest=Ledger(id,"a")
        val active=guest.copy(optedIn=true)
        fun award(ledger:Ledger)=service.award(ledger,proof.event,proof.day)
        assertEquals(active,award(active))
        proof=proof.copy(seconds=60)
        assertEquals(guest,award(guest))
        val first=award(active)
        assertEquals(2L,first.sparks)
        assertEquals(2,first.level(config))
        assertEquals(1,first.rank(config))
        assertEquals(first,award(first))
        proof=proof.copy(event=UUID.randomUUID(),source=UUID.randomUUID())
        assertEquals(first,award(first))
        proof=proof.copy(day=today.plusDays(2),source=first.sources.single())
        assertEquals(first,award(first))
        proof=proof.copy(source=UUID.randomUUID())
        val second=award(first)
        assertEquals(2,second.streak(config,proof.day))
        assertEquals(2,second.rank(config))
        assertEquals(second,service.claim(second,"elite",today))
        val claimed=service.claim(second,"free",today)
        assertEquals(claimed,service.claim(claimed,"free",today))
        assertEquals(1,service.board(mapOf(guest to "a",second to "b")).size)
        val next=claimed.rollover(config,config.copy(id="b",start=today.plusDays(10),endExclusive=today.plusDays(11)))
        assertEquals(listOf(item),next.cards())
        assertEquals(10L,next.archive.single().xp)
        assertEquals(0L,next.seasonalXp)
        assertEquals(4L,next.sparks)
    }
}
