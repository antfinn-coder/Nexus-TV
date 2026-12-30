package org.nexustv.remote

import android.app.Application
import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.nexustv.networking.RemoteKey
import org.nexustv.networking.TvAddress
import org.nexustv.networking.TvApp
import org.nexustv.networking.TvApps
import org.nexustv.networking.TvCommands

private val Context.devices by preferencesDataStore("devices")
private val SAVED = stringPreferencesKey("saved")

data class SavedTv(val address: TvAddress, val name: String)

data class RemoteState(
    val saved: List<SavedTv> = emptyList(),
    val connected: SavedTv? = null,
    val connecting: Boolean = false,
    val message: String? = null,
    val online: Boolean = true,
    val apps: List<TvApp> = emptyList(),
    val loadingApps: Boolean = false,
)

class RemoteViewModel(application: Application) : AndroidViewModel(application) {
    private val store = application.devices
    private val connection = TvConnection(application.filesDir)
    private val mutable = MutableStateFlow(RemoteState())
    val state: StateFlow<RemoteState> = mutable.asStateFlow()

    init {
        viewModelScope.launch {
            val saved = load()
            mutable.update { it.copy(saved = saved) }
            // Sambung otomatis ke TV yang terakhir dipakai.
            saved.firstOrNull()?.let { connect(it.address.toString()) }
        }
    }

    fun connect(input: String) {
        if (mutable.value.connecting) return
        val address = TvAddress.parse(input)
        if (address == null) {
            say("Masukkan alamat IP lokal TV, misalnya 192.168.1.20")
            return
        }
        mutable.update { it.copy(connecting = true, message = "Menyambung. Jika TV bertanya, pilih Izinkan.") }
        viewModelScope.launch {
            try {
                val tv = SavedTv(address, connection.connect(address).ifEmpty { address.host })
                val saved = listOf(tv) + mutable.value.saved.filterNot { it.address == address }
                save(saved)
                mutable.update { RemoteState(saved = saved, connected = tv) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                mutable.update {
                    it.copy(connecting = false, message = "Gagal menyambung. Periksa Wi-Fi, debugging di TV, dan dialog izin. (${e.message})")
                }
            }
        }
    }

    fun disconnect() {
        viewModelScope.launch {
            connection.disconnect()
            mutable.update { it.copy(connected = null, message = null, apps = emptyList(), loadingApps = false, online = true) }
        }
    }

    fun forget(tv: SavedTv) {
        viewModelScope.launch {
            val saved = mutable.value.saved - tv
            save(saved)
            mutable.update { it.copy(saved = saved) }
        }
    }

    fun press(key: RemoteKey) = send(TvCommands.key(key))

    fun sendText(text: String) {
        val command = TvCommands.text(text)
        if (command == null) say("Hanya huruf, angka, dan simbol biasa yang bisa dikirim") else send(command, "Teks terkirim")
    }

    fun openUrl(url: String) {
        val command = TvCommands.openUrl(url)
        if (command == null) say("URL harus diawali http:// atau https://") else send(command, "URL dibuka di TV")
    }

    fun loadApps() {
        if (mutable.value.loadingApps) return
        mutable.update { it.copy(loadingApps = true) }
        viewModelScope.launch {
            try {
                val apps = TvApps.parse(TvApps.queries.map { connection.run(it) })
                mutable.update {
                    it.copy(apps = apps, loadingApps = false, message = if (apps.isEmpty()) "TV tidak memberikan daftar aplikasi" else null)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                mutable.update { it.copy(loadingApps = false, message = "Gagal memuat aplikasi: ${e.message}") }
            }
        }
    }

    fun openApp(app: TvApp) = send(TvApps.open(app), "Membuka ${app.packageName}")

    /** Memeriksa sambungan, dan menyambung ulang bila terputus. */
    suspend fun checkConnection() {
        val tv = mutable.value.connected ?: return
        try {
            if (mutable.value.online) connection.run("echo ok") else connection.connect(tv.address)
            if (mutable.value.connected != tv) {
                connection.disconnect()
            } else if (!mutable.value.online) {
                mutable.update { it.copy(online = true, message = "Tersambung lagi") }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (mutable.value.connected == tv) {
                mutable.update { it.copy(online = false, message = "TV tidak merespons. Mencoba menyambung ulang...") }
            }
        }
    }

    private fun send(command: String, success: String? = null) {
        viewModelScope.launch {
            try {
                connection.run(command)
                mutable.update { it.copy(message = success) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                say("Perintah gagal: ${e.message}")
            }
        }
    }

    private fun say(message: String) = mutable.update { it.copy(message = message) }

    private suspend fun load(): List<SavedTv> = runCatching {
        store.data.first()[SAVED].orEmpty().lines().mapNotNull { line ->
            val address = TvAddress.parse(line.substringBefore('|')) ?: return@mapNotNull null
            SavedTv(address, line.substringAfter('|', address.host))
        }
    }.getOrDefault(emptyList())

    private suspend fun save(list: List<SavedTv>) {
        runCatching {
            store.edit { prefs -> prefs[SAVED] = list.joinToString("\n") { "${it.address}|${it.name.replace('\n', ' ')}" } }
        }
    }
}
