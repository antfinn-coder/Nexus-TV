package org.nexustv.networking

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DiscoveryTest {
    @Test
    fun parsesSsdpReply() {
        val reply = "HTTP/1.1 200 OK\r\nST: urn:schemas-upnp-org:device:MediaRenderer:1\r\n\r\n"
        assertEquals("urn:schemas-upnp-org:device:MediaRenderer:1", Discovery.parseSsdp("192.168.1.9", reply)?.service)
        assertNull(Discovery.parseSsdp("192.168.1.9", "NOTIFY * HTTP/1.1\r\n"))
        assertNull(Discovery.parseSsdp("192.168.1.9", ""))
    }

    @Test
    fun mergesByIpAndPrefersTvName() {
        var list = Discovery.merge(emptyList(), Sighting("192.168.1.5", "adb-123", "_adb._tcp", 5555))
        list = Discovery.merge(list, Sighting("192.168.1.5", "TV Ruang Tamu", "_androidtvremote2._tcp", 6466))
        assertEquals(1, list.size)
        assertEquals("TV Ruang Tamu", list[0].name)
        assertEquals(DeviceKind.ANDROID_TV, list[0].kind)
        assertEquals("192.168.1.5:5555", list[0].connectAddress)
    }

    @Test
    fun ignoresNonLocalAddressesAndFlagsPairingOnly() {
        assertTrue(Discovery.merge(emptyList(), Sighting("8.8.8.8", "x", "_adb._tcp")).isEmpty())
        val list = Discovery.merge(emptyList(), Sighting("10.0.0.2", null, "_adb-tls-connect._tcp", 41000))
        assertTrue(list[0].needsPairing)
        assertEquals("10.0.0.2:5555", list[0].connectAddress)
    }
}
