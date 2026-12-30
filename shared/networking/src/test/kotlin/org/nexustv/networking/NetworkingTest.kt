package org.nexustv.networking

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NetworkingTest {
    @Test
    fun parsesLocalAddresses() {
        assertEquals(TvAddress("192.168.1.20", 5555), TvAddress.parse(" 192.168.1.20 "))
        assertEquals(TvAddress("10.0.0.5", 40123), TvAddress.parse("10.0.0.5:40123"))
        assertEquals(TvAddress("172.31.0.1", 5555), TvAddress.parse("172.31.0.1"))
    }

    @Test
    fun rejectsPublicOrBrokenAddresses() {
        listOf("8.8.8.8", "172.32.0.1", "192.168.1", "192.168.1.999", "tv.local", "192.168.1.2:0", "192.168.1.2:x", "")
            .forEach { assertNull(it, TvAddress.parse(it)) }
    }

    @Test
    fun buildsKeyCommand() {
        assertEquals("input keyevent 23", TvCommands.key(RemoteKey.OK))
    }

    @Test
    fun quotesTextSoItCannotRunOtherCommands() {
        assertEquals("input text 'a%sb;%sreboot'", TvCommands.text("a b; reboot"))
        assertEquals("input text 'it'\\''s'", TvCommands.text("it's"))
        assertNull(TvCommands.text("héllo"))
        assertNull(TvCommands.text("a\nb"))
    }

    @Test
    fun onlyOpensWebUrls() {
        assertEquals("am start -a android.intent.action.VIEW -d 'https://a.id/?x=1&y=2'", TvCommands.openUrl("https://a.id/?x=1&y=2"))
        assertNull(TvCommands.openUrl("file:///sdcard/x"))
        assertNull(TvCommands.openUrl("https://a.id/ x"))
    }
}
