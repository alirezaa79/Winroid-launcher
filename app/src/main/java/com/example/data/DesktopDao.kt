package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface DesktopDao {
    @Query("SELECT * FROM desktop_items WHERE parentFolderId IS NULL ORDER BY gridCol ASC, gridRow ASC")
    fun observeRootDesktopItems(): Flow<List<DesktopItemEntity>>

    @Query("SELECT * FROM desktop_items WHERE parentFolderId = :folderId ORDER BY title ASC")
    fun observeFolderItems(folderId: Long): Flow<List<DesktopItemEntity>>

    @Query("SELECT * FROM desktop_items ORDER BY createdAt DESC")
    suspend fun getAllDesktopItemsOnce(): List<DesktopItemEntity>

    @Query("SELECT COUNT(*) FROM desktop_items")
    suspend fun countDesktopItems(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDesktopItem(item: DesktopItemEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDesktopItems(items: List<DesktopItemEntity>)

    @Update
    suspend fun updateDesktopItem(item: DesktopItemEntity)

    @Query("UPDATE desktop_items SET gridCol = :col, gridRow = :row WHERE id = :id")
    suspend fun updateItemPosition(id: Long, col: Int, row: Int)

    @Query("UPDATE desktop_items SET title = :title WHERE id = :id")
    suspend fun renameDesktopItem(id: Long, title: String)

    @Query("DELETE FROM desktop_items WHERE id = :id")
    suspend fun deleteDesktopItem(id: Long)

    // Taskbar pins
    @Query("SELECT * FROM taskbar_pins ORDER BY sortOrder ASC, id ASC")
    fun observeTaskbarPins(): Flow<List<TaskbarPinEntity>>

    @Query("SELECT COUNT(*) FROM taskbar_pins")
    suspend fun countTaskbarPins(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTaskbarPin(pin: TaskbarPinEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTaskbarPins(pins: List<TaskbarPinEntity>)

    @Query("DELETE FROM taskbar_pins WHERE id = :id")
    suspend fun deleteTaskbarPin(id: Long)

    @Query("DELETE FROM taskbar_pins WHERE builtInAppId = :builtInAppId")
    suspend fun deleteTaskbarPinByBuiltIn(builtInAppId: String)

    @Query("DELETE FROM taskbar_pins WHERE packageName = :packageName AND shortcutId IS NULL")
    suspend fun deleteTaskbarPinByPackage(packageName: String)

    // Browser bookmarks
    @Query("SELECT * FROM browser_bookmarks ORDER BY id ASC")
    fun observeBookmarks(): Flow<List<BrowserBookmarkEntity>>

    @Query("SELECT COUNT(*) FROM browser_bookmarks")
    suspend fun countBookmarks(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBookmark(bookmark: BrowserBookmarkEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBookmarks(bookmarks: List<BrowserBookmarkEntity>)

    @Query("DELETE FROM browser_bookmarks WHERE id = :id")
    suspend fun deleteBookmark(id: Long)

    // SAF mounts
    @Query("SELECT * FROM saf_mounts ORDER BY addedAt ASC")
    fun observeSafMounts(): Flow<List<SafMountEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSafMount(mount: SafMountEntity): Long

    @Query("DELETE FROM saf_mounts WHERE id = :id")
    suspend fun deleteSafMount(id: Long)
}
