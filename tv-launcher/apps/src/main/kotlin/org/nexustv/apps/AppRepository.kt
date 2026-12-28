package org.nexustv.apps

import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.util.LruCache
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.nexustv.models.AppEntry
import org.nexustv.models.SystemCategory

/** Gambar aplikasi: banner TV 16:9 bila ada, selain itu ikon. */
data class AppArt(val bitmap: Bitmap, val isBanner: Boolean)

class AppRepository(context: Context) {
    private val context = context.applicationContext
    private val packageManager: PackageManager = this.context.packageManager
    private val artCache = LruCache<String, AppArt>(120)

    /** Daftar aplikasi; diperbarui saat ada aplikasi dipasang, dicopot, atau diubah. */
    fun observeApps(): Flow<List<AppEntry>> = callbackFlow {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                artCache.evictAll()
                trySend(Unit)
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addAction(Intent.ACTION_PACKAGE_REPLACED)
            addDataScheme("package")
        }
        ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        trySend(Unit)
        awaitClose { context.unregisterReceiver(receiver) }
    }.conflate().map { queryApps() }.flowOn(Dispatchers.IO)

    private fun queryApps(): List<AppEntry> {
        // Entri TV (Leanback) didahulukan; aplikasi ponsel hasil sideload tetap ikut tampil.
        val found = query(Intent.CATEGORY_LEANBACK_LAUNCHER) + query(Intent.CATEGORY_LAUNCHER)
        return found
            .distinctBy { it.activityInfo.packageName }
            .filter { it.activityInfo.packageName != context.packageName }
            .mapNotNull { toEntry(it) }
    }

    private fun query(category: String): List<ResolveInfo> =
        packageManager.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(category), 0)

    private fun toEntry(info: ResolveInfo): AppEntry? = runCatching {
        val activity = info.activityInfo
        val app = activity.applicationInfo
        val pkg = packageManager.getPackageInfo(activity.packageName, 0)
        AppEntry(
            packageName = activity.packageName,
            activityName = activity.name,
            label = info.loadLabel(packageManager).toString(),
            versionName = pkg.versionName.orEmpty(),
            systemCategory = categoryOf(app),
            installedAt = pkg.firstInstallTime,
            isSystem = app.flags and ApplicationInfo.FLAG_SYSTEM != 0,
        )
    }.getOrNull()

    private fun categoryOf(app: ApplicationInfo): SystemCategory {
        @Suppress("DEPRECATION")
        val legacyGame = app.flags and ApplicationInfo.FLAG_IS_GAME != 0
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            return if (legacyGame) SystemCategory.GAME else SystemCategory.OTHER
        }
        return when (app.category) {
            ApplicationInfo.CATEGORY_GAME -> SystemCategory.GAME
            ApplicationInfo.CATEGORY_AUDIO -> SystemCategory.AUDIO
            ApplicationInfo.CATEGORY_VIDEO -> SystemCategory.VIDEO
            else -> if (legacyGame) SystemCategory.GAME else SystemCategory.OTHER
        }
    }

    suspend fun loadArt(app: AppEntry): AppArt? {
        artCache.get(app.packageName)?.let { return it }
        return withContext(Dispatchers.IO) {
            runCatching {
                val component = ComponentName(app.packageName, app.activityName)
                val banner = packageManager.getActivityBanner(component)
                    ?: packageManager.getApplicationBanner(app.packageName)
                val art = if (banner != null) {
                    AppArt(banner.toBitmap(320, 180), isBanner = true)
                } else {
                    AppArt(packageManager.getActivityIcon(component).toBitmap(192, 192), isBanner = false)
                }
                artCache.put(app.packageName, art)
                art
            }.getOrNull()
        }
    }

    fun launch(app: AppEntry): Boolean = start(
        Intent(Intent.ACTION_MAIN)
            .setComponent(ComponentName(app.packageName, app.activityName))
            .addFlags(Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED),
    )

    fun openAppInfo(app: AppEntry): Boolean = start(
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", app.packageName, null)),
    )

    fun openSystemSettings(): Boolean = start(Intent(Settings.ACTION_SETTINGS))

    private fun start(intent: Intent): Boolean = runCatching {
        context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }.isSuccess
}
