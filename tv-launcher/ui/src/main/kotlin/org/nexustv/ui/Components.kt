@file:OptIn(ExperimentalTvMaterial3Api::class)

package org.nexustv.ui

import android.text.format.DateFormat
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.nativeKeyCode
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.tv.material3.Border
import androidx.tv.material3.Button
import androidx.tv.material3.Card
import androidx.tv.material3.CardDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import kotlinx.coroutines.delay
import org.nexustv.apps.AppArt
import org.nexustv.models.AppEntry
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Pemuat gambar aplikasi, disediakan oleh Activity. */
val LocalArtLoader = staticCompositionLocalOf<suspend (AppEntry) -> AppArt?> { { null } }

@Composable
fun AppCard(
    app: AppEntry,
    width: Dp,
    opacityPercent: Int,
    animate: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val loader = LocalArtLoader.current
    val art by produceState<AppArt?>(null, app.packageName, app.versionName) { value = loader(app) }
    val shape = RoundedCornerShape(14.dp)
    Column(Modifier.width(width), horizontalAlignment = Alignment.CenterHorizontally) {
        Card(
            onClick = onClick,
            onLongClick = onLongClick,
            modifier = modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                // Tombol Menu pada remote membuka pilihan yang sama dengan tekan lama.
                .onPreviewKeyEvent {
                    if (it.key == Key.Menu && it.type == KeyEventType.KeyUp) {
                        onLongClick()
                        true
                    } else {
                        false
                    }
                },
            shape = CardDefaults.shape(shape),
            colors = CardDefaults.colors(
                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = opacityPercent / 100f),
                focusedContainerColor = MaterialTheme.colorScheme.surface,
            ),
            scale = CardDefaults.scale(focusedScale = if (animate) 1.08f else 1f),
            border = CardDefaults.border(
                focusedBorder = Border(BorderStroke(3.dp, MaterialTheme.colorScheme.primary), shape = shape),
            ),
        ) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                val loaded = art
                if (loaded == null) {
                    Text(app.label.take(1).uppercase(), style = MaterialTheme.typography.headlineMedium)
                } else if (loaded.isBanner) {
                    Image(loaded.bitmap.asImageBitmap(), app.label, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                } else {
                    Image(loaded.bitmap.asImageBitmap(), app.label, Modifier.size(width * 0.36f))
                }
            }
        }
        Text(
            app.label,
            modifier = Modifier.padding(top = 10.dp),
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun Clock() {
    val context = LocalContext.current
    val now by produceState(Date()) {
        while (true) {
            value = Date()
            // Cukup sering agar pergantian menit tidak terlambat terasa.
            delay(5_000)
        }
    }
    val locale = Locale.getDefault()
    val datePattern = remember(locale) { DateFormat.getBestDateTimePattern(locale, "EEEEdMMMMyyyy") }
    Column {
        Text(DateFormat.getTimeFormat(context).format(now), style = MaterialTheme.typography.displayMedium)
        Text(SimpleDateFormat(datePattern, locale).format(now), style = MaterialTheme.typography.titleMedium)
    }
}

data class MenuAction(val label: String, val onSelect: () -> Unit)

@Composable
fun ActionDialog(title: String, subtitle: String?, actions: List<MenuAction>, onDismiss: () -> Unit) {
    val first = remember { FocusRequester() }
    // Dialog sering dibuka lewat tekan lama. Abaikan OK sampai ada tekanan baru di dalam dialog,
    // supaya pelepasan tombol tidak langsung memilih item pertama.
    val armed = remember { mutableStateOf(false) }
    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier
                .width(420.dp)
                .heightIn(max = 480.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(MaterialTheme.colorScheme.surface)
                .onPreviewKeyEvent {
                    val confirm = it.key.nativeKeyCode in CONFIRM_KEYS
                    if (confirm && it.type == KeyEventType.KeyDown && it.nativeKeyEvent.repeatCount == 0) {
                        armed.value = true
                    }
                    confirm && !armed.value
                }
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(title, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
            if (subtitle != null) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
            }
            actions.forEachIndexed { index, action ->
                Button(
                    onClick = action.onSelect,
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(if (index == 0) Modifier.focusRequester(first) else Modifier),
                ) { Text(action.label) }
            }
        }
        LaunchedEffect(Unit) { first.requestWhenReady() }
    }
}

private val CONFIRM_KEYS = setOf(
    android.view.KeyEvent.KEYCODE_DPAD_CENTER,
    android.view.KeyEvent.KEYCODE_ENTER,
    android.view.KeyEvent.KEYCODE_NUMPAD_ENTER,
)

/**
 * Item di daftar lazy baru dibuat saat tata letak, jadi tunggu satu frame sebelum meminta fokus
 * dan coba lagi bila targetnya belum terpasang.
 */
suspend fun FocusRequester.requestWhenReady() {
    repeat(5) {
        withFrameNanos { }
        if (runCatching { requestFocus() }.isSuccess) return
    }
}

@Composable
fun SectionTitle(text: String) {
    Row(Modifier.padding(horizontal = 48.dp, vertical = 4.dp)) {
        Text(text, style = MaterialTheme.typography.titleLarge)
    }
}
