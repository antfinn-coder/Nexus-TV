@file:OptIn(ExperimentalTvMaterial3Api::class)

package org.nexustv.settings

import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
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
import org.nexustv.models.IconSize
import org.nexustv.models.LauncherPrefs
import org.nexustv.models.ThemeMode
import org.nexustv.models.WallpaperMode
import org.nexustv.ui.R
import org.nexustv.ui.requestWhenReady

@Composable
fun SettingsScreen(prefs: LauncherPrefs, versionName: String, onChange: ((LauncherPrefs) -> LauncherPrefs) -> Unit) {
    val context = LocalContext.current
    val firstFocus = remember { FocusRequester() }
    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            onChange { it.copy(wallpaper = WallpaperMode.CUSTOM, customWallpaperUri = uri.toString()) }
        }
    }
    val roleRequest = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {}

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(48.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        item { Text(stringResource(R.string.nexus_settings), style = MaterialTheme.typography.headlineMedium) }
        item {
            Choice(
                R.string.set_theme,
                listOf(ThemeMode.DARK to R.string.theme_dark, ThemeMode.LIGHT to R.string.theme_light),
                prefs.theme,
                Modifier.focusRequester(firstFocus),
            ) { value -> onChange { it.copy(theme = value) } }
        }
        item {
            val presets = listOf(
                WallpaperMode.DYNAMIC to R.string.wp_dynamic,
                WallpaperMode.NAVY to R.string.wp_navy,
                WallpaperMode.BLACK to R.string.wp_black,
                WallpaperMode.AURORA to R.string.wp_aurora,
            )
            val custom = if (prefs.customWallpaperUri != null) {
                listOf(WallpaperMode.CUSTOM to R.string.wp_custom)
            } else {
                emptyList()
            }
            Choice(R.string.set_wallpaper, presets + custom, prefs.wallpaper) { value ->
                onChange { it.copy(wallpaper = value) }
            }
        }
        item {
            Button(onClick = {
                runCatching { photoPicker.launch(arrayOf("image/*")) }
                    .onFailure { toast(context, R.string.no_picker) }
            }) { Text(stringResource(R.string.pick_photo)) }
        }
        item {
            Choice(
                R.string.set_icon_size,
                listOf(IconSize.SMALL to R.string.size_small, IconSize.MEDIUM to R.string.size_medium, IconSize.LARGE to R.string.size_large),
                prefs.iconSize,
            ) { value -> onChange { it.copy(iconSize = value) } }
        }
        item {
            NumberChoice(R.string.set_per_row, listOf(4, 5, 6, 7), prefs.appsPerRow, "") { value ->
                onChange { it.copy(appsPerRow = value) }
            }
        }
        item {
            NumberChoice(R.string.set_opacity, listOf(40, 70, 100), prefs.cardOpacityPercent, "%") { value ->
                onChange { it.copy(cardOpacityPercent = value) }
            }
        }
        item { Toggle(R.string.set_animations, prefs.animations) { v -> onChange { it.copy(animations = v) } } }
        item { Toggle(R.string.set_recents, prefs.showRecents) { v -> onChange { it.copy(showRecents = v) } } }
        item { Toggle(R.string.set_recommended, prefs.showRecommended) { v -> onChange { it.copy(showRecommended = v) } } }
        item { Text(stringResource(R.string.privacy_note), style = MaterialTheme.typography.bodyMedium) }
        item { Text(stringResource(R.string.about_note, versionName), style = MaterialTheme.typography.bodySmall) }
        item {
            Button(onClick = { requestDefaultLauncher(context) { roleRequest.launch(it) } }) {
                Text(stringResource(R.string.default_launcher))
            }
        }
    }
    LaunchedEffect(Unit) { firstFocus.requestWhenReady() }
}

@Composable
private fun <T> Choice(
    title: Int,
    options: List<Pair<T, Int>>,
    selected: T,
    firstModifier: Modifier = Modifier,
    onSelect: (T) -> Unit,
) {
    val labelled = options.map { (value, label) -> value to stringResource(label) }
    OptionRow(stringResource(title), labelled, selected, firstModifier, onSelect)
}

@Composable
private fun NumberChoice(title: Int, values: List<Int>, selected: Int, suffix: String, onSelect: (Int) -> Unit) {
    OptionRow(stringResource(title), values.map { it to "$it$suffix" }, selected, Modifier, onSelect)
}

@Composable
private fun Toggle(title: Int, value: Boolean, onSelect: (Boolean) -> Unit) {
    OptionRow(
        stringResource(title),
        listOf(true to stringResource(R.string.on), false to stringResource(R.string.off)),
        value,
        Modifier,
        onSelect,
    )
}

@Composable
private fun <T> OptionRow(
    title: String,
    options: List<Pair<T, String>>,
    selected: T,
    firstModifier: Modifier,
    onSelect: (T) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            options.forEachIndexed { index, (value, label) ->
                val colors = if (value == selected) {
                    ButtonDefaults.colors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    )
                } else {
                    ButtonDefaults.colors()
                }
                Button(
                    onClick = { onSelect(value) },
                    modifier = if (index == 0) firstModifier else Modifier,
                    colors = colors,
                ) { Text(label) }
            }
        }
    }
}

private fun requestDefaultLauncher(context: Context, launch: (Intent) -> Unit) {
    val home = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
    val current = context.packageManager.resolveActivity(home, PackageManager.MATCH_DEFAULT_ONLY)
    if (current?.activityInfo?.packageName == context.packageName) {
        toast(context, R.string.is_default)
        return
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        val roles = context.getSystemService(RoleManager::class.java)
        if (roles != null && roles.isRoleAvailable(RoleManager.ROLE_HOME) && !roles.isRoleHeld(RoleManager.ROLE_HOME)) {
            if (runCatching { launch(roles.createRequestRoleIntent(RoleManager.ROLE_HOME)) }.isSuccess) return
        }
    }
    runCatching { context.startActivity(Intent(Settings.ACTION_HOME_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        .onFailure { toast(context, R.string.default_launcher_blocked) }
}

private fun toast(context: Context, message: Int) {
    Toast.makeText(context, message, Toast.LENGTH_LONG).show()
}
