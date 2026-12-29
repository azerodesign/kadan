package com.azerostudio.kadan

import com.azerostudio.kadan.update.ReleaseChannel
import com.azerostudio.kadan.update.UpdateChecker
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateCheckerVersionTest {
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
}
