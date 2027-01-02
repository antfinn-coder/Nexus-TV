package org.nexustv.launcher

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.nexustv.dashboard.DashboardScreen
import org.nexustv.launcher.home.AppsScreen
import org.nexustv.launcher.home.HomeScreen
import org.nexustv.launcher.home.LauncherViewModel
import org.nexustv.launcher.home.Screen
import org.nexustv.settings.SettingsScreen
import org.nexustv.ui.LocalArtLoader
import org.nexustv.ui.NexusTheme
import org.nexustv.ui.Wallpaper

class MainActivity : ComponentActivity() {
    private val viewModel: LauncherViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val versionName = packageManager.getPackageInfo(packageName, 0).versionName.orEmpty()
        setContent {
            val state by viewModel.state.collectAsStateWithLifecycle()
            val screen by viewModel.screen.collectAsStateWithLifecycle()
            val prefs = state.prefs

            NexusTheme(prefs.theme) {
                CompositionLocalProvider(LocalArtLoader provides viewModel::loadArt) {
                    Box(Modifier.fillMaxSize()) {
                        Wallpaper(prefs.wallpaper, prefs.customWallpaperUri, prefs.theme, prefs.animations)
                        when (screen) {
                            Screen.HOME -> HomeScreen(state, viewModel)
                            Screen.APPS -> AppsScreen(state, viewModel)
                            Screen.SETTINGS -> SettingsScreen(prefs, versionName, viewModel::update)
                            Screen.DASHBOARD -> DashboardScreen(
                                apps = state.apps.filterNot { it.packageName in prefs.hidden },
                                overrides = prefs.categoryOverrides,
                                onOpen = { viewModel.launch(it) },
                                onBack = { viewModel.show(Screen.HOME) },
                            )
                        }
                    }
                    BackHandler {
                        when {
                            screen != Screen.HOME -> viewModel.show(Screen.HOME)
                            // Sebagai launcher utama, Back di beranda tidak menutup apa pun.
                            intent?.hasCategory(Intent.CATEGORY_HOME) != true -> finish()
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        // Menekan tombol Home selalu membawa kembali ke beranda.
        if (intent.hasCategory(Intent.CATEGORY_HOME)) viewModel.show(Screen.HOME)
    }
}
