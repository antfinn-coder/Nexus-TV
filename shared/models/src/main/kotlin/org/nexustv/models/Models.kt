package org.nexustv.models

/** Satu aplikasi yang bisa dibuka dari launcher. */
data class AppEntry(
    val packageName: String,
    val activityName: String,
    val label: String,
    val versionName: String,
    val systemCategory: SystemCategory = SystemCategory.OTHER,
    val installedAt: Long = 0L,
    val isSystem: Boolean = false,
)

/** Kategori yang dilaporkan Android (ApplicationInfo.category). */
enum class SystemCategory { GAME, AUDIO, VIDEO, OTHER }

enum class AppCategory { STREAMING, MOVIES, MUSIC, GAMES, TOOLS, BROWSER, FILES, SETTINGS }

enum class SortMode { NAME, NEWEST }

enum class ThemeMode { DARK, LIGHT }

enum class WallpaperMode { DYNAMIC, NAVY, BLACK, AURORA, CUSTOM }

enum class IconSize { SMALL, MEDIUM, LARGE }

data class LauncherPrefs(
    val favorites: List<String> = emptyList(),
    val hidden: Set<String> = emptySet(),
    val recents: List<String> = emptyList(),
    val categoryOverrides: Map<String, AppCategory> = emptyMap(),
    val sortMode: SortMode = SortMode.NAME,
    val theme: ThemeMode = ThemeMode.DARK,
    val wallpaper: WallpaperMode = WallpaperMode.DYNAMIC,
    val customWallpaperUri: String? = null,
    val iconSize: IconSize = IconSize.MEDIUM,
    val appsPerRow: Int = 5,
    val cardOpacityPercent: Int = 70,
    val animations: Boolean = true,
    val showRecents: Boolean = true,
    val showRecommended: Boolean = true,
)
