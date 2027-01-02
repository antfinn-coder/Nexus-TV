package org.nexustv.installer

import dadb.Dadb
import dadb.InstallResult
import dadb.SyncResult
import okio.Buffer
import okio.ForwardingSource
import okio.Source
import okio.source
import org.nexustv.networking.ApkRules
import org.nexustv.networking.TvAddress
import org.nexustv.remote.TvConnection
import java.io.File

/** Operasi file ke TV. Semua fungsi memblokir; panggil di Dispatchers.IO. */
internal class TvInstaller(private val connection: TvConnection) {

    fun problems(address: TvAddress, apk: ApkInfo): List<String> = use(address) { tv ->
        val sdk = tv.shell("getprop ro.build.version.sdk").output.trim().toInt()
        val abis = tv.shell("getprop ro.product.cpu.abilist").output.trim().split(',').toSet()
        ApkRules.problems(apk.minSdk, apk.abis, sdk, abis)
    }

    /** Memasang lewat package manager TV. Mengembalikan null bila berhasil. */
    fun install(address: TvAddress, apk: ApkInfo, onProgress: (Float) -> Unit): String? = use(address) { tv ->
        val result = if (tv.supportsFeature("cmd")) {
            counting(apk.file, onProgress).use { tv.install(it, apk.sizeBytes, "-r") }
        } else {
            tv.install(apk.file, "-r")
        }
        when (result) {
            InstallResult.Success -> null
            is InstallResult.Failure -> result.reason.trim()
        }
    }

    /** Hanya menyalin ke folder Download; pemasangan dilakukan dan disetujui di TV. */
    fun send(address: TvAddress, apk: ApkInfo, onProgress: (Float) -> Unit): String? = use(address) { tv ->
        val target = "/sdcard/Download/" + ApkRules.safeFileName(apk.packageName, apk.version)
        val result = counting(apk.file, onProgress).use {
            tv.push(it, target, FILE_MODE, System.currentTimeMillis())
        }
        when (result) {
            SyncResult.Success -> null
            is SyncResult.Failure -> result.reason
        }
    }

    private fun <T> use(address: TvAddress, block: (Dadb) -> T): T =
        connection.newClient(address, TIMEOUT).use(block)

    private fun counting(file: File, onProgress: (Float) -> Unit): Source {
        val total = file.length().coerceAtLeast(1)
        return object : ForwardingSource(file.source()) {
            private var sent = 0L

            override fun read(sink: Buffer, byteCount: Long): Long {
                val read = super.read(sink, byteCount)
                if (read > 0) {
                    sent += read
                    onProgress(sent.toFloat() / total)
                }
                return read
            }
        }
    }

    private companion object {
        // TV lambat bisa butuh beberapa menit untuk memverifikasi APK besar.
        const val TIMEOUT = 180_000
        const val FILE_MODE = 420 // 0644
    }
}
