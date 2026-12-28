package org.nexustv.models

import org.junit.Assert.assertEquals
import org.junit.Test

class AppOrganizerTest {
    private fun app(pkg: String, label: String = pkg, at: Long = 0, system: Boolean = false) =
        AppEntry(pkg, "$pkg.Main", label, "1.0", installedAt = at, isSystem = system)

    @Test
    fun sortsByNameIgnoringCase() {
        val result = AppOrganizer.sorted(listOf(app("b", "zeta"), app("a", "Alpha")), SortMode.NAME)
        assertEquals(listOf("a", "b"), result.map { it.packageName })
    }

    @Test
    fun sortsNewestFirst() {
        val result = AppOrganizer.sorted(listOf(app("old", at = 1), app("new", at = 2)), SortMode.NEWEST)
        assertEquals(listOf("new", "old"), result.map { it.packageName })
    }

    @Test
    fun hidesHiddenApps() {
        val result = AppOrganizer.visible(listOf(app("a"), app("b")), setOf("a"))
        assertEquals(listOf("b"), result.map { it.packageName })
    }

    @Test
    fun keepsStoredOrderAndSkipsUninstalled() {
        val result = AppOrganizer.inOrder(listOf(app("a"), app("b")), listOf("b", "gone", "a"))
        assertEquals(listOf("b", "a"), result.map { it.packageName })
    }

    @Test
    fun recommendsNewUserAppsOnly() {
        val apps = listOf(app("sys", at = 9, system = true), app("fav", at = 8), app("x", at = 1), app("y", at = 2))
        assertEquals(listOf("y", "x"), AppOrganizer.recentlyInstalled(apps, listOf("fav")).map { it.packageName })
    }

    @Test
    fun togglesFavorite() {
        assertEquals(listOf("a"), AppOrganizer.toggleFavorite(emptyList(), "a"))
        assertEquals(emptyList<String>(), AppOrganizer.toggleFavorite(listOf("a"), "a"))
    }

    @Test
    fun moveSkipsEntriesThatAreNotVisible() {
        val result = AppOrganizer.move(listOf("a", "gone", "b"), "b", -1, listOf("a", "b"))
        assertEquals(listOf("b", "gone", "a"), result)
    }

    @Test
    fun moveStopsAtTheEdge() {
        assertEquals(listOf("a", "b"), AppOrganizer.move(listOf("a", "b"), "a", -1, listOf("a", "b")))
    }

    @Test
    fun recentsAreUniqueNewestFirstAndCapped() {
        var recents = emptyList<String>()
        repeat(20) { recents = AppOrganizer.pushRecent(recents, "p$it") }
        recents = AppOrganizer.pushRecent(recents, "p10")
        assertEquals("p10", recents.first())
        assertEquals(AppOrganizer.MAX_RECENTS, recents.size)
        assertEquals(recents.size, recents.toSet().size)
    }

    @Test
    fun categorizerUsesOverrideThenNameThenSystemCategory() {
        val youtube = app("com.google.android.youtube.tv")
        assertEquals(AppCategory.STREAMING, Categorizer.categorize(youtube))
        assertEquals(AppCategory.TOOLS, Categorizer.categorize(youtube, mapOf(youtube.packageName to AppCategory.TOOLS)))
        assertEquals(AppCategory.GAMES, Categorizer.categorize(app("com.example.x").copy(systemCategory = SystemCategory.GAME)))
    }
}
