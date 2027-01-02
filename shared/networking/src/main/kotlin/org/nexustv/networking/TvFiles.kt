package org.nexustv.networking

data class TvFile(val name: String, val isFolder: Boolean, val size: Long, val modified: String)

/** Perintah dan pembacaan daftar file di penyimpanan bersama TV. */
object TvFiles {
    const val ROOT = "/sdcard"

    private val line = Regex("""^([d-])\S+\s+\d+\s+\S+\s+\S+\s+(\d+)\s+(\d{4}-\d\d-\d\d \d\d:\d\d)\s(.+)$""")

    fun list(path: String): String = "ls -lAp ${TvCommands.quote("$path/")}"

    fun delete(path: String): String = "rm -- ${TvCommands.quote(path)}"

    val storage = "df -h $ROOT"

    fun parse(output: String): List<TvFile> = output.lineSequence()
        .mapNotNull { text ->
            line.find(text.trimEnd())?.let {
                val (type, size, modified, name) = it.destructured
                TvFile(name.removeSuffix("/"), type == "d", size.toLong(), modified)
            }
        }
        .sortedWith(compareBy({ !it.isFolder }, { it.name.lowercase() }))
        .toList()

    /** Nama file dari HP yang aman dipakai sebagai satu bagian path. */
    fun cleanName(name: String): String =
        name.replace(Regex("""[/\\\u0000-\u001f]"""), "_").trim().takeLast(150).let {
            if (it.isEmpty() || it == "." || it == "..") "file" else it
        }

    fun parent(path: String): String = if (path == ROOT) ROOT else path.substringBeforeLast('/')
}
