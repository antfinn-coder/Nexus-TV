package org.nexustv.launcher.home

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.nexustv.apps.AppArt
import org.nexustv.apps.AppRepository
import org.nexustv.models.AppEntry
import org.nexustv.models.AppOrganizer
import org.nexustv.models.LauncherPrefs
import org.nexustv.settings.PrefsRepository

enum class Screen { HOME, APPS, SETTINGS, DASHBOARD }

data class LauncherState(
    val loading: Boolean = true,
    val apps: List<AppEntry> = emptyList(),
    val prefs: LauncherPrefs = LauncherPrefs(),
)

class LauncherViewModel(application: Application) : AndroidViewModel(application) {
    private val appRepository = AppRepository(application)
    private val prefsRepository = PrefsRepository(application)

    val state: StateFlow<LauncherState> =
        combine(appRepository.observeApps(), prefsRepository.prefs) { apps, prefs ->
            LauncherState(loading = false, apps = apps, prefs = prefs)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LauncherState())

    private val currentScreen = MutableStateFlow(Screen.HOME)
    val screen: StateFlow<Screen> = currentScreen.asStateFlow()

    fun show(screen: Screen) {
        currentScreen.value = screen
    }

    fun update(change: (LauncherPrefs) -> LauncherPrefs) {
        viewModelScope.launch { prefsRepository.update(change) }
    }

    fun launch(app: AppEntry): Boolean {
        val started = appRepository.launch(app)
        if (started) update { it.copy(recents = AppOrganizer.pushRecent(it.recents, app.packageName)) }
        return started
    }

    fun openAppInfo(app: AppEntry): Boolean = appRepository.openAppInfo(app)

    fun openSystemSettings(): Boolean = appRepository.openSystemSettings()

    suspend fun loadArt(app: AppEntry): AppArt? = appRepository.loadArt(app)
}
