package com.example.ui.components

import android.graphics.BitmapFactory
import android.graphics.drawable.Drawable
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.StickyNote2
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.BuiltInAppId
import com.example.data.DesktopItemEntity
import com.example.data.DesktopItemType
import com.example.launcher.IconStorageHelper
import java.io.File

@Composable
fun BuiltInAppBadge(
    appId: BuiltInAppId,
    size: Dp = 44.dp,
    modifier: Modifier = Modifier
) {
    val (colors, icon) = when (appId) {
        BuiltInAppId.FILE_EXPLORER -> Pair(
            listOf(Color(0xFFFFCA28), Color(0xFFE68A00)),
            Icons.Default.Computer
        )
        BuiltInAppId.RECYCLE_BIN -> Pair(
            listOf(Color(0xFF64748B), Color(0xFF334155)),
            Icons.Default.Delete
        )
        BuiltInAppId.NOTEPAD -> Pair(
            listOf(Color(0xFF38BDF8), Color(0xFF0284C7)),
            Icons.Default.StickyNote2
        )
        BuiltInAppId.CALCULATOR -> Pair(
            listOf(Color(0xFF34D399), Color(0xFF059669)),
            Icons.Default.Calculate
        )
        BuiltInAppId.TASK_MANAGER -> Pair(
            listOf(Color(0xFF818CF8), Color(0xFF4F46E5)),
            Icons.Default.Memory
        )
        BuiltInAppId.WEB_BROWSER -> Pair(
            listOf(Color(0xFF22D3EE), Color(0xFF0078D4)),
            Icons.Default.Language
        )
        BuiltInAppId.SETTINGS -> Pair(
            listOf(Color(0xFF94A3B8), Color(0xFF475569)),
            Icons.Default.Settings
        )
        BuiltInAppId.FOLDER_VIEW -> Pair(
            listOf(Color(0xFFFBBF24), Color(0xFFD97706)),
            Icons.Default.Folder
        )
    }

    GradientIconTile(
        colors = colors,
        icon = icon,
        contentDescription = appId.name,
        size = size,
        modifier = modifier
    )
}

@Composable
fun GradientIconTile(
    colors: List<Color>,
    icon: ImageVector,
    contentDescription: String,
    size: Dp = 44.dp,
    modifier: Modifier = Modifier
) {
    val corner = (size.value * 0.24f).dp
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(corner))
            .background(Brush.linearGradient(colors))
            .border(0.8.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(corner)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = Color.White,
            modifier = Modifier.size(size * 0.56f)
        )
    }
}

@Composable
fun DrawableIconImage(
    drawable: Drawable?,
    contentDescription: String,
    size: Dp = 44.dp,
    modifier: Modifier = Modifier
) {
    val bitmap = remember(drawable) {
        drawable?.let { IconStorageHelper.drawableToBitmap(it, 128).asImageBitmap() }
    }
    if (bitmap != null) {
        Image(
            bitmap = bitmap,
            contentDescription = contentDescription,
            contentScale = ContentScale.Fit,
            modifier = modifier
                .size(size)
                .clip(RoundedCornerShape((size.value * 0.22f).dp))
        )
    } else {
        GradientIconTile(
            colors = listOf(Color(0xFF60CDFF), Color(0xFF0078D4)),
            icon = Icons.Default.SportsEsports,
            contentDescription = contentDescription,
            size = size,
            modifier = modifier
        )
    }
}

@Composable
fun DesktopItemVisualIcon(
    item: DesktopItemEntity,
    size: Dp = 46.dp,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val itemType = remember(item.type) { runCatching { DesktopItemType.valueOf(item.type) }.getOrNull() }
    val isShortcut = itemType == DesktopItemType.PINNED_SHORTCUT || itemType == DesktopItemType.LEGACY_SHORTCUT

    Box(modifier = modifier.size(size)) {
        when (itemType) {
            DesktopItemType.BUILT_IN_APP -> {
                val appId = item.builtInAppId?.let { runCatching { BuiltInAppId.valueOf(it) }.getOrNull() }
                    ?: BuiltInAppId.FILE_EXPLORER
                BuiltInAppBadge(appId = appId, size = size)
            }
            DesktopItemType.DESKTOP_FOLDER -> {
                GradientIconTile(
                    colors = listOf(Color(0xFFFCD34D), Color(0xFFD97706)),
                    icon = Icons.Default.Folder,
                    contentDescription = item.title,
                    size = size
                )
            }
            DesktopItemType.TEXT_FILE -> {
                GradientIconTile(
                    colors = listOf(Color(0xFF60A5FA), Color(0xFF1D4ED8)),
                    icon = Icons.Default.Description,
                    contentDescription = item.title,
                    size = size
                )
            }
            DesktopItemType.WEB_LINK -> {
                GradientIconTile(
                    colors = listOf(Color(0xFF22D3EE), Color(0xFF0369A1)),
                    icon = Icons.Default.Language,
                    contentDescription = item.title,
                    size = size
                )
            }
            DesktopItemType.ANDROID_APP,
            DesktopItemType.PINNED_SHORTCUT,
            DesktopItemType.LEGACY_SHORTCUT -> {
                val diskBitmap = remember(item.iconPath) {
                    item.iconPath?.takeIf { File(it).exists() }?.let { path ->
                        runCatching { BitmapFactory.decodeFile(path)?.asImageBitmap() }.getOrNull()
                    }
                }
                if (diskBitmap != null) {
                    Image(
                        bitmap = diskBitmap,
                        contentDescription = item.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape((size.value * 0.22f).dp))
                    )
                } else {
                    val pkgDrawable = remember(item.packageName) {
                        item.packageName?.let {
                            runCatching { context.packageManager.getApplicationIcon(it) }.getOrNull()
                        }
                    }
                    DrawableIconImage(
                        drawable = pkgDrawable,
                        contentDescription = item.title,
                        size = size
                    )
                }
            }
            null -> {
                BuiltInAppBadge(appId = BuiltInAppId.FILE_EXPLORER, size = size)
            }
        }

        // Authentic Windows Shortcut Arrow Badge for Winlator / Bannerlator / Game shortcuts
        if (isShortcut) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .size(16.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(0xEEFFFFFF))
                    .border(0.6.dp, Color(0xFF0078D4), RoundedCornerShape(4.dp))
                    .padding(2.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Reply,
                    contentDescription = "Shortcut badge",
                    tint = Color(0xFF0078D4),
                    modifier = Modifier.size(11.dp)
                )
            }
        }
    }
}
