package org.nexustv.remote.app

import android.text.format.Formatter
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.nexustv.installer.InstallViewModel
import org.nexustv.networking.TvAddress

@Composable
fun Installer(viewModel: InstallViewModel, address: TvAddress, tvName: String) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) viewModel.select(uri)
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Pasang APK ke TV", style = MaterialTheme.typography.titleMedium)
        FilledTonalButton(
            onClick = { picker.launch(arrayOf("application/vnd.android.package-archive", "application/octet-stream")) },
            enabled = !state.busy,
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Pilih file APK") }

        state.apk?.let { apk ->
            Text("${apk.label} ${apk.version}")
            Text("${apk.packageName} · ${Formatter.formatFileSize(context, apk.sizeBytes)}")
            Text("SHA-256: ${apk.sha256}", style = MaterialTheme.typography.bodySmall)
            Button(
                onClick = { viewModel.prepare(address, tvName) },
                enabled = !state.busy,
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Pasang sekarang") }
            FilledTonalButton(
                onClick = { viewModel.send(address, tvName) },
                enabled = !state.busy,
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Kirim saja, pasang di TV") }
        }
        state.progress?.let { value ->
            LinearProgressIndicator(progress = { value }, modifier = Modifier.fillMaxWidth())
            Text("${(value * 100).toInt()}%")
        }
        state.status?.let { Text(it, color = MaterialTheme.colorScheme.primary) }
        if (state.history.isNotEmpty()) {
            Text("Riwayat", style = MaterialTheme.typography.titleSmall)
            state.history.take(5).forEach { Text(it, style = MaterialTheme.typography.bodySmall) }
        }
    }

    val apk = state.apk
    val pending = state.pending
    if (apk != null && pending != null) {
        val compatible = pending.problems.isEmpty()
        AlertDialog(
            onDismissRequest = viewModel::cancel,
            title = { Text(if (compatible) "Pasang di ${pending.tvName}?" else "APK tidak cocok") },
            text = {
                Text(
                    if (compatible) {
                        "${apk.label} ${apk.version}\n${apk.packageName}\n\nTV tidak akan bertanya lagi. Pasang hanya APK dari sumber yang Anda percaya."
                    } else {
                        pending.problems.joinToString("\n")
                    },
                )
            },
            confirmButton = { if (compatible) TextButton(onClick = viewModel::confirm) { Text("Pasang") } },
            dismissButton = { TextButton(onClick = viewModel::cancel) { Text("Batal") } },
        )
    }
}
