package org.nexustv.remote.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.nexustv.discovery.ScanState
import org.nexustv.networking.Device
import org.nexustv.networking.DeviceKind

private fun label(kind: DeviceKind) = when (kind) {
    DeviceKind.ANDROID_TV -> "Android TV / Google TV"
    DeviceKind.ANDROID -> "Perangkat Android"
    DeviceKind.CAST -> "Perangkat Cast"
    DeviceKind.MEDIA -> "Perangkat media (DLNA/UPnP)"
    DeviceKind.OTHER -> "Perangkat lain"
}

@Composable
fun Scanner(
    state: ScanState,
    connecting: Boolean,
    onScan: () -> Unit,
    onPing: (Device) -> Unit,
    onConnect: (Device) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(onClick = onScan, enabled = !state.scanning, modifier = Modifier.fillMaxWidth()) {
            Text(if (state.scanning) "Memindai..." else if (state.scanned) "Pindai ulang" else "Scan jaringan")
        }
        state.localAddress?.let { Text("IP HP ini: $it", style = MaterialTheme.typography.bodySmall) }
        state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        if (state.scanned && state.devices.isEmpty()) {
            Text("Tidak ada perangkat yang terdeteksi. Pastikan Wi-Fi sama, atau masukkan IP TV secara manual.")
        }
        state.devices.forEach { device ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    Text(device.name, style = MaterialTheme.typography.titleMedium)
                    Text("${label(device.kind)} · ${device.ip} · terdeteksi")
                    Text(device.services.joinToString(), style = MaterialTheme.typography.bodySmall)
                    if (device.needsPairing) Text("Hanya wireless debugging dengan pairing, belum didukung.")
                    state.pings[device.ip]?.let { Text(it, color = MaterialTheme.colorScheme.primary) }
                    Row {
                        TextButton(onClick = { onPing(device) }) { Text("Tes ping") }
                        val android = device.kind == DeviceKind.ANDROID_TV || device.kind == DeviceKind.ANDROID
                        if (android && !device.needsPairing) {
                            TextButton(onClick = { onConnect(device) }, enabled = !connecting) { Text("Sambungkan") }
                        }
                    }
                }
            }
        }
    }
}
