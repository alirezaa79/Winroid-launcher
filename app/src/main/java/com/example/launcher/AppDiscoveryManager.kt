package com.example.launcher

import android.app.ActivityOptions
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.content.pm.ShortcutInfo
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Rect
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import android.os.Process
import android.provider.Settings
import android.widget.Toast
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

data class InstalledAppInfo(
    val packageName: String,
    val activityName: String,
    val label: String,
    val icon: Drawable?
)

data class ShortcutCreatorInfo(
    val packageName: String,
    val activityName: String,
    val label: String,
    val icon: Drawable?
)

data class AppDynamicShortcut(
    val packageName: String,
    val shortcutId: String,
    val label: String,
    val icon: Drawable?
)

object IconStorageHelper {
    fun saveBitmapToInternal(context: Context, bitmap: Bitmap, prefix: String = "sc"): String? {
        return runCatching {
            val dir = File(context.filesDir, "shortcut_icons").apply { mkdirs() }
            val file = File(dir, "${prefix}_${UUID.randomUUID().toString().take(8)}.png")
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            file.absolutePath
        }.getOrNull()
    }

    fun drawableToBitmap(drawable: Drawable, sizePx: Int = 128): Bitmap {
        if (drawable is BitmapDrawable && drawable.bitmap != null) {
            return drawable.bitmap
        }
        val width = if (drawable.intrinsicWidth > 0) drawable.intrinsicWidth else sizePx
        val height = if (drawable.intrinsicHeight > 0) drawable.intrinsicHeight else sizePx
        val bitmap = Bitmap.createBitmap(width.coerceAtMost(256), height.coerceAtMost(256), Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        return bitmap
    }

    fun saveDrawableToInternal(context: Context, drawable: Drawable?, prefix: String = "sc"): String? {
        if (drawable == null) return null
        return saveBitmapToInternal(context, drawableToBitmap(drawable), prefix)
    }
}

class AppDiscoveryManager(private val context: Context) {

    private val packageManager: PackageManager = context.packageManager
    private val launcherApps: LauncherApps? =
        context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps

    private var freeformCascadeIndex = 0

    suspend fun loadInstalledApps(): List<InstalledAppInfo> = withContext(Dispatchers.IO) {
        val myPkg = context.packageName
        val results = mutableListOf<InstalledAppInfo>()
        val seen = HashSet<String>()

        val la = launcherApps
        if (la != null) {
            runCatching {
                val activities = la.getActivityList(null, Process.myUserHandle())
                for (info in activities) {
                    val pkg = info.applicationInfo.packageName
                    if (pkg == myPkg) continue
                    val key = "$pkg/${info.componentName.className}"
                    if (seen.add(key)) {
                        results.add(
                            InstalledAppInfo(
                                packageName = pkg,
                                activityName = info.componentName.className,
                                label = info.label?.toString()?.takeIf { it.isNotBlank() } ?: pkg,
                                icon = runCatching { info.getIcon(0) }.getOrNull()
                            )
                        )
                    }
                }
            }
        }

        if (results.isEmpty()) {
            val mainIntent = Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
            }
            val resolved = packageManager.queryIntentActivities(mainIntent, 0)
            for (ri in resolved) {
                val pkg = ri.activityInfo.packageName
                if (pkg == myPkg) continue
                val act = ri.activityInfo.name
                val key = "$pkg/$act"
                if (seen.add(key)) {
                    results.add(
                        InstalledAppInfo(
                            packageName = pkg,
                            activityName = act,
                            label = ri.loadLabel(packageManager)?.toString() ?: pkg,
                            icon = runCatching { ri.loadIcon(packageManager) }.getOrNull()
                        )
                    )
                }
            }
        }

        results.sortedBy { it.label.lowercase() }
    }

    suspend fun loadShortcutCreators(): List<ShortcutCreatorInfo> = withContext(Dispatchers.IO) {
        val intent = Intent(Intent.ACTION_CREATE_SHORTCUT)
        val resolved = runCatching { packageManager.queryIntentActivities(intent, 0) }.getOrDefault(emptyList())
        resolved.map { ri ->
            ShortcutCreatorInfo(
                packageName = ri.activityInfo.packageName,
                activityName = ri.activityInfo.name,
                label = ri.loadLabel(packageManager)?.toString() ?: ri.activityInfo.packageName,
                icon = runCatching { ri.loadIcon(packageManager) }.getOrNull()
            )
        }.sortedBy { it.label.lowercase() }
    }

