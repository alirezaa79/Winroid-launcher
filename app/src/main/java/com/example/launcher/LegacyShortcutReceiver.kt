package com.example.launcher

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.os.Build
import android.widget.Toast
import com.example.data.DesktopItemEntity
import com.example.data.DesktopItemType
import com.example.data.DesktopRepository
import com.example.data.WinDeckDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Captures legacy com.android.launcher.action.INSTALL_SHORTCUT broadcasts sent by older
 * Windows/PC emulators and custom game launchers to drop icons straight onto the WinDeck desktop.
 */
class LegacyShortcutReceiver : BroadcastReceiver() {

    @Suppress("DEPRECATION")
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != "com.android.launcher.action.INSTALL_SHORTCUT") return

        val shortcutName = intent.getStringExtra(Intent.EXTRA_SHORTCUT_NAME)?.takeIf { it.isNotBlank() }
            ?: "Game Shortcut"

        val launchIntent: Intent? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(Intent.EXTRA_SHORTCUT_INTENT, Intent::class.java)
        } else {
            intent.getParcelableExtra(Intent.EXTRA_SHORTCUT_INTENT)
        }
        if (launchIntent == null) return

        val iconBitmap: Bitmap? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(Intent.EXTRA_SHORTCUT_ICON, Bitmap::class.java)
        } else {
            intent.getParcelableExtra(Intent.EXTRA_SHORTCUT_ICON)
        }

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val savedIcon = iconBitmap?.let {
                    IconStorageHelper.saveBitmapToInternal(context.applicationContext, it, "legacy")
                }
                val uriString = launchIntent.toUri(Intent.URI_INTENT_SCHEME)
                val targetPkg = launchIntent.`package` ?: launchIntent.component?.packageName
                val repo = DesktopRepository(
                    WinDeckDatabase.getInstance(context.applicationContext).desktopDao()
                )
                repo.addDesktopItem(
                    DesktopItemEntity(
                        title = shortcutName,
                        type = DesktopItemType.LEGACY_SHORTCUT.name,
                        gridCol = -1,
                        gridRow = -1,
                        packageName = targetPkg,
                        intentUri = uriString,
                        iconPath = savedIcon
                    )
                )
                CoroutineScope(Dispatchers.Main).launch {
                    Toast.makeText(
                        context.applicationContext,
                        "Shortcut \"$shortcutName\" pinned to desktop",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
