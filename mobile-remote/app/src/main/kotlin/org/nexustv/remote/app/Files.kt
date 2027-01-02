package org.nexustv.remote.app

import android.text.format.Formatter
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.nexustv.networking.TvAddress
import org.nexustv.networking.TvFile
import org.nexustv.networking.TvFiles
import org.nexustv.transfer.FilesViewModel

@Composable
fun Files(viewModel: FilesViewModel, address: TvAddress, onClose: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var selected by remember { mutableStateOf<TvFile?>(null) }
    var deleting by remember { mutableStateOf<TvFile?>(null) }
    var downloading by remember { mutableStateOf<TvFile?>(null) }
    // Tombol kembali di HP menutup layar file, bukan memutus sambungan.
    BackHandler(onBack = onClose)

    val upload = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) viewModel.upload(address, uri)
    }
    val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        val file = downloading
        if (uri != null && file != null) viewModel.download(address, file, uri)
    }

    LaunchedEffect(address) { viewModel.open(address, TvFiles.ROOT) }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row {
            TextButton(onClick = onClose) { Text("Kembali ke remote") }
            TextButton(
                onClick = { viewModel.open(address, TvFiles.parent(state.path)) },
                enabled = !state.busy && state.path != TvFiles.ROOT,
            ) { Text("Naik folder") }
        }
        Text(state.path, style = MaterialTheme.typography.titleMedium)
        Text(state.storage, style = MaterialTheme.typography.bodySmall)
        Button(onClick = { upload.launch(arrayOf("*/*")) }, enabled = !state.busy, modifier = Modifier.fillMaxWidth()) {
            Text("Kirim foto, video, audio, atau file ke folder ini")
        }
        state.progress?.let { value ->
            LinearProgressIndicator(progress = { value }, modifier = Modifier.fillMaxWidth())
        }
        if (state.busy) Text("Memproses...")
        state.message?.let { Text(it, color = MaterialTheme.colorScheme.primary) }
        state.files.forEach { file ->
            TextButton(
                onClick = {
                    if (file.isFolder) viewModel.open(address, "${state.path}/${file.name}") else selected = file
                },
                enabled = !state.busy,
                modifier = Modifier.fillMaxWidth(),
            ) { Text(if (file.isFolder) "[Folder] ${file.name}" else file.name, Modifier.fillMaxWidth()) }
        }
    }

    selected?.let { file ->
        AlertDialog(
            onDismissRequest = { selected = null },
            title = { Text(file.name) },
            text = { Text("${Formatter.formatFileSize(context, file.size)}\nDiubah: ${file.modified}") },
            confirmButton = {
                TextButton(onClick = {
                    downloading = file
                    selected = null
                    save.launch(file.name)
                }) { Text("Simpan ke HP") }
            },
            dismissButton = {
                TextButton(onClick = {
                    deleting = file
                    selected = null
                }) { Text("Hapus") }
            },
        )
    }
    deleting?.let { file ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("Hapus dari TV?") },
            text = { Text("${file.name} akan dihapus permanen.") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.delete(address, file)
                    deleting = null
                }) { Text("Hapus") }
            },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("Batal") } },
        )
    }
}
