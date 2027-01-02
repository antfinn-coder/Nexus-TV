package org.nexustv.networking

import org.junit.Assert.assertEquals
import org.junit.Test

class TvFilesTest {
    @Test
    fun parsesListingWithFoldersFirst() {
        val output = "total 16\n" +
            "-rw-rw---- 1 root sdcard_rw 2048 2027-01-02 08:00 Video saya.mp4\n" +
            "drwxrws--- 2 u0_a1 media_rw 3452 2027-01-01 07:30 Download/\n"
        val files = TvFiles.parse(output)
        assertEquals(listOf("Download", "Video saya.mp4"), files.map { it.name })
        assertEquals(2048L, files[1].size)
        assertEquals(true, files[0].isFolder)
    }

    @Test
    fun cleansNamesAndStopsAtRoot() {
        assertEquals("a_b", TvFiles.cleanName("a/b"))
        assertEquals("file", TvFiles.cleanName(".."))
        assertEquals("/sdcard", TvFiles.parent("/sdcard"))
        assertEquals("/sdcard", TvFiles.parent("/sdcard/DCIM"))
        assertEquals("rm -- '/sdcard/it'\\''s'", TvFiles.delete("/sdcard/it's"))
    }
}
