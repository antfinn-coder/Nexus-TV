@file:OptIn(ExperimentalTvMaterial3Api::class)

package org.nexustv.dashboard

import android.app.ActivityManager
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.text.format.Formatter
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Button
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import kotlinx.coroutines.delay
import org.nexustv.models.AppCategory
import org.nexustv.models.AppEntry
import org.nexustv.models.Categorizer
import org.nexustv.ui.requestWhenReady
import java.net.Inet4Address

/** Informasi TV dari API Android resmi, dan pintasan ke pemutar media yang terpasang. */
@Composable
fun DashboardScreen(
    apps: List<AppEntry>,
    overrides: Map<String, AppCategory>,
    onOpen: (AppEntry) -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val info by produceState(emptyList<Pair<String, String>>()) {
        while (true) {
            value = readInfo(context)
            delay(5_000)
        }
    }
    val focus = remember { FocusRequester() }
    val media = setOf(AppCategory.STREAMING, AppCategory.MOVIES, AppCategory.MUSIC)
    val players = apps.filter { Categorizer.categorize(it, overrides) in media }

    Column(Modifier.fillMaxSize().padding(vertical = 32.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        val edge = Modifier.padding(horizontal = 48.dp)
        Text("Dashboard", edge, style = MaterialTheme.typography.headlineMedium)
        info.forEach { (title, value) -> Text("$title: $value", edge, style = MaterialTheme.typography.titleMedium) }
        Text("Media", edge.padding(top = 16.dp), style = MaterialTheme.typography.titleLarge)
        LazyRow(
            contentPadding = PaddingValues(horizontal = 48.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item { Button(onClick = onBack, modifier = Modifier.focusRequester(focus)) { Text("Kembali") } }
            items(players, key = { it.packageName }) { app -> Button(onClick = { onOpen(app) }) { Text(app.label) } }
        }
        if (players.isEmpty()) Text("Belum ada aplikasi video atau musik yang terdeteksi.", edge)
    }
    LaunchedEffect(Unit) { focus.requestWhenReady() }
}

private fun readInfo(context: Context): List<Pair<String, String>> {
    val connectivity = context.getSystemService(ConnectivityManager::class.java)
    val network = connectivity.activeNetwork
    val capabilities = network?.let { connectivity.getNetworkCapabilities(it) }
    val ip = network?.let { connectivity.getLinkProperties(it) }
        ?.linkAddresses?.firstOrNull { it.address is Inet4Address }?.address?.hostAddress
    val type = when {
        capabilities == null -> "Tidak tersambung"
        capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
        capabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Kabel LAN"
        else -> "Jaringan lain"
    }
    val online = capabilities?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) == true
    val storage = StatFs(Environment.getDataDirectory().path)
    val memory = ActivityManager.MemoryInfo()
    context.getSystemService(ActivityManager::class.java).getMemoryInfo(memory)
    fun size(bytes: Long) = Formatter.formatFileSize(context, bytes)
    return listOf(
        "Jaringan" to type,
        "Internet" to if (online) "Tersambung" else "Tidak tersambung",
        "Alamat IP" to (ip ?: "-"),
        "Penyimpanan" to "${size(storage.availableBytes)} kosong dari ${size(storage.totalBytes)}",
        "RAM tersedia" to "${size(memory.availMem)} dari ${size(memory.totalMem)}",
        "Perangkat" to "${Build.MANUFACTURER} ${Build.MODEL}, Android ${Build.VERSION.RELEASE}",
    )
}
