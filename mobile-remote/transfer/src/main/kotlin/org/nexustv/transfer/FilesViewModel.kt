package org.nexustv.transfer

import android.app.Application
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import dadb.Dadb
import dadb.SyncResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okio.Buffer
import okio.ForwardingSink
import okio.ForwardingSource
import okio.sink
import okio.source
import org.nexustv.networking.TvAddress
import org.nexustv.networking.TvFile
import org.nexustv.networking.TvFiles
import org.nexustv.remote.TvConnection

data class FilesState(
    val path: String = TvFiles.ROOT,
    val files: List<TvFile> = emptyList(),
    val storage: String = "",
    val busy: Boolean = false,
    val progress: Float? = null,
    val message: String? = null,
)

class FilesViewModel(application: Application) : AndroidViewModel(application) {
    private val connection = TvConnection(application.filesDir)
    private val resolver = application.contentResolver
    private val mutable = MutableStateFlow(FilesState())
    val state: StateFlow<FilesState> = mutable.asStateFlow()

    fun open(address: TvAddress, path: String) = task(address) { tv ->
        show(tv, path)
    }

    fun delete(address: TvAddress, file: TvFile) {
        val path = "${mutable.value.path}/${file.name}"
        task(address) { tv ->
            val result = tv.shell(TvFiles.delete(path))
            show(tv, mutable.value.path)
            say(if (result.exitCode == 0) "Dihapus: ${file.name}" else result.allOutput.trim())
        }
    }

    /** Mengirim file dari HP ke folder yang sedang dibuka. File bernama sama akan ditimpa. */
    fun upload(address: TvAddress, uri: Uri) {
        val folder = mutable.value.path
        task(address) { tv ->
            var name = "file"
            var size = 0L
            resolver.query(uri, null, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameColumn = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeColumn = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (nameColumn >= 0) name = TvFiles.cleanName(cursor.getString(nameColumn) ?: name)
                    if (sizeColumn >= 0) size = cursor.getLong(sizeColumn)
                }
            }
            val input = checkNotNull(resolver.openInputStream(uri)) { "File tidak bisa dibuka" }
            var sent = 0L
            val source = object : ForwardingSource(input.source()) {
                override fun read(sink: Buffer, byteCount: Long): Long {
                    val read = super.read(sink, byteCount)
                    if (read > 0) {
                        sent += read
                        progress(sent, size)
                    }
                    return read
                }
            }
            val result = source.use { tv.push(it, "$folder/$name", FILE_MODE, System.currentTimeMillis()) }
            show(tv, folder)
            say(if (result is SyncResult.Failure) "Gagal: ${result.reason}" else "Terkirim: $name")
        }
    }

    /** Menyalin file dari TV ke lokasi yang dipilih pengguna di HP. */
    fun download(address: TvAddress, file: TvFile, target: Uri) {
        val path = "${mutable.value.path}/${file.name}"
        task(address) { tv ->
            val output = checkNotNull(resolver.openOutputStream(target)) { "Lokasi tidak bisa ditulis" }
            var received = 0L
            val sink = object : ForwardingSink(output.sink()) {
                override fun write(source: Buffer, byteCount: Long) {
                    super.write(source, byteCount)
                    received += byteCount
                    progress(received, file.size)
                }
            }
            val result = sink.use { tv.pull(it, path) }
            say(if (result is SyncResult.Failure) "Gagal: ${result.reason}" else "Tersimpan di HP: ${file.name}")
        }
    }

    private fun show(tv: Dadb, path: String) {
        val result = tv.shell(TvFiles.list(path))
        check(result.exitCode == 0) { result.allOutput.trim() }
        val storage = tv.shell(TvFiles.storage).output.trim()
        mutable.update { it.copy(path = path, files = TvFiles.parse(result.output), storage = storage, message = null) }
    }

    private fun progress(done: Long, total: Long) {
        if (total <= 0) return
        val value = (done.toFloat() / total).coerceAtMost(1f)
        if (value - (mutable.value.progress ?: 0f) >= 0.01f || value == 1f) {
            mutable.update { it.copy(progress = value) }
        }
    }

    private fun say(message: String) = mutable.update { it.copy(message = message) }

    /** Satu operasi pada satu waktu, dengan sambungan sendiri agar tombol remote tidak tertahan. */
    private fun task(address: TvAddress, block: (Dadb) -> Unit) {
        if (mutable.value.busy) return
        mutable.update { it.copy(busy = true, message = null, progress = null) }
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) { connection.newClient(address, TIMEOUT).use(block) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                say("Gagal: ${e.message}")
            } finally {
                mutable.update { it.copy(busy = false, progress = null) }
            }
        }
    }

    private companion object {
        const val TIMEOUT = 60_000
        const val FILE_MODE = 420 // 0644
    }
}
