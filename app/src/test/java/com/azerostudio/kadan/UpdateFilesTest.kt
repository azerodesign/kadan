package com.azerostudio.kadan.update

import java.io.File
import java.io.IOException
import kotlinx.coroutines.*
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class UpdateFilesTest {
    @get:Rule val root = TemporaryFolder()

    @Test fun installerBytesMustMatch() {
        val digest="ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad"
        UpdateFiles.verifyStream("abc".byteInputStream(),3,digest)
        listOf("", "ab", "abcd", "xyz").forEach {
            assertTrue(runCatching { UpdateFiles.verifyStream(it.byteInputStream(),3,digest) }.isFailure)
        }
    }
    @Test fun recoveryAndEviction() = runBlocking {
        val stage = File(root.root,"files/updates")
        val cache = root.newFolder("cache")
        val apk = File(stage,"kadan-92.apk")
        UpdateFiles.exclusive(stage,3) {
            cache.deleteRecursively()
            it.writeText("apk")
            UpdateFiles.commit(it,apk,3)
        }
        val stale = File(stage,"kadan-old.part").apply { writeText("x") }
        UpdateFiles.exclusive(stage,3) {
            assertFalse(stale.exists())
            it.writeText("xx")
            assertTrue(runCatching { UpdateFiles.commit(it,apk,3) }.exceptionOrNull() is IOException)
        }
        assertEquals("apk",apk.readText())
        assertEquals(listOf(apk),stage.listFiles()!!.toList())
    }

    @Test fun cancellationAndDuplicate() = runBlocking {
        val stage = root.newFolder()
        val active = CompletableDeferred<File>()
        val job = launch { UpdateFiles.exclusive(stage,0) { active.complete(it);awaitCancellation() } }
        val pending = active.await()
        assertTrue(runCatching { UpdateFiles.exclusive(stage,0) {} }.exceptionOrNull() is UpdateFiles.Busy)
        assertTrue(pending.exists())
        job.cancelAndJoin()
        assertFalse(pending.exists())
        UpdateFiles.exclusive(stage,0) { assertTrue(it.exists()) }
    }

    @Test fun fullDiskAndInvalidPath() = runBlocking {
        assertThrows(UpdateFiles.Full::class.java) { UpdateFiles.requireSpace(1024,2048) }
        assertTrue(runCatching { UpdateFiles.exclusive(root.newFile(),0) {} }.exceptionOrNull() is IOException)
    }
}
