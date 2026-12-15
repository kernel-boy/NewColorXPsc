package com.oneplus.newcolorxpsc.ui

import java.io.IOException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class ApkTransferTest {
    @get:Rule val folder = TemporaryFolder()

    @Test fun interruptedResponseResumesAtLastWrittenByte() {
        val file = folder.newFile()
        assertThrows(IOException::class.java) {
            runBlocking { receiveApk(file, 6, 200, null, "abc".byteInputStream()) {} }
        }
        assertEquals(3L, file.length())
        var bytes = 0L
        runBlocking {
            receiveApk(file, 6, 206, "bytes 3-5/6", "def".byteInputStream()) { bytes = it }
        }
        assertEquals(6L, bytes)
        assertEquals("abcdef", file.readText())
    }

    @Test fun serverIgnoringRangeRestartsWithoutDuplication() = runBlocking {
        val file = folder.newFile().apply { writeText("old") }
        receiveApk(file, 4, 200, null, "test".byteInputStream()) {}
        assertEquals("test", file.readText())
        assertTrue(matchesDigest(file, "9f86d081884c7d659a2feaa0c55ad015a3bf4f1b2b0b822cd15d6c15b0f00a08"))
        assertFalse(matchesDigest(file, "0".repeat(64)))
    }

    @Test fun wrongRangeAndServerErrorsPreservePartialFile() {
        val file = folder.newFile().apply { writeText("ab") }
        for (code in listOf(206, 403, 404, 416, 500)) {
            assertThrows(IOException::class.java) {
                runBlocking { receiveApk(file, 4, code, "bytes 1-3/4", "xyz".byteInputStream()) {} }
            }
            assertEquals("ab", file.readText())
        }
    }

    @Test fun rejectOversizeOrUnverifiableAsset() {
        val hash = "a".repeat(64)
        assertTrue(validAsset(4507682L, hash))
        assertFalse(validAsset(0, hash))
        assertFalse(validAsset(Long.MAX_VALUE, hash))
        assertFalse(validAsset(100, "../file"))
        assertFalse(validAsset(100, ""))
    }
}
