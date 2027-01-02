package org.nexustv.networking

/** Aturan pemeriksaan APK sebelum dikirim. Murni Kotlin agar bisa diuji. */
object ApkRules {
    /** Daftar alasan APK tidak bisa dipasang di TV; kosong berarti cocok. */
    fun problems(minSdk: Int, apkAbis: Set<String>, tvSdk: Int, tvAbis: Set<String>): List<String> = buildList {
        if (minSdk > tvSdk) add("APK butuh Android API $minSdk, TV hanya API $tvSdk.")
        if (apkAbis.isNotEmpty() && apkAbis.none { it in tvAbis }) {
            add("APK untuk prosesor ${apkAbis.joinToString()}, TV mendukung ${tvAbis.joinToString()}.")
        }
    }

    /** Nama arsitektur dari entri seperti "lib/arm64-v8a/libx.so". */
    fun abiOf(entry: String): String? {
        val parts = entry.split('/')
        return if (parts.size >= 3 && parts[0] == "lib" && parts.last().endsWith(".so")) parts[1] else null
    }

    /** Nama file aman untuk disimpan di folder Download TV. */
    fun safeFileName(packageName: String, version: String): String =
        "${packageName}_$version".replace(Regex("[^A-Za-z0-9._-]"), "_").take(100) + ".apk"
}
