package org.nexustv.discovery

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.nexustv.networking.Device
import org.nexustv.networking.Discovery

data class ScanState(
    val scanning: Boolean = false,
    val scanned: Boolean = false,
    val devices: List<Device> = emptyList(),
    val pings: Map<String, String> = emptyMap(),
    val localAddress: String? = null,
    val error: String? = null,
)

class ScanViewModel(application: Application) : AndroidViewModel(application) {
    private val scanner = NetworkScanner(application)
    private val mutable = MutableStateFlow(ScanState())
    val state: StateFlow<ScanState> = mutable.asStateFlow()

    fun scan() {
        if (mutable.value.scanning) return
        val local = runCatching { scanner.localAddress() }.getOrNull()
        mutable.value = ScanState(scanning = true, localAddress = local)
        viewModelScope.launch {
            try {
                scanner.scan().collect { sighting ->
                    mutable.update { it.copy(devices = Discovery.merge(it.devices, sighting)) }
                }
                mutable.update { it.copy(scanning = false, scanned = true) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                mutable.update { it.copy(scanning = false, scanned = true, error = "Scan gagal: ${e.message}") }
            }
        }
    }

    fun ping(device: Device) {
        viewModelScope.launch {
            mutable.update { it.copy(pings = it.pings + (device.ip to "Memeriksa...")) }
            val result = scanner.ping(device.ip, device.adbPort ?: 5555)
            mutable.update { it.copy(pings = it.pings + (device.ip to result)) }
        }
    }
}
