package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class DesktopItemType {
    BUILT_IN_APP,
    ANDROID_APP,
    PINNED_SHORTCUT,
    LEGACY_SHORTCUT,
    DESKTOP_FOLDER,
    TEXT_FILE,
    WEB_LINK
}

enum class BuiltInAppId {
    FILE_EXPLORER,
    RECYCLE_BIN,
    NOTEPAD,
    CALCULATOR,
    TASK_MANAGER,
    WEB_BROWSER,
    SETTINGS,
    FOLDER_VIEW
}

@Entity(tableName = "desktop_items")
data class DesktopItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val type: String, // DesktopItemType.name
    val gridCol: Int,
    val gridRow: Int,
    val builtInAppId: String? = null, // BuiltInAppId.name
    val packageName: String? = null,
    val activityName: String? = null,
    val shortcutId: String? = null,
    val intentUri: String? = null,
    val iconPath: String? = null,
    val targetPath: String? = null, // local file path, folder path, or URL
    val parentFolderId: Long? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "taskbar_pins")
data class TaskbarPinEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val builtInAppId: String? = null,
    val packageName: String? = null,
    val activityName: String? = null,
    val shortcutId: String? = null,
    val intentUri: String? = null,
    val iconPath: String? = null,
    val sortOrder: Int = 0
)

@Entity(tableName = "browser_bookmarks")
data class BrowserBookmarkEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val url: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "saf_mounts")
data class SafMountEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val displayName: String,
    val treeUri: String,
    val addedAt: Long = System.currentTimeMillis()
)
