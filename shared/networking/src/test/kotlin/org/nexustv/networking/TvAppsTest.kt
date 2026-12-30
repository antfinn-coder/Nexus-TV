package org.nexustv.networking

import org.junit.Assert.assertEquals
import org.junit.Test

class TvAppsTest {
    private val output = """
        2 activities found:
          Activity #0:
            priority=0 preferredOrder=0 match=0x108000 specificIndex=-1 isDefault=false
            com.b.app/.Main
          Activity #1:
            priority=0 preferredOrder=0 match=0x108000 specificIndex=-1 isDefault=false
            com.a.app/com.a.app.Start${'$'}Alias
    """.trimIndent()

    @Test
    fun parsesAndKeepsFirstEntryPerPackage() {
        val apps = TvApps.parse(listOf(output, "    com.b.app/.Other", "No activities found"))
        assertEquals(listOf("com.a.app", "com.b.app"), apps.map { it.packageName })
        assertEquals(".Main", apps[1].activity)
    }

    @Test
    fun quotesComponentWhenOpening() {
        assertEquals("am start -n 'com.a/.B\$C'", TvApps.open(TvApp("com.a", ".B\$C")))
    }
}