    suspend fun loadPublishedAppShortcuts(): List<AppDynamicShortcut> = withContext(Dispatchers.IO) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N_MR1) return@withContext emptyList()
        val la = launcherApps ?: return@withContext emptyList()
        if (!la.hasShortcutHostPermission()) return@withContext emptyList()

        val query = LauncherApps.ShortcutQuery().apply {
            setQueryFlags(
                LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC or
                    LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST or
                    LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED
            )
        }
        val list: List<ShortcutInfo> = runCatching {
            la.getShortcuts(query, Process.myUserHandle()).orEmpty()
        }.getOrDefault(emptyList())

        list.map { sc ->
            val icon = runCatching { la.getShortcutIconDrawable(sc, 0) }.getOrNull()
            AppDynamicShortcut(
                packageName = sc.`package`,
                shortcutId = sc.id,
                label = (sc.shortLabel ?: sc.longLabel ?: sc.id).toString(),
                icon = icon
            )
        }.sortedBy { it.label.lowercase() }
    }

    fun hasShortcutHostPermission(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N_MR1) return false
        return runCatching { launcherApps?.hasShortcutHostPermission() == true }.getOrDefault(false)
    }

    fun isDefaultHomeLauncher(): Boolean {
        val intent = Intent(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_HOME) }
        val resolved = packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
        return resolved?.activityInfo?.packageName == context.packageName
    }

    fun openDefaultHomeSettings() {
        val intent = Intent(Settings.ACTION_HOME_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }.onFailure {
            runCatching {
                context.startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
        }
    }

    fun openDeveloperOptions() {
        val devIntent = Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(devIntent) }.onFailure {
            runCatching {
                context.startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
        }
    }

    fun openAppInfo(packageName: String) {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun getAppIcon(packageName: String): Drawable? {
        return runCatching { packageManager.getApplicationIcon(packageName) }.getOrNull()
    }

    fun launchAndroidApp(
        packageName: String,
        activityName: String? = null,
        floatingFreeform: Boolean = false
    ): Boolean {
        val intent = if (!activityName.isNullOrBlank()) {
            Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
                component = ComponentName(packageName, activityName)
            }
        } else {
            packageManager.getLaunchIntentForPackage(packageName)
        } ?: return false

        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (floatingFreeform) {
            intent.addFlags(Intent.FLAG_ACTIVITY_LAUNCH_ADJACENT or Intent.FLAG_ACTIVITY_MULTIPLE_TASK)
        }

        val options = if (floatingFreeform) buildFreeformOptions() else null
        return runCatching {
            if (options != null) {
                context.startActivity(intent, options.toBundle())
            } else {
                context.startActivity(intent)
            }
            true
        }.getOrElse {
            runCatching {
                context.startActivity(Intent(intent).apply { flags = Intent.FLAG_ACTIVITY_NEW_TASK })
                true
            }.getOrDefault(false)
        }
    }

    fun launchPinnedShortcut(
        packageName: String,
        shortcutId: String,
        floatingFreeform: Boolean = false
    ): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N_MR1) {
            val la = launcherApps
            if (la != null) {
                val options = if (floatingFreeform) buildFreeformOptions()?.toBundle() else null
                val ok = runCatching {
                    la.startShortcut(packageName, shortcutId, null, options, Process.myUserHandle())
                    true
                }.getOrDefault(false)
                if (ok) return true
            }
        }
        // Fallback: open the host package if Android revoked host permission
        val fallback = launchAndroidApp(packageName, null, floatingFreeform)
        if (!fallback) {
            Toast.makeText(
                context,
                "Set WinDeck as Default Home Launcher to launch pinned shortcuts directly.",
                Toast.LENGTH_LONG
            ).show()
        }
        return fallback
    }

    fun launchLegacyShortcut(intentUri: String, floatingFreeform: Boolean = false): Boolean {
        return runCatching {
            val intent = Intent.parseUri(intentUri, Intent.URI_INTENT_SCHEME).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                if (floatingFreeform) {
                    addFlags(Intent.FLAG_ACTIVITY_LAUNCH_ADJACENT or Intent.FLAG_ACTIVITY_MULTIPLE_TASK)
                }
            }
            val options = if (floatingFreeform) buildFreeformOptions() else null
            if (options != null) {
                context.startActivity(intent, options.toBundle())
            } else {
                context.startActivity(intent)
            }
            true
        }.getOrDefault(false)
    }

    private fun buildFreeformOptions(): ActivityOptions? {
        return runCatching {
            val opts = ActivityOptions.makeBasic()
            val dm = context.resources.displayMetrics
            val screenW = dm.widthPixels
            val screenH = dm.heightPixels
            val winW = (screenW * 0.68f).toInt().coerceAtLeast(480)
            val winH = (screenH * 0.72f).toInt().coerceAtLeast(420)
            val cascadeOffset = (freeformCascadeIndex++ % 4) * 36
            val left = ((screenW - winW) / 2 + cascadeOffset).coerceIn(24, (screenW - winW).coerceAtLeast(24))
            val top = ((screenH - winH) / 2 - 20 + cascadeOffset).coerceIn(24, (screenH - winH).coerceAtLeast(24))
            opts.setLaunchBounds(Rect(left, top, left + winW, top + winH))

            // Request Android WINDOWING_MODE_FREEFORM (5) via hidden setter when supported by ROM
            runCatching {
                val method = ActivityOptions::class.java.getMethod("setLaunchWindowingMode", Int::class.javaPrimitiveType)
                method.invoke(opts, 5)
            }
            opts
        }.getOrNull()
    }
}
