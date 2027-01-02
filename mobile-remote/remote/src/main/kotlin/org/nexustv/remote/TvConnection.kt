package org.nexustv.remote

import dadb.AdbKeyPair
import dadb.Dadb
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.nexustv.networking.TvAddress
import java.io.File

/** Satu sambungan ADB ke TV. Perintah dijalankan berurutan. */
class TvConnection(private val keyDir: File) {
    private val mutex = Mutex()
    private var dadb: Dadb? = null

    /** Menyambung dan mengembalikan nama model TV. TV baru akan menampilkan dialog persetujuan. */
    suspend fun connect(address: TvAddress): String = mutex.withLock {
        withContext(Dispatchers.IO) {
            closeCurrent()
            val client = newClient(address, READ_TIMEOUT)
            try {
                val model = client.shell("getprop ro.product.model").output.trim()
                dadb = client
                model
            } catch (e: Exception) {
                runCatching { client.close() }
                throw e
            }
        }
    }

    suspend fun run(command: String): String = mutex.withLock {
        withContext(Dispatchers.IO) {
            val client = checkNotNull(dadb) { "Belum tersambung" }
            val response = client.shell(command)
            check(response.exitCode == 0 && !response.allOutput.contains("Error:")) {
                response.allOutput.trim().ifEmpty { "Perintah gagal" }
            }
            response.output
        }
    }

    suspend fun disconnect() = mutex.withLock { withContext(Dispatchers.IO) { closeCurrent() } }

    private fun closeCurrent() {
        runCatching { dadb?.close() }
        dadb = null
    }

    /** Sambungan terpisah dengan identitas yang sama, misalnya untuk kirim file. Pemanggil yang menutupnya. */
    fun newClient(address: TvAddress, readTimeout: Int): Dadb =
        Dadb.create(address.host, address.port, keyPair(), CONNECT_TIMEOUT, readTimeout)

    /** Kunci identitas HP, dibuat sekali dan disimpan di penyimpanan privat aplikasi. */
    private fun keyPair(): AdbKeyPair {
        val private = File(keyDir, "adbkey")
        val public = File(keyDir, "adbkey.pub")
        if (!private.exists() || !public.exists()) AdbKeyPair.generate(private, public)
        return AdbKeyPair.read(private, public)
    }

    private companion object {
        const val CONNECT_TIMEOUT = 5_000
        // Cukup lama agar pengguna sempat menyetujui dialog di TV.
        const val READ_TIMEOUT = 30_000
    }
}
