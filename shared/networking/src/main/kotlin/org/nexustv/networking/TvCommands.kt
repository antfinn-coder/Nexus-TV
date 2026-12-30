package org.nexustv.networking

/** Tombol remote dan kode tombol Android yang sesuai. */
enum class RemoteKey(val code: Int) {
    UP(19), DOWN(20), LEFT(21), RIGHT(22), OK(23),
    BACK(4), HOME(3), MENU(82),
    PLAY_PAUSE(85), VOLUME_UP(24), VOLUME_DOWN(25), MUTE(164), POWER(26),
    ENTER(66), DELETE(67),
}

/** Menyusun perintah shell untuk TV. Semua teks dari pengguna dikutip dengan aman. */
object TvCommands {
    fun key(key: RemoteKey): String = "input keyevent ${key.code}"

    /** `input text` hanya mendukung ASCII; kembalikan null bila ada karakter lain. */
    fun text(value: String): String? {
        if (value.isEmpty() || value.any { it !in ' '..'~' }) return null
        return "input text ${quote(value.replace(" ", "%s"))}"
    }

    fun openUrl(value: String): String? {
        val url = value.trim()
        val web = url.startsWith("http://", true) || url.startsWith("https://", true)
        if (!web || url.any { it <= ' ' }) return null
        return "am start -a android.intent.action.VIEW -d ${quote(url)}"
    }

    fun quote(value: String): String = "'" + value.replace("'", "'\\''") + "'"
}
