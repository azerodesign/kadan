package com.azerostudio.kadan

import com.azerostudio.kadan.update.ReleaseChannel
import com.azerostudio.kadan.update.UpdateChecker
import com.azerostudio.kadan.ui.notes.validShareReply
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class UpdateCheckerVersionTest {
    @Test fun ecosystemIsAnUpgradeOnlyOnSnapshot() {
        val tag="3.2.4-snapshot.6"
        for(channel in ReleaseChannel.entries){
            org.junit.Assert.assertEquals(channel==ReleaseChannel.SNAPSHOT, UpdateChecker.eligible(tag,true,channel))
        }
        assertTrue(UpdateChecker.advances(tag,"code=92",ReleaseChannel.SNAPSHOT,"3.2.4-snapshot.5",91))
        assertFalse(UpdateChecker.advances(tag,"code=92",ReleaseChannel.SNAPSHOT,tag,92))
    }
    @Test fun personalizationIsSnapshotOnlyAndMonotonic() {
        val version = "3.2.4-snapshot.2"
        for (channel in ReleaseChannel.entries) {
            org.junit.Assert.assertEquals(channel == ReleaseChannel.SNAPSHOT, UpdateChecker.eligible(version, true, channel))
        }
        assertTrue(UpdateChecker.advances(version, "code=88", ReleaseChannel.SNAPSHOT, "3.2.4-snapshot.1", 87))
        assertFalse(UpdateChecker.advances(version, "code=88", ReleaseChannel.SNAPSHOT, version, 88))
    }

    @Test fun sharingSnapshotIsOptInAndNeverDowngrades() {
        val tag = "3.2.4-snapshot.1"
        for (channel in ReleaseChannel.entries) {
            org.junit.Assert.assertEquals(channel == ReleaseChannel.SNAPSHOT, UpdateChecker.eligible(tag, true, channel))
        }
        assertTrue(UpdateChecker.advances(tag, "code=87", ReleaseChannel.SNAPSHOT, "3.2.3-snapshot.10", 84))
        assertFalse(UpdateChecker.advances(tag, "code=87", ReleaseChannel.SNAPSHOT, tag, 87))
    }

    @Test fun stable334AdvancesFromStableAndLastSnapshot() {
        val body = "## **Perbaikan**\n- [Panduan](https://github.com/azerodesign/kadan)\n- code=86\n- size=123\n- sha256=abc"
        org.junit.Assert.assertEquals("Perbaikan\n- Panduan", UpdateChecker.displayNotes(body))
        for (channel in ReleaseChannel.entries) {
            assertTrue(UpdateChecker.eligible("3.3.4", false, channel))
            assertFalse(UpdateChecker.eligible("3.3.4", true, channel))
            assertTrue(UpdateChecker.advances("3.3.4", body, channel, "3.2.3", 80))
            assertTrue(UpdateChecker.advances("3.3.4", body, channel, "3.2.3-snapshot.10", 84))
            assertFalse(UpdateChecker.advances("3.3.4", body, channel, "3.3.4", 86))
        }
    }

    @Test fun sharingNeedsAnExplicitReplyFromTheExpectedService() {
        val token = "a".repeat(32)
        assertTrue(validShareReply("PUT", token, """{"ok":true,"url":"https://kadan.my.id/s/""" + token + "\"}"))
        assertTrue(validShareReply("DELETE", token, """{"ok":true,"deleted":false}"""))
        assertFalse(validShareReply("PUT", token, "<html>Welcome</html>"))
        assertFalse(validShareReply("PUT", token, """{"ok":true,"url":"https://example.org"}"""))
        assertFalse(validShareReply("DELETE", token, """{"ok":false,"deleted":true}"""))
    }

    @Test fun snapshotTenFollowsNineOnlyOnSnapshotChannel() {
        val tag = "3.2.3-snapshot.10"
        for (channel in ReleaseChannel.entries) {
            val accepted = UpdateChecker.eligible(tag, true, channel)
            org.junit.Assert.assertEquals(channel == ReleaseChannel.SNAPSHOT, accepted)
        }
        assertTrue(UpdateChecker.advances(tag, "- code=84", ReleaseChannel.SNAPSHOT, "3.2.3-snapshot.9", 83))
        assertFalse(UpdateChecker.advances(tag, "- code=84", ReleaseChannel.SNAPSHOT, tag, 84))
    }

    @Test fun snapshotNineEligibilityAndCodePrecedence() {
        val tag = "3.2.3-snapshot.9"
        val prior = "3.2.3-snapshot.8"
        val notes = "Ember Refinement III\n- code=83\n"
        assertTrue(UpdateChecker.eligible(tag, true, ReleaseChannel.SNAPSHOT))
        assertFalse(UpdateChecker.eligible(tag, true, ReleaseChannel.RC))
        assertFalse(UpdateChecker.eligible(tag, true, ReleaseChannel.STABLE))
        assertTrue(UpdateChecker.advances(tag, notes, ReleaseChannel.SNAPSHOT, prior, 82))
        assertFalse(UpdateChecker.advances("3.2.3", "- code=80", ReleaseChannel.SNAPSHOT, tag, 83))
        assertFalse(UpdateChecker.advances("4.0.0", "- code=83", ReleaseChannel.STABLE, tag, 83))
        assertFalse(UpdateChecker.advances("4.0.0", "", ReleaseChannel.STABLE, tag, 83))
    }

    @Test fun snapshotEightEligibilityAndCodePrecedence() {
        val tag = "3.2.3-snapshot.8"
        val prior = "3.2.3-snapshot.7"
        val notes = "Ember Refinement II\n- code=82\n"
        assertTrue(UpdateChecker.eligible(tag, true, ReleaseChannel.SNAPSHOT))
        assertFalse(UpdateChecker.eligible(tag, true, ReleaseChannel.RC))
        assertFalse(UpdateChecker.eligible(tag, true, ReleaseChannel.STABLE))
        assertTrue(UpdateChecker.advances(tag, notes, ReleaseChannel.SNAPSHOT, prior, 81))
        assertFalse(UpdateChecker.advances("3.2.3", "- code=80", ReleaseChannel.SNAPSHOT, tag, 82))
        assertFalse(UpdateChecker.advances("4.0.0", "- code=82", ReleaseChannel.STABLE, tag, 82))
        assertFalse(UpdateChecker.advances("4.0.0", "", ReleaseChannel.STABLE, tag, 82))
    }

    @Test fun postStableSnapshotRequiresExplicitOptInAndHigherBuild() {
        val tag = "3.2.3-snapshot.7"
        assertTrue(UpdateChecker.advances(tag, "- code=81", ReleaseChannel.SNAPSHOT, "3.2.3", 80))
        assertFalse(UpdateChecker.advances(tag, "- code=81", ReleaseChannel.STABLE, "3.2.3", 80))
        assertFalse(UpdateChecker.advances(tag, "", ReleaseChannel.SNAPSHOT, "3.2.3", 80))
        assertFalse(UpdateChecker.advances("3.2.3", "- code=80", ReleaseChannel.SNAPSHOT, tag, 81))
    }

    @Test
    fun comparesNumericPatchAndStageOrder() {
        assertTrue(UpdateChecker.isNewer("3.2.10", "3.2.9"))
        assertTrue(UpdateChecker.isNewer("3.2.3-snapshot.10", "3.2.3-snapshot.9"))
        assertTrue(UpdateChecker.isNewer("3.2.3-rc.1", "3.2.3-snapshot.99"))
        assertTrue(UpdateChecker.isNewer("3.2.3", "3.2.3-rc.99"))
        assertFalse(UpdateChecker.isNewer("3.2.2", "3.2.3-snapshot.4"))
        assertFalse(UpdateChecker.isNewer("3.2.3-rc.1", "3.2.3-rc.1"))
    }

    @Test
    fun releaseChannelEligibilityIsExplicit() {
        assertTrue(UpdateChecker.eligible("3.3.0", false, ReleaseChannel.STABLE))
        assertFalse(UpdateChecker.eligible("3.3.0-rc.1", true, ReleaseChannel.STABLE))
        assertTrue(UpdateChecker.eligible("3.3.0-rc.1", true, ReleaseChannel.RC))
        assertTrue(UpdateChecker.eligible("3.3.0", false, ReleaseChannel.RC))
        assertFalse(UpdateChecker.eligible("3.3.0-snapshot.4", true, ReleaseChannel.RC))
        assertTrue(UpdateChecker.eligible("3.3.0-snapshot.4", true, ReleaseChannel.SNAPSHOT))
        assertFalse(UpdateChecker.eligible("not-a-release", true, ReleaseChannel.SNAPSHOT))
    }

    @Test
    fun stableV323IsAnUpdateForV322AndRcRemainsExcluded() {
        assertTrue(UpdateChecker.isNewer("3.2.3", "3.2.2"))
        assertTrue(UpdateChecker.eligible("3.2.3", false, ReleaseChannel.STABLE))
        assertFalse(UpdateChecker.eligible("3.2.3-rc.1", true, ReleaseChannel.STABLE))
    }

    @Test
    fun automaticBackgroundChecksDefaultOnAndPersistUserChoice() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.getSharedPreferences("kadan_updates", Context.MODE_PRIVATE).edit().clear().commit()

        assertTrue(ReleaseChannel.automaticChecksEnabled(context))
        ReleaseChannel.saveAutomaticChecks(context, false)
        assertFalse(ReleaseChannel.automaticChecksEnabled(context))
        ReleaseChannel.saveAutomaticChecks(context, true)
        assertTrue(ReleaseChannel.automaticChecksEnabled(context))
    }
}
