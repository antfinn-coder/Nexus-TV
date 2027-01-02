@file:OptIn(ExperimentalTvMaterial3Api::class)

package org.nexustv.launcher.home

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Button
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import org.nexustv.models.AppEntry
import org.nexustv.models.AppOrganizer
import org.nexustv.models.IconSize
import org.nexustv.ui.AppCard
import org.nexustv.ui.Clock
import org.nexustv.ui.R
import org.nexustv.ui.requestWhenReady
import org.nexustv.ui.SectionTitle

@Composable
fun HomeScreen(state: LauncherState, viewModel: LauncherViewModel) {
    val context = LocalContext.current
    val prefs = state.prefs
    var menuFor by remember { mutableStateOf<AppEntry?>(null) }
    val initialFocus = remember { FocusRequester() }
    val failed = stringResource(R.string.action_failed)

    val visible = AppOrganizer.visible(state.apps, prefs.hidden)
    val favorites = AppOrganizer.inOrder(visible, prefs.favorites)
    val recents = if (prefs.showRecents) AppOrganizer.inOrder(visible, prefs.recents) else emptyList()
    val newest = if (prefs.showRecommended) AppOrganizer.recentlyInstalled(visible, prefs.favorites) else emptyList()
    val all = AppOrganizer.sorted(visible, prefs.sortMode)
    val rows = listOf(
        R.string.favorites to favorites,
        R.string.recents to recents,
        R.string.apps to all,
        R.string.new_apps to newest,
    ).filter { it.second.isNotEmpty() }

    val cardWidth = when (prefs.iconSize) {
        IconSize.SMALL -> 132.dp
        IconSize.MEDIUM -> 164.dp
        IconSize.LARGE -> 208.dp
    }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(vertical = 32.dp)) {
        item(key = "header") {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 48.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Clock()
                Spacer(Modifier.weight(1f))
                Button(onClick = { viewModel.show(Screen.APPS) }) { Text(stringResource(R.string.all_apps)) }
                Button(onClick = { viewModel.show(Screen.DASHBOARD) }) { Text(stringResource(R.string.dashboard)) }
                Button(onClick = { viewModel.show(Screen.SETTINGS) }) { Text(stringResource(R.string.header_settings)) }
                Button(onClick = {
                    if (!viewModel.openSystemSettings()) Toast.makeText(context, failed, Toast.LENGTH_SHORT).show()
                }) { Text(stringResource(R.string.tv_settings)) }
            }
            Spacer(Modifier.height(48.dp))
        }
        if (!state.loading && favorites.isEmpty()) {
            item(key = "hint") {
                Text(
                    stringResource(R.string.favorites_hint),
                    Modifier.padding(horizontal = 48.dp, vertical = 8.dp),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
        items(rows, key = { it.first }) { (title, apps) ->
            val isFirstRow = title == rows.first().first
            Column {
                SectionTitle(stringResource(title))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 48.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                ) {
                    items(apps, key = { it.packageName }) { app ->
                        AppCard(
                            app = app,
                            width = cardWidth,
                            opacityPercent = prefs.cardOpacityPercent,
                            animate = prefs.animations,
                            onClick = {
                                if (!viewModel.launch(app)) Toast.makeText(context, failed, Toast.LENGTH_SHORT).show()
                            },
                            onLongClick = { menuFor = app },
                            modifier = if (isFirstRow && app == apps.first()) {
                                Modifier.focusRequester(initialFocus)
                            } else {
                                Modifier
                            },
                        )
                    }
                }
            }
        }
    }

    // Fokus awal saat aplikasi selesai dimuat, dan kembali ke sana setelah menu ditutup.
    LaunchedEffect(state.loading, menuFor == null) {
        if (!state.loading && menuFor == null) initialFocus.requestWhenReady()
    }

    menuFor?.let { app -> AppMenu(app, state, viewModel) { menuFor = null } }
}
