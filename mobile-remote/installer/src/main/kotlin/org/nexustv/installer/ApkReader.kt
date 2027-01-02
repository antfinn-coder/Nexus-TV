package org.nexustv.installer

import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import org.nexustv.networking.ApkRules
import java.io.File
import java.security.MessageDigest
import java.util.zip.ZipFile

data class ApkInfo(
    val file: File,
    val label: String,
    val packageName: String,
    val version: String,
    val sizeBytes: Long,
    val sha256: String,
    val minSdk: Int,
    val abis: Set<String>,
)

/** Menyalin APK pilihan pengguna ke cache aplikasi lalu membaca informasinya. */
internal fun readApk(context: Context, uri: Uri): ApkInfo {
    val folder = File(context.cacheDir, "apk")
    folder.deleteRecursively()
    check(folder.mkdirs()) { "Tidak bisa membuat folder sementara" }
    val file = File(folder, "pilihan.apk")

    val digest = MessageDigest.getInstance("SHA-256")
    context.contentResolver.openInputStream(uri).use { input ->
        checkNotNull(input) { "File tidak bisa dibuka" }
        file.outputStream().use { output ->
            val buffer = ByteArray(64 * 1024)
            while (true) {
                val read = input.read(buffer)
                if (read < 0) break
                digest.update(buffer, 0, read)
                output.write(buffer, 0, read)
            }
        }
    }

    val manager: PackageManager = context.packageManager
    val info = checkNotNull(manager.getPackageArchiveInfo(file.path, 0)) {
        "Bukan APK yang valid. File .apks atau .xapk belum didukung."
    }
    val app = checkNotNull(info.applicationInfo) { "APK tidak berisi aplikasi" }
    app.sourceDir = file.path
    app.publicSourceDir = file.path

    val abis = ZipFile(file).use { zip ->
        zip.entries().asSequence().mapNotNull { ApkRules.abiOf(it.name) }.toSet()
    }
    return ApkInfo(
        file = file,
        label = app.loadLabel(manager).toString(),
        packageName = info.packageName,
        version = info.versionName.orEmpty(),
        sizeBytes = file.length(),
        sha256 = digest.digest().joinToString("") { "%02x".format(it) },
        minSdk = app.minSdkVersion,
        abis = abis,
    )
}
