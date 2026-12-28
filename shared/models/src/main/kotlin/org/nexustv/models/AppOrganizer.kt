package org.nexustv.models

/** Logika daftar aplikasi. Murni Kotlin agar bisa diuji tanpa perangkat Android. */
object AppOrganizer {
    const val MAX_RECENTS = 12

    fun sorted(apps: List<AppEntry>, mode: SortMode): List<AppEntry> = when (mode) {
        SortMode.NAME -> apps.sortedBy { it.label.lowercase() }
        SortMode.NEWEST -> apps.sortedWith(
            compareByDescending<AppEntry> { it.installedAt }.thenBy { it.label.lowercase() },
        )
    }

    fun visible(apps: List<AppEntry>, hidden: Set<String>): List<AppEntry> =
        apps.filterNot { it.packageName in hidden }

    /** Mengembalikan aplikasi sesuai urutan [order]; paket yang sudah dicopot dilewati. */
    fun inOrder(apps: List<AppEntry>, order: List<String>): List<AppEntry> {
        val byPackage = apps.associateBy { it.packageName }
        return order.mapNotNull { byPackage[it] }
    }

    /** Aplikasi non-sistem yang paling baru dipasang dan belum difavoritkan. */
    fun recentlyInstalled(apps: List<AppEntry>, favorites: List<String>, limit: Int = 8): List<AppEntry> =
        apps.filter { !it.isSystem && it.packageName !in favorites }
            .sortedByDescending { it.installedAt }
            .take(limit)

    fun toggleFavorite(favorites: List<String>, packageName: String): List<String> =
        if (packageName in favorites) favorites - packageName else favorites + packageName

    /**
     * Menggeser favorit satu langkah di antara favorit yang terlihat ([visibleOrder]),
     * sehingga aplikasi tersembunyi atau tercopot tidak "menelan" tekanan tombol.
     */
    fun move(favorites: List<String>, packageName: String, step: Int, visibleOrder: List<String>): List<String> {
        val from = visibleOrder.indexOf(packageName)
        if (from < 0) return favorites
        val other = visibleOrder.getOrNull(from + step) ?: return favorites
        val a = favorites.indexOf(packageName)
        val b = favorites.indexOf(other)
        if (a < 0 || b < 0) return favorites
        return favorites.toMutableList().apply {
            this[a] = other
            this[b] = packageName
        }
    }

    fun pushRecent(recents: List<String>, packageName: String): List<String> =
        (listOf(packageName) + (recents - packageName)).take(MAX_RECENTS)
}
