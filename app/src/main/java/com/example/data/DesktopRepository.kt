package com.example.data

import kotlinx.coroutines.flow.Flow

class DesktopRepository(private val dao: DesktopDao) {

    val rootDesktopItems: Flow<List<DesktopItemEntity>> = dao.observeRootDesktopItems()
    val taskbarPins: Flow<List<TaskbarPinEntity>> = dao.observeTaskbarPins()
    val bookmarks: Flow<List<BrowserBookmarkEntity>> = dao.observeBookmarks()
    val safMounts: Flow<List<SafMountEntity>> = dao.observeSafMounts()

    fun folderItems(folderId: Long): Flow<List<DesktopItemEntity>> = dao.observeFolderItems(folderId)

    suspend fun ensureSeeded() {
        if (dao.countDesktopItems() == 0) {
            dao.insertDesktopItems(
                listOf(
                    DesktopItemEntity(
                        title = "This PC",
                        type = DesktopItemType.BUILT_IN_APP.name,
                        gridCol = 0,
                        gridRow = 0,
                        builtInAppId = BuiltInAppId.FILE_EXPLORER.name
                    ),
                    DesktopItemEntity(
                        title = "Recycle Bin",
                        type = DesktopItemType.BUILT_IN_APP.name,
                        gridCol = 0,
                        gridRow = 1,
                        builtInAppId = BuiltInAppId.RECYCLE_BIN.name
                    ),
                    DesktopItemEntity(
                        title = "Edge Browser",
                        type = DesktopItemType.BUILT_IN_APP.name,
                        gridCol = 0,
                        gridRow = 2,
                        builtInAppId = BuiltInAppId.WEB_BROWSER.name
                    ),
                    DesktopItemEntity(
                        title = "Notepad",
                        type = DesktopItemType.BUILT_IN_APP.name,
                        gridCol = 0,
                        gridRow = 3,
                        builtInAppId = BuiltInAppId.NOTEPAD.name
                    ),
                    DesktopItemEntity(
                        title = "Calculator",
                        type = DesktopItemType.BUILT_IN_APP.name,
                        gridCol = 1,
                        gridRow = 0,
                        builtInAppId = BuiltInAppId.CALCULATOR.name
                    ),
                    DesktopItemEntity(
                        title = "Task Manager",
                        type = DesktopItemType.BUILT_IN_APP.name,
                        gridCol = 1,
                        gridRow = 1,
                        builtInAppId = BuiltInAppId.TASK_MANAGER.name
                    ),
                    DesktopItemEntity(
                        title = "Settings",
                        type = DesktopItemType.BUILT_IN_APP.name,
                        gridCol = 1,
                        gridRow = 2,
                        builtInAppId = BuiltInAppId.SETTINGS.name
                    )
                )
            )
        }

        if (dao.countTaskbarPins() == 0) {
            dao.insertTaskbarPins(
                listOf(
                    TaskbarPinEntity(
                        title = "File Explorer",
                        builtInAppId = BuiltInAppId.FILE_EXPLORER.name,
                        sortOrder = 0
                    ),
                    TaskbarPinEntity(
                        title = "Edge Browser",
                        builtInAppId = BuiltInAppId.WEB_BROWSER.name,
                        sortOrder = 1
                    ),
                    TaskbarPinEntity(
                        title = "Notepad",
                        builtInAppId = BuiltInAppId.NOTEPAD.name,
                        sortOrder = 2
                    ),
                    TaskbarPinEntity(
                        title = "Calculator",
                        builtInAppId = BuiltInAppId.CALCULATOR.name,
                        sortOrder = 3
                    ),
                    TaskbarPinEntity(
                        title = "Task Manager",
                        builtInAppId = BuiltInAppId.TASK_MANAGER.name,
                        sortOrder = 4
                    ),
                    TaskbarPinEntity(
                        title = "Settings",
                        builtInAppId = BuiltInAppId.SETTINGS.name,
                        sortOrder = 5
                    )
                )
            )
        }

        if (dao.countBookmarks() == 0) {
            dao.insertBookmarks(
                listOf(
                    BrowserBookmarkEntity(title = "Google", url = "https://www.google.com"),
                    BrowserBookmarkEntity(title = "Wikipedia", url = "https://en.wikipedia.org"),
                    BrowserBookmarkEntity(title = "GitHub", url = "https://github.com"),
                    BrowserBookmarkEntity(title = "YouTube", url = "https://www.youtube.com")
                )
            )
        }
    }

    suspend fun findNextFreeCell(maxRows: Int = 6): Pair<Int, Int> {
        val occupied = dao.getAllDesktopItemsOnce()
            .filter { it.parentFolderId == null }
            .map { it.gridCol to it.gridRow }
            .toSet()
        for (col in 0..14) {
            for (row in 0 until maxRows) {
                if ((col to row) !in occupied) return col to row
            }
        }
        return 0 to 0
    }

    suspend fun addDesktopItem(item: DesktopItemEntity): Long {
        val (col, row) = if (item.gridCol < 0 || item.gridRow < 0) {
            findNextFreeCell()
        } else {
            item.gridCol to item.gridRow
        }
        return dao.insertDesktopItem(item.copy(gridCol = col, gridRow = row))
    }

    suspend fun moveDesktopItem(id: Long, col: Int, row: Int) {
        dao.updateItemPosition(id, col.coerceAtLeast(0), row.coerceAtLeast(0))
    }

    suspend fun renameDesktopItem(id: Long, newTitle: String) {
        if (newTitle.isNotBlank()) dao.renameDesktopItem(id, newTitle.trim())
    }

    suspend fun removeDesktopItem(id: Long) = dao.deleteDesktopItem(id)

    suspend fun addTaskbarPin(pin: TaskbarPinEntity) = dao.insertTaskbarPin(pin)
    suspend fun removeTaskbarPin(id: Long) = dao.deleteTaskbarPin(id)

    suspend fun addBookmark(title: String, url: String) {
        dao.insertBookmark(BrowserBookmarkEntity(title = title, url = url))
    }

    suspend fun removeBookmark(id: Long) = dao.deleteBookmark(id)

    suspend fun addSafMount(displayName: String, treeUri: String) {
        dao.insertSafMount(SafMountEntity(displayName = displayName, treeUri = treeUri))
    }

    suspend fun removeSafMount(id: Long) = dao.deleteSafMount(id)
}
