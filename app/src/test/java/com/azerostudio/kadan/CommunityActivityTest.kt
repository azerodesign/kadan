package com.azerostudio.kadan

import com.azerostudio.kadan.community.ActivityStore
import com.azerostudio.kadan.community.CommunityApi
import java.time.LocalDate
import java.util.UUID
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class CommunityActivityTest {
    @get:Rule val folder = TemporaryFolder()

    @Test fun consentDailyLimitAndDeletionSurviveRestart() {
        val sent = mutableListOf<Pair<String, String>>()
        var online = false
        val api = object : CommunityApi {
            override fun stats() = JSONObject()
            override fun heartbeat(id: String, secret: String, version: String) {
                sent.add(id to secret)
                check(online)
            }
            override fun erase(id: String, secret: String) = online && sent.last() == (id to secret)
        }
        val today = LocalDate.of(2026, 12, 29)
        val store = ActivityStore(folder.root, api)
        store.record(today)
        assertTrue(sent.isEmpty())
        store.enable(true)
        assertTrue(runCatching { store.record(today) }.isFailure)
        online = true
        ActivityStore(folder.root, api).record(today)
        assertEquals(1, sent.size)
        store.record(today.plusDays(1))
        assertEquals(2, sent.size)
        assertEquals(sent.first(), sent.last())
        assertEquals(4, UUID.fromString(sent.first().first).version())
        assertNotEquals(sent.first().first, sent.first().second)
        online = false
        assertTrue(runCatching { store.erase() }.isFailure)
        assertFalse(store.consent().enabled)
        assertTrue(store.consent().canErase)
        store.record(today.plusDays(2))
        assertEquals(2, sent.size)
        online = true
        store.erase()
        assertFalse(store.consent().canErase)
        store.enable(true)
        store.record(today.plusDays(1))
        assertEquals(2, sent.size)
        store.record(today.plusDays(2))
        assertNotEquals(sent.first(), sent.last())
    }
}
