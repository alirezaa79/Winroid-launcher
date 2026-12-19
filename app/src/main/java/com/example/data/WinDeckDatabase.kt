package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        DesktopItemEntity::class,
        TaskbarPinEntity::class,
        BrowserBookmarkEntity::class,
        SafMountEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class WinDeckDatabase : RoomDatabase() {
    abstract fun desktopDao(): DesktopDao

    companion object {
        @Volatile
        private var INSTANCE: WinDeckDatabase? = null

        fun getInstance(context: Context): WinDeckDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    WinDeckDatabase::class.java,
                    "windeck_launcher.db"
                ).fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
