package com.oneplus.newcolorxpsc.system

import java.io.File
import java.io.IOException
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class MediaImportTest {
    @get:Rule val folder = TemporaryFolder()
    private val prefix = "storage_tip_media"
    private val old get() = File(folder.root, "$prefix.gif")

    private fun import(data: String, allowVideo: Boolean = false) =
        AodMediaStore.importStream(folder.root, prefix, "", "", allowVideo) { data.byteInputStream() }

    @Test fun rejectedImportsPreservePreviousFileAndCleanUp() {
        old.writeText("original")
        assertFalse(import("0000ftypisom").ok)
        assertFalse(import("").ok)
        assertFalse(AodMediaStore.importStream(folder.root, prefix, "", "", false) {
            throw IOException("Provider unavailable")
        }.ok)
        assertEquals("original", old.readText())
        assertEquals(listOf(old), folder.root.listFiles()!!.toList())
    }

    @Test fun failedMovePreservesPreviousFile() {
        old.writeText("original")
        File(folder.root, "$prefix.mp4").mkdir()
        assertFalse(import("0000ftypisom", true).ok)
        assertEquals("original", old.readText())
        assertFalse(folder.root.list()!!.any { it.startsWith("import_tmp_") })
    }

    @Test fun replacesSameAndDifferentFormatsWithoutTouchingOtherSlots() {
        val banner = folder.newFile("about_banner_media.gif")
        old.writeText("original")
        assertTrue(import("GIF89a").ok)
        assertEquals("GIF89a", old.readText())
        assertEquals("video/mp4", import("0000ftypisom", true).mimeType)
        assertFalse(old.exists())
        assertTrue(banner.exists())
    }

    @Test fun photosInIsoContainersAreNotVideos() {
        for (brand in listOf("heic", "avif", "mif1")) {
            val result = import("0000ftyp$brand")
            assertEquals(AodMediaStore.TYPE_IMAGE, result.mediaType)
            assertTrue(result.mimeType.startsWith("image/"))
        }
    }
}
