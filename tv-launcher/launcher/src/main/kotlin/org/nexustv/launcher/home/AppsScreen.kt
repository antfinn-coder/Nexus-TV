@file:OptIn(ExperimentalTvMaterial3Api::class)

package org.nexustv.launcher.home

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import org.nexustv.models.AppCategory
import org.nexustv.models.AppEntry
import org.nexustv.models.AppOrganizer
import org.nexustv.models.Categorizer
import org.nexustv.models.SortMode
import org.nexustv.ui.AppCard
import org.nexustv.ui.R
import org.nexustv.ui.requestWhenReady

private sealed interface Filter {
    data object All : Filter
    data object Favorites : Filter
    data object Hidden : Filter
    data class ByCategory(val category: AppCategory) : Filter
}

@Composable
fun AppsScreen(state: LauncherState, viewModel: LauncherViewModel) {
    val context = LocalContext.current
    val prefs = state.prefs
    var filterName by rememberSaveable { mutableStateOf("ALL") }
    var menuFor by remember { mutableStateOf<AppEntry?>(null) }
    val selectedChip = remember { FocusRequester() }
    val failed = stringResource(R.string.action_failed)

    val filter: Filter = when (filterName) {
        "FAVORITES" -> Filter.Favorites
        "HIDDEN" -> Filter.Hidden
        else -> AppCategory.entries.firstOrNull { it.name == filterName }?.let { Filter.ByCategory(it) } ?: Filter.All
    }
    val visible = AppOrganizer.visible(state.apps, prefs.hidden)
    val hiddenApps = state.apps.filter { it.packageName in prefs.hidden }
    val shown = when (filter) {
        Filter.All -> AppOrganizer.sorted(visible, prefs.sortMode)
        Filter.Favorites -> AppOrganizer.inOrder(visible, prefs.favorites)
        Filter.Hidden -> AppOrganizer.sorted(hiddenApps, prefs.sortMode)
        is Filter.ByCategory -> AppOrganizer.sorted(
            visible.filter { Categorizer.categorize(it, prefs.categoryOverrides) == filter.category },
            prefs.sortMode,
        )
    }

    val chips = buildList {
        add("ALL" to stringResource(R.string.cat_all))
        add("FAVORITES" to stringResource(R.string.favorites))
        AppCategory.entries.forEach { add(it.name to stringResource(categoryLabel(it))) }
        add("HIDDEN" to stringResource(R.string.show_hidden, hiddenApps.size))
    }

    Column(Modifier.fillMaxSize().padding(top = 32.dp)) {
        Text(
            stringResource(R.string.all_apps),
            Modifier.padding(horizontal = 48.dp),
            style = MaterialTheme.typography.headlineMedium,
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 48.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item(key = "sort") {
                Button(onClick = {
                    viewModel.update {
                        it.copy(sortMode = if (it.sortMode == SortMode.NAME) SortMode.NEWEST else SortMode.NAME)
                    }
                }) {
                    Text(stringResource(if (prefs.sortMode == SortMode.NAME) R.string.sort_name else R.string.sort_newest))
                }
            }
            items(chips, key = { it.first }) { (name, label) ->
                val selected = name == filterName
                Button(
                    onClick = { filterName = name },
                    modifier = if (selected) Modifier.focusRequester(selectedChip) else Modifier,
                    colors = if (selected) {
                        ButtonDefaults.colors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        )
                    } else {
                        ButtonDefaults.colors()
                    },
                ) { Text(label) }
            }
        }
        if (shown.isEmpty()) {
            Text(stringResource(R.string.empty_list), Modifier.padding(horizontal = 48.dp))
        } else {
            BoxWithConstraints(Modifier.fillMaxSize()) {
                val columns = prefs.appsPerRow
                val cardWidth = (maxWidth - 96.dp - 20.dp * (columns - 1)) / columns
                LazyVerticalGrid(
                    columns = GridCells.Fixed(columns),
                    contentPadding = PaddingValues(start = 48.dp, end = 48.dp, top = 14.dp, bottom = 48.dp),
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                    verticalArrangement = Arrangement.spacedBy(24.dp),
                ) {
                    items(shown, key = { it.packageName }) { app ->
                        AppCard(
                            app = app,
                            width = cardWidth,
                            opacityPercent = prefs.cardOpacityPercent,
                            animate = prefs.animations,
                            onClick = {
                                if (!viewModel.launch(app)) Toast.makeText(context, failed, Toast.LENGTH_SHORT).show()
                            },
                            onLongClick = { menuFor = app },
                        )
                    }
                }
            }
        }
    }

    // Setelah menu ditutup, kartu asal bisa saja sudah hilang; fokus kembali ke filter aktif.
    LaunchedEffect(menuFor == null) {
        if (menuFor == null) selectedChip.requestWhenReady()
    }

    menuFor?.let { app -> AppMenu(app, state, viewModel) { menuFor = null } }
}
