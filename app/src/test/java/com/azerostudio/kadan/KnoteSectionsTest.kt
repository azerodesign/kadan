package com.azerostudio.kadan

import com.azerostudio.kadan.data.Note
import com.azerostudio.kadan.ui.notes.KnoteSort
import com.azerostudio.kadan.ui.notes.activeSections
import org.junit.Assert.assertEquals
import org.junit.Test

class KnoteSectionsTest {
    private val seven = (1L..7L).map { Note(id = it, title = "Ide $it", updatedAt = it) }

    @Test fun sevenActiveNotesRemainInOneGroup() {
        val group = activeSections(seven, KnoteSort.RECENT).single()
        assertEquals("Semua Knote", group.first)
        assertEquals(seven.reversed(), group.second)
    }

    @Test fun pinsAreDisjointAndEachNoteAppearsExactlyOnce() {
        val input = seven.map { it.copy(pinned = it.id <= 2L) }
        for (sort in KnoteSort.entries) {
            val result = activeSections(input, sort)
            assertEquals(listOf("Disematkan", "Catatan lainnya"), result.map { it.first })
            assertEquals(listOf(2, 5), result.map { it.second.size })
            assertEquals(input, result.flatMap { it.second }.sortedBy { it.id })
        }
    }

    @Test fun tiesHaveDeterministicOrderAndEmptyGroupsAreOmitted() {
        val equal = seven.map { it.copy(updatedAt = 0) }
        assertEquals(equal.reversed(), activeSections(equal, KnoteSort.RECENT).single().second)
        assertEquals(equal, activeSections(equal.reversed(), KnoteSort.TITLE).single().second)
        assertEquals(seven, activeSections(seven.reversed(), KnoteSort.OLDEST).single().second)
        assertEquals(0, activeSections(emptyList(), KnoteSort.RECENT).size)
    }
}
