package org.nexustv.remote.app

import android.content.ClipboardManager
import android.content.Intent
import android.os.Bundle
import android.speech.RecognizerIntent
import android.view.HapticFeedbackConstants
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import kotlin.math.abs
import kotlinx.coroutines.delay
import org.nexustv.discovery.ScanViewModel
import org.nexustv.installer.InstallViewModel
import org.nexustv.networking.RemoteKey
import org.nexustv.remote.RemoteState
import org.nexustv.remote.RemoteViewModel
import org.nexustv.transfer.FilesViewModel

private val Colors = darkColorScheme(
    primary = Color(0xFF7CC4FF),
    onPrimary = Color(0xFF00263F),
    background = Color(0xFF070B18),
    surface = Color(0xFF151C30),
)

class MainActivity : ComponentActivity() {
    private val viewModel: RemoteViewModel by viewModels()
    private val scanner: ScanViewModel by viewModels()
    private val installer: InstallViewModel by viewModels()
    private val files: FilesViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val state by viewModel.state.collectAsStateWithLifecycle()
            MaterialTheme(colorScheme = Colors) {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    Column(
                        Modifier
                            .safeDrawingPadding()
                            .imePadding()
                            .verticalScroll(rememberScrollState())
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text("NEXUS TV Remote", style = MaterialTheme.typography.headlineSmall)
                        state.message?.let { Text(it, color = MaterialTheme.colorScheme.primary) }
                        var showFiles by rememberSaveable { mutableStateOf(false) }
                        val tv = state.connected
                        if (tv == null) {
                            Devices(state)
                        } else if (showFiles) {
                            Files(files, tv.address) { showFiles = false }
                        } else {
                            TextButton(onClick = { showFiles = true }) { Text("File di TV") }
                            Remote(state)
                        }
                    }
                }
                BackHandler(enabled = state.connected != null) { viewModel.disconnect() }
            }
        }
    }

    @Composable
    private fun Devices(state: RemoteState) {
        var input by rememberSaveable { mutableStateOf("") }
        val scan by scanner.state.collectAsStateWithLifecycle()
        Scanner(
            state = scan,
            connecting = state.connecting,
            onScan = scanner::scan,
            onPing = scanner::ping,
            onConnect = { viewModel.connect(it.connectAddress) },
        )
        OutlinedTextField(
            value = input,
            onValueChange = { input = it },
            label = { Text("Alamat IP TV") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        Button(onClick = { viewModel.connect(input) }, enabled = !state.connecting, modifier = Modifier.fillMaxWidth()) {
            Text(if (state.connecting) "Menyambung..." else "Sambungkan")
        }
        Text("Di TV, aktifkan Opsi Developer lalu debugging jaringan. IP TV ada di pengaturan Wi-Fi TV.")
        state.saved.forEach { tv ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                FilledTonalButton(
                    onClick = { viewModel.connect(tv.address.toString()) },
                    enabled = !state.connecting,
                    modifier = Modifier.weight(1f),
                ) { Text("${tv.name} (${tv.address.host})") }
                TextButton(onClick = { viewModel.forget(tv) }) { Text("Lupakan") }
            }
        }
    }

    @Composable
    private fun Remote(state: RemoteState) {
        var touchpad by rememberSaveable { mutableStateOf(false) }
        var text by rememberSaveable { mutableStateOf("") }
        var url by rememberSaveable { mutableStateOf("") }

        // Periksa sambungan hanya selama layar ini terlihat.
        val owner = LocalLifecycleOwner.current
        LaunchedEffect(owner) {
            owner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                while (true) {
                    viewModel.checkConnection()
                    delay(10_000)
                }
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            val status = if (state.online) "Online" else "Offline"
            Text("$status: ${state.connected?.name}", Modifier.weight(1f))
            TextButton(onClick = viewModel::disconnect) { Text("Putuskan") }
        }
        Keys("Daya" to RemoteKey.POWER, "Home" to RemoteKey.HOME, "Menu" to RemoteKey.MENU)
        TextButton(onClick = { touchpad = !touchpad }) { Text(if (touchpad) "Pakai tombol arah" else "Pakai touchpad") }
        if (touchpad) {
            Touchpad()
        } else {
            Keys(null, "Atas" to RemoteKey.UP, null)
            Keys("Kiri" to RemoteKey.LEFT, "OK" to RemoteKey.OK, "Kanan" to RemoteKey.RIGHT)
            Keys(null, "Bawah" to RemoteKey.DOWN, null)
        }
        Keys("Back" to RemoteKey.BACK, "Play/Pause" to RemoteKey.PLAY_PAUSE, "Mute" to RemoteKey.MUTE)
        Keys("Vol -" to RemoteKey.VOLUME_DOWN, "Vol +" to RemoteKey.VOLUME_UP)

        OutlinedTextField(text, { text = it }, Modifier.fillMaxWidth(), label = { Text("Ketik teks untuk TV") }, singleLine = true)
        Button(onClick = { viewModel.sendText(text) }, modifier = Modifier.fillMaxWidth()) { Text("Kirim teks") }
        Keys("Hapus" to RemoteKey.DELETE, "Enter" to RemoteKey.ENTER)
        VoiceButton { text = it }
        ClipboardButton()

        OutlinedTextField(url, { url = it }, Modifier.fillMaxWidth(), label = { Text("URL (https://...)") }, singleLine = true)
        Button(onClick = { viewModel.openUrl(url) }, modifier = Modifier.fillMaxWidth()) { Text("Buka URL di TV") }

        FilledTonalButton(onClick = viewModel::loadApps, enabled = !state.loadingApps, modifier = Modifier.fillMaxWidth()) {
            Text(if (state.loadingApps) "Memuat..." else "Muat daftar aplikasi TV")
        }
        state.apps.forEach { app ->
            TextButton(onClick = { viewModel.openApp(app) }, modifier = Modifier.fillMaxWidth()) { Text(app.packageName) }
        }

        state.connected?.let { Installer(installer, it.address, it.name) }
    }

    /** Suara diubah menjadi teks oleh layanan suara HP; hasilnya diperiksa dulu sebelum dikirim. */
    @Composable
    private fun VoiceButton(onResult: (String) -> Unit) {
        val context = LocalContext.current
        var unavailable by remember { mutableStateOf(false) }
        val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()?.let(onResult)
        }
        FilledTonalButton(
            onClick = {
                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                    .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    .putExtra(RecognizerIntent.EXTRA_PROMPT, context.applicationInfo.loadLabel(context.packageManager).toString())
                unavailable = runCatching { launcher.launch(intent) }.isFailure
            },
            modifier = Modifier.fillMaxWidth(),
        ) { Text(if (unavailable) "Input suara tidak tersedia di HP ini" else "Isi teks dengan suara") }
    }

    /** Clipboard hanya dibaca saat tombol ditekan, dan dikirim setelah disetujui. */
    @Composable
    private fun ClipboardButton() {
        val context = LocalContext.current
        var preview by remember { mutableStateOf<String?>(null) }
        FilledTonalButton(
            onClick = {
                val clipboard = context.getSystemService(ClipboardManager::class.java)
                preview = clipboard?.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.text?.toString().orEmpty()
            },
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Kirim clipboard") }
        preview?.let { content ->
            AlertDialog(
                onDismissRequest = { preview = null },
                title = { Text("Kirim ke TV?") },
                text = { Text(if (content.isEmpty()) "Clipboard tidak berisi teks." else content.take(500)) },
                confirmButton = {
                    if (content.isNotEmpty()) {
                        TextButton(onClick = {
                            viewModel.sendText(content)
                            preview = null
                        }) { Text("Kirim") }
                    }
                },
                dismissButton = { TextButton(onClick = { preview = null }) { Text("Batal") } },
            )
        }
    }

    /** Satu baris tombol; null menyisakan ruang kosong. */
    @Composable
    private fun Keys(vararg keys: Pair<String, RemoteKey>?) {
        val view = LocalView.current
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            keys.forEach { entry ->
                if (entry == null) {
                    Box(Modifier.weight(1f))
                } else {
                    FilledTonalButton(
                        onClick = {
                            view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                            viewModel.press(entry.second)
                        },
                        modifier = Modifier.weight(1f).height(60.dp),
                    ) { Text(entry.first, maxLines = 1) }
                }
            }
        }
    }

    /** Geser untuk arah, ketuk untuk OK. */
    @Composable
    private fun Touchpad() {
        val view = LocalView.current
        val press by rememberUpdatedState { key: RemoteKey ->
            view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
            viewModel.press(key)
        }
        val drag = remember { floatArrayOf(0f, 0f) }
        Box(
            Modifier
                .fillMaxWidth()
                .height(240.dp)
                .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(20.dp))
                .pointerInput(Unit) { detectTapGestures(onTap = { press(RemoteKey.OK) }) }
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = {
                            drag[0] = 0f
                            drag[1] = 0f
                        },
                        onDragEnd = {
                            val move = Offset(drag[0], drag[1])
                            if (move.getDistance() > 48.dp.toPx()) {
                                press(
                                    if (abs(move.x) > abs(move.y)) {
                                        if (move.x > 0) RemoteKey.RIGHT else RemoteKey.LEFT
                                    } else {
                                        if (move.y > 0) RemoteKey.DOWN else RemoteKey.UP
                                    },
                                )
                            }
                        },
                    ) { change, amount ->
                        change.consume()
                        drag[0] += amount.x
                        drag[1] += amount.y
                    }
                },
            contentAlignment = Alignment.Center,
        ) { Text("Geser untuk arah, ketuk untuk OK") }
    }
}
