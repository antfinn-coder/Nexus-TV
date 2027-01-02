package org.nexustv.networking

/** Satu temuan dari mDNS atau SSDP. [service] misalnya "_adb._tcp" atau "urn:...:MediaRenderer:1". */
data class Sighting(val ip: String, val name: String?, val service: String, val port: Int? = null)

enum class DeviceKind { ANDROID_TV, ANDROID, CAST, MEDIA, OTHER }

data class Device(
    val ip: String,
    val name: String,
    val services: Set<String> = emptySet(),
    val adbPort: Int? = null,
) {
    val kind: DeviceKind
        get() = when {
            services.any { it.startsWith("_androidtvremote") } -> DeviceKind.ANDROID_TV
            services.any { it.startsWith("_adb") } -> DeviceKind.ANDROID
            "_googlecast._tcp" in services -> DeviceKind.CAST
            services.any { "MediaRenderer" in it || "MediaServer" in it } -> DeviceKind.MEDIA
            else -> DeviceKind.OTHER
        }

    /** Hanya membuka wireless debugging dengan pairing, yang belum didukung. */
    val needsPairing: Boolean
        get() = "_adb-tls-connect._tcp" in services && "_adb._tcp" !in services

    val connectAddress: String get() = "$ip:${adbPort ?: TvAddress.DEFAULT_PORT}"
}

object Discovery {
    val mdnsTypes = listOf(
        "_androidtvremote2._tcp", "_adb._tcp", "_adb-tls-connect._tcp", "_googlecast._tcp",
    )

    const val SSDP_SEARCH = "M-SEARCH * HTTP/1.1\r\n" +
        "HOST: 239.255.255.250:1900\r\n" +
        "MAN: \"ssdp:discover\"\r\n" +
        "MX: 2\r\n" +
        "ST: ssdp:all\r\n\r\n"

    fun parseSsdp(ip: String, response: String): Sighting? {
        val lines = response.lines()
        if (!lines.first().startsWith("HTTP/1.1 200")) return null
        val type = lines.firstOrNull { it.startsWith("ST:", ignoreCase = true) }?.substringAfter(':')?.trim()
        return type?.takeIf { it.isNotEmpty() }?.let { Sighting(ip, null, it) }
    }

    /** Menggabungkan temuan per alamat IP. Alamat di luar jaringan lokal diabaikan. */
    fun merge(devices: List<Device>, sighting: Sighting): List<Device> {
        if (TvAddress.parse(sighting.ip) == null) return devices
        val old = devices.firstOrNull { it.ip == sighting.ip } ?: Device(sighting.ip, sighting.ip)
        // Nama dari mDNS Android TV lebih enak dibaca daripada nama layanan lain.
        val better = sighting.name?.takeIf { old.name == old.ip || sighting.service.startsWith("_androidtvremote") }
        val updated = old.copy(
            name = better ?: old.name,
            services = old.services + sighting.service,
            adbPort = if (sighting.service == "_adb._tcp") sighting.port ?: old.adbPort else old.adbPort,
        )
        return (devices.filterNot { it.ip == sighting.ip } + updated).sortedWith(compareBy({ it.kind }, { it.ip }))
    }
}
