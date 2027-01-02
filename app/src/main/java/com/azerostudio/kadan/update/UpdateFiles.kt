package com.azerostudio.kadan.update

import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.nio.file.StandardCopyOption.ATOMIC_MOVE
import java.nio.file.StandardCopyOption.REPLACE_EXISTING
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex

/** One process owns all update jobs. Never place installer payloads in evictable cache. */
internal object UpdateFiles {
    private val lock = Mutex()
    class Busy : IOException()
    class Full : IOException()

    fun verifyStream(input: java.io.InputStream, size: Long, expected: String) {
        val hash = java.security.MessageDigest.getInstance("SHA-256")
        val buffer = ByteArray(65536)
        var count = 0L
        while (true) {
            val n = input.read(buffer)
            if (n < 0) break
            count += n
            require(count <= size)
            hash.update(buffer,0,n)
        }
        require(count > 0 && count == size && hash.digest().joinToString("") { "%02x".format(it) } == expected)
    }

    fun requireSpace(free: Long, remaining: Long) {
        if (remaining < 0 || free - 1024 * 1024 < remaining) throw Full()
    }

    suspend fun <T> exclusive(dir: File, expected: Long, action: suspend (File) -> T): T {
        if (!lock.tryLock()) throw Busy()
        try {
            if (!dir.isDirectory && !dir.mkdirs() && !dir.isDirectory) throw IOException()
            val files = dir.listFiles() ?: throw IOException()
            files.filter { it.name.startsWith("kadan-") && (it.extension == "part" ||
                (it.extension == "apk" && System.currentTimeMillis() - it.lastModified() > 86400000L)) }
                .forEach { it.delete() }
            requireSpace(dir.usableSpace, expected.coerceAtLeast(0))
            val tmp = File.createTempFile("kadan-", ".part", dir)
            try {
                return action(tmp)
            } finally {
                tmp.delete()
            }
        } finally {
            lock.unlock()
        }
    }

    suspend fun commit(tmp: File, target: File, size: Long) {
        if (size <= 0 || tmp.length() != size || tmp.parentFile != target.parentFile) throw IOException()
        currentCoroutineContext().ensureActive()
        Files.move(tmp.toPath(), target.toPath(), ATOMIC_MOVE, REPLACE_EXISTING)
    }
}
