package org.nexustv.launcher.home

import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import org.nexustv.models.AppCategory
import org.nexustv.models.AppEntry
import org.nexustv.models.AppOrganizer
import org.nexustv.ui.ActionDialog
import org.nexustv.ui.MenuAction
import org.nexustv.ui.R

fun categoryLabel(category: AppCategory): Int = when (category) {
    AppCategory.STREAMING -> R.string.cat_streaming
    AppCategory.MOVIES -> R.string.cat_movies
    AppCategory.MUSIC -> R.string.cat_music
    AppCategory.GAMES -> R.string.cat_games
    AppCategory.TOOLS -> R.string.cat_tools
    AppCategory.BROWSER -> R.string.cat_browser
    AppCategory.FILES -> R.string.cat_files
    AppCategory.SETTINGS -> R.string.cat_settings
}

/** Menu tekan lama: semua pilihan untuk satu aplikasi. */
@Composable
fun AppMenu(app: AppEntry, state: LauncherState, viewModel: LauncherViewModel, onDismiss: () -> Unit) {
    val context = LocalContext.current
    var choosingCategory by remember { mutableStateOf(false) }
    val prefs = state.prefs
    val pkg = app.packageName
    val failed = stringResource(R.string.action_failed)
    fun report(ok: Boolean) {
        if (!ok) Toast.makeText(context, failed, Toast.LENGTH_SHORT).show()
    }

    if (choosingCategory) {
        ActionDialog(
            title = stringResource(R.string.change_category),
            subtitle = app.label,
            actions = AppCategory.entries.map { category ->
                MenuAction(stringResource(categoryLabel(category))) {
                    viewModel.update { it.copy(categoryOverrides = it.categoryOverrides + (pkg to category)) }
                    onDismiss()
                }
            },
            onDismiss = onDismiss,
        )
        return
    }

    val favorite = pkg in prefs.favorites
    val hidden = pkg in prefs.hidden
    val visibleFavorites = AppOrganizer
        .inOrder(AppOrganizer.visible(state.apps, prefs.hidden), prefs.favorites)
        .map { it.packageName }

    fun move(step: Int) {
        viewModel.update { it.copy(favorites = AppOrganizer.move(it.favorites, pkg, step, visibleFavorites)) }
        onDismiss()
    }

    val actions = buildList {
        add(MenuAction(stringResource(R.string.open)) {
            onDismiss()
            report(viewModel.launch(app))
        })
        add(MenuAction(stringResource(if (favorite) R.string.remove_favorite else R.string.add_favorite)) {
            viewModel.update { it.copy(favorites = AppOrganizer.toggleFavorite(it.favorites, pkg)) }
            onDismiss()
        })
        val position = visibleFavorites.indexOf(pkg)
        if (position > 0) add(MenuAction(stringResource(R.string.move_left)) { move(-1) })
        if (position >= 0 && position < visibleFavorites.lastIndex) {
            add(MenuAction(stringResource(R.string.move_right)) { move(1) })
        }
        add(MenuAction(stringResource(if (hidden) R.string.unhide else R.string.hide)) {
            viewModel.update { it.copy(hidden = if (hidden) it.hidden - pkg else it.hidden + pkg) }
            onDismiss()
        })
        add(MenuAction(stringResource(R.string.change_category)) { choosingCategory = true })
        add(MenuAction(stringResource(R.string.app_info)) {
            onDismiss()
            report(viewModel.openAppInfo(app))
        })
        add(MenuAction(stringResource(R.string.cancel), onDismiss))
    }
    ActionDialog(
        title = app.label,
        subtitle = stringResource(R.string.version_info, app.versionName, pkg),
        actions = actions,
        onDismiss = onDismiss,
    )
}
