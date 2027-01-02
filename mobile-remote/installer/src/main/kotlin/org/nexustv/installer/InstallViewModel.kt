package org.nexustv.installer

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.nexustv.networking.TvAddress
import org.nexustv.remote.TvConnection
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val Context.installs by preferencesDataStore("installs")
private val HISTORY = stringPreferencesKey("history")

/** Rencana yang menunggu persetujuan pengguna. */
data class PendingInstall(val address: TvAddress, val tvName: String, val problems: List<String>)

data class InstallState(
    val apk: ApkInfo? = null,
    val pending: PendingInstall? = null,
    val busy: Boolean = false,
    val progress: Float? = null,
    val status: String? = null,
    val history: List<String> = emptyList(),
)

class InstallViewModel(application: Application) : AndroidViewModel(application) {
    private val store = application.installs
    private val installer = TvInstaller(TvConnection(application.filesDir))
    private val mutable = MutableStateFlow(InstallState())
    val state: StateFlow<InstallState> = mutable.asStateFlow()

    init {
        viewModelScope.launch {
            val history = runCatching { store.data.first()[HISTORY] }.getOrNull().orEmpty().lines().filter { it.isNotBlank() }
            mutable.update { it.copy(history = history) }
        }
    }

    fun select(uri: Uri) = task("Membaca APK...") {
        mutable.update { it.copy(apk = null) }
        val apk = readApk(getApplication(), uri)
        mutable.update { it.copy(apk = apk, status = null) }
    }

    /** Memeriksa kecocokan, lalu meminta persetujuan sebelum memasang. */
    fun prepare(address: TvAddress, tvName: String) {
        val apk = mutable.value.apk ?: return
        task("Memeriksa TV...") {
            val problems = installer.problems(address, apk)
            mutable.update { it.copy(pending = PendingInstall(address, tvName, problems), status = null) }
        }
    }

    fun cancel() = mutable.update { it.copy(pending = null) }

    fun confirm() {
        val apk = mutable.value.apk ?: return
        val pending = mutable.value.pending ?: return
        if (pending.problems.isNotEmpty()) return
        mutable.update { it.copy(pending = null) }
        task("Mengirim ke ${pending.tvName}...") {
            val error = tracked("Pasang", apk, pending.tvName) {
                installer.install(pending.address, apk, ::progress)
            }
            say(if (error == null) "Berhasil dipasang di ${pending.tvName}" else "Gagal: $error")
        }
    }

    fun send(address: TvAddress, tvName: String) {
        val apk = mutable.value.apk ?: return
        task("Mengirim ke $tvName...") {
            val error = tracked("Kirim", apk, tvName) { installer.send(address, apk, ::progress) }
            say(if (error == null) "Tersimpan di folder Download TV. Buka dengan file manager di TV untuk memasang." else "Gagal: $error")
        }
    }

    private fun progress(value: Float) {
        // Hanya diperbarui tiap 1% agar layar tidak digambar ulang terus.
        val old = mutable.value.progress ?: 0f
        if (value - old < 0.01f && value < 1f) return
        mutable.update {
            it.copy(progress = value, status = if (value >= 1f) "Menunggu TV menyelesaikan..." else it.status)
        }
    }

    /** Menjalankan [block] dan mencatat hasilnya, termasuk kegagalan karena sambungan. */
    private suspend fun tracked(action: String, apk: ApkInfo, tv: String, block: () -> String?): String? {
        val error = try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            e.message ?: "Sambungan terputus"
        }
        val time = SimpleDateFormat("dd/MM HH:mm", Locale.getDefault()).format(Date())
        val result = if (error == null) "berhasil" else "gagal"
        val line = "$time · $action $result · ${apk.packageName} ${apk.version} · $tv".replace('\n', ' ')
        val history = (listOf(line) + mutable.value.history).take(20)
        mutable.update { it.copy(history = history) }
        runCatching { store.edit { it[HISTORY] = history.joinToString("\n") } }
        return error
    }

    private fun say(message: String) = mutable.update { it.copy(status = message) }

    private fun task(status: String, block: suspend () -> Unit) {
        if (mutable.value.busy) return
        mutable.update { it.copy(busy = true, status = status, progress = null) }
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) { block() }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                say("Gagal: ${e.message}")
            } finally {
                mutable.update { it.copy(busy = false, progress = null) }
            }
        }
    }
}
