package org.nexustv.discovery

import android.content.Context
import android.net.ConnectivityManager
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.net.wifi.WifiManager
import android.os.SystemClock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.nexustv.networking.Discovery
import org.nexustv.networking.Sighting
import java.net.ConnectException
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.Inet4Address
import java.net.InetSocketAddress
import java.net.Socket
import java.net.SocketTimeoutException
import kotlin.coroutines.resume

/** Mendengarkan pengumuman perangkat di Wi-Fi. Tidak menyapu alamat atau port. */
class NetworkScanner(context: Context) {
    private val context = context.applicationContext
    private val nsd = this.context.getSystemService(NsdManager::class.java)

    /** Alamat IPv4 HP di jaringan aktif, misalnya "192.168.1.7/24". */
    fun localAddress(): String? {
        val connectivity = context.getSystemService(ConnectivityManager::class.java)
        val link = connectivity.getLinkProperties(connectivity.activeNetwork ?: return null) ?: return null
        return link.linkAddresses.firstOrNull { it.address is Inet4Address }
            ?.let { "${it.address.hostAddress}/${it.prefixLength}" }
    }

    fun scan(durationMillis: Long = 8_000): Flow<Sighting> = channelFlow {
        val lock = context.getSystemService(WifiManager::class.java)?.createMulticastLock("nexus-scan")
        lock?.setReferenceCounted(false)
        val found = Channel<NsdServiceInfo>(Channel.UNLIMITED)
        val listeners = mutableListOf<NsdManager.DiscoveryListener>()
        try {
            runCatching { lock?.acquire() }
            Discovery.mdnsTypes.forEach { type ->
                val listener = listener { found.trySend(it) }
                if (runCatching { nsd.discoverServices(type, NsdManager.PROTOCOL_DNS_SD, listener) }.isSuccess) {
                    listeners += listener
                }
            }
            coroutineScope {
                launch(Dispatchers.IO) { runCatching { ssdp(durationMillis) { trySend(it) } } }
                // Android lama hanya bisa menerjemahkan satu layanan pada satu waktu.
                val resolver = launch {
                    for (service in found) {
                        val info = withTimeoutOrNull(2_000) { resolve(service) } ?: continue
                        val ip = info.host?.hostAddress ?: continue
                        val type = info.serviceType.trim('.')
                        send(Sighting(ip, info.serviceName, type, info.port))
                    }
                }
                delay(durationMillis)
                resolver.cancel()
            }
        } finally {
            listeners.forEach { runCatching { nsd.stopServiceDiscovery(it) } }
            runCatching { lock?.release() }
        }
    }.flowOn(Dispatchers.Default)

    private fun listener(onFound: (NsdServiceInfo) -> Unit) = object : NsdManager.DiscoveryListener {
        override fun onServiceFound(serviceInfo: NsdServiceInfo) = onFound(serviceInfo)
        override fun onServiceLost(serviceInfo: NsdServiceInfo) = Unit
        override fun onDiscoveryStarted(serviceType: String) = Unit
        override fun onDiscoveryStopped(serviceType: String) = Unit
        override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) = Unit
        override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) = Unit
    }

    @Suppress("DEPRECATION")
    private suspend fun resolve(service: NsdServiceInfo): NsdServiceInfo? = suspendCancellableCoroutine { result ->
        val listener = object : NsdManager.ResolveListener {
            override fun onResolveFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {
                if (result.isActive) result.resume(null)
            }

            override fun onServiceResolved(serviceInfo: NsdServiceInfo) {
                if (result.isActive) result.resume(serviceInfo)
            }
        }
        if (runCatching { nsd.resolveService(service, listener) }.isFailure) result.resume(null)
    }

    private suspend fun ssdp(durationMillis: Long, onFound: (Sighting) -> Unit) = coroutineScope {
        DatagramSocket().use { socket ->
            socket.soTimeout = 500
            val data = Discovery.SSDP_SEARCH.toByteArray()
            socket.send(DatagramPacket(data, data.size, InetSocketAddress("239.255.255.250", 1900)))
            val end = SystemClock.elapsedRealtime() + durationMillis
            val buffer = ByteArray(2048)
            while (isActive && SystemClock.elapsedRealtime() < end) {
                val packet = DatagramPacket(buffer, buffer.size)
                try {
                    socket.receive(packet)
                } catch (_: SocketTimeoutException) {
                    continue
                }
                val ip = packet.address.hostAddress ?: continue
                Discovery.parseSsdp(ip, String(packet.data, 0, packet.length))?.let(onFound)
            }
        }
    }

    /**
     * Mencoba satu port pada satu perangkat yang dipilih pengguna.
     * Penolakan sambungan tetap berarti perangkatnya menyala.
     */
    suspend fun ping(ip: String, port: Int): String = withContext(Dispatchers.IO) {
        val start = SystemClock.elapsedRealtime()
        fun elapsed() = SystemClock.elapsedRealtime() - start
        try {
            Socket().use { it.connect(InetSocketAddress(ip, port), 2_000) }
            "Online, ${elapsed()} ms, port $port terbuka"
        } catch (_: ConnectException) {
            "Tidak bisa menyambung ke port $port (debugging mungkin mati)"
        } catch (_: Exception) {
            "Tidak merespons dalam 2 detik"
        }
    }
}
