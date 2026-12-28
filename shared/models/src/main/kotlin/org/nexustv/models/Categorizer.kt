package org.nexustv.models

/** Menebak kategori aplikasi. Pilihan pengguna selalu menang. */
object Categorizer {
    private val rules: List<Pair<AppCategory, List<String>>> = listOf(
        AppCategory.SETTINGS to listOf("settings"),
        AppCategory.FILES to listOf("filemanager", "file.manager", "fileexplorer", "explorer", "documentsui", "xplore", "filecommander"),
        AppCategory.BROWSER to listOf("browser", "chrome", "firefox", "puffin", "opera"),
        AppCategory.MUSIC to listOf("music", "spotify", "joox", "deezer", "tidal", "radio"),
        AppCategory.MOVIES to listOf("vlc", "kodi", "mxtech", "videoplayer", "mediaplayer", "plexapp", "justplayer"),
        AppCategory.STREAMING to listOf("youtube", "netflix", "disney", "primevideo", "amazonvideo", "vidio", "viu", "hbo", "wetv", "iqiyi", "twitch", "mola", "iflix"),
    )

    fun categorize(app: AppEntry, overrides: Map<String, AppCategory> = emptyMap()): AppCategory {
        overrides[app.packageName]?.let { return it }
        val name = app.packageName.lowercase()
        rules.firstOrNull { (_, keys) -> keys.any { it in name } }?.let { return it.first }
        return when (app.systemCategory) {
            SystemCategory.GAME -> AppCategory.GAMES
            SystemCategory.AUDIO -> AppCategory.MUSIC
            SystemCategory.VIDEO -> AppCategory.STREAMING
            SystemCategory.OTHER -> AppCategory.TOOLS
        }
    }
}
