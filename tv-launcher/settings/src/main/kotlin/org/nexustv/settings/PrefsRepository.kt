package org.nexustv.settings

import android.content.Context
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import org.nexustv.models.AppCategory
import org.nexustv.models.IconSize
import org.nexustv.models.LauncherPrefs
import org.nexustv.models.SortMode
import org.nexustv.models.ThemeMode
import org.nexustv.models.WallpaperMode
import java.io.IOException

private val Context.dataStore by preferencesDataStore(
    name = "launcher",
    // File rusak tidak boleh membuat launcher gagal terbuka.
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
)

class PrefsRepository(context: Context) {
    private val store = context.applicationContext.dataStore

    val prefs: Flow<LauncherPrefs> = store.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { read(it) }

    suspend fun update(change: (LauncherPrefs) -> LauncherPrefs) {
        store.edit { write(it, change(read(it))) }
    }

    private fun read(p: Preferences): LauncherPrefs {
        val d = LauncherPrefs()
        return LauncherPrefs(
            favorites = lines(p[FAVORITES]),
            hidden = lines(p[HIDDEN]).toSet(),
            recents = lines(p[RECENTS]),
            categoryOverrides = lines(p[CATEGORIES]).mapNotNull { line ->
                val category = enumOrNull<AppCategory>(line.substringAfter('=', ""))
                category?.let { line.substringBefore('=') to it }
            }.toMap(),
            sortMode = enumOrNull<SortMode>(p[SORT]) ?: d.sortMode,
            theme = enumOrNull<ThemeMode>(p[THEME]) ?: d.theme,
            wallpaper = enumOrNull<WallpaperMode>(p[WALLPAPER]) ?: d.wallpaper,
            customWallpaperUri = p[WALLPAPER_URI],
            iconSize = enumOrNull<IconSize>(p[ICON_SIZE]) ?: d.iconSize,
            appsPerRow = p[PER_ROW]?.toIntOrNull()?.coerceIn(4, 7) ?: d.appsPerRow,
            cardOpacityPercent = p[OPACITY]?.toIntOrNull()?.coerceIn(30, 100) ?: d.cardOpacityPercent,
            animations = p[ANIMATIONS]?.toBooleanStrictOrNull() ?: d.animations,
            showRecents = p[SHOW_RECENTS]?.toBooleanStrictOrNull() ?: d.showRecents,
            showRecommended = p[SHOW_RECOMMENDED]?.toBooleanStrictOrNull() ?: d.showRecommended,
        )
    }

    private fun write(p: MutablePreferences, v: LauncherPrefs) {
        p[FAVORITES] = v.favorites.joinToString("\n")
        p[HIDDEN] = v.hidden.joinToString("\n")
        p[RECENTS] = v.recents.joinToString("\n")
        p[CATEGORIES] = v.categoryOverrides.entries.joinToString("\n") { "${it.key}=${it.value.name}" }
        p[SORT] = v.sortMode.name
        p[THEME] = v.theme.name
        p[WALLPAPER] = v.wallpaper.name
        val uri = v.customWallpaperUri
        if (uri == null) p.remove(WALLPAPER_URI) else p[WALLPAPER_URI] = uri
        p[ICON_SIZE] = v.iconSize.name
        p[PER_ROW] = v.appsPerRow.toString()
        p[OPACITY] = v.cardOpacityPercent.toString()
        p[ANIMATIONS] = v.animations.toString()
        p[SHOW_RECENTS] = v.showRecents.toString()
        p[SHOW_RECOMMENDED] = v.showRecommended.toString()
    }

    private fun lines(value: String?): List<String> = value?.split('\n')?.filter { it.isNotBlank() }.orEmpty()

    private inline fun <reified T : Enum<T>> enumOrNull(name: String?): T? =
        enumValues<T>().firstOrNull { it.name == name }

    private companion object {
        val FAVORITES = stringPreferencesKey("favorites")
        val HIDDEN = stringPreferencesKey("hidden")
        val RECENTS = stringPreferencesKey("recents")
        val CATEGORIES = stringPreferencesKey("categories")
        val SORT = stringPreferencesKey("sort")
        val THEME = stringPreferencesKey("theme")
        val WALLPAPER = stringPreferencesKey("wallpaper")
        val WALLPAPER_URI = stringPreferencesKey("wallpaper_uri")
        val ICON_SIZE = stringPreferencesKey("icon_size")
        val PER_ROW = stringPreferencesKey("per_row")
        val OPACITY = stringPreferencesKey("opacity")
        val ANIMATIONS = stringPreferencesKey("animations")
        val SHOW_RECENTS = stringPreferencesKey("show_recents")
        val SHOW_RECOMMENDED = stringPreferencesKey("show_recommended")
    }
}
