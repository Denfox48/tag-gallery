package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.local.dao.GalleryDao
import com.example.data.local.entity.FolderEntity
import com.example.data.local.entity.MediaEntity
import com.example.data.local.entity.MediaTagCrossRef
import com.example.data.local.entity.TagEntity

@Database(
    entities = [
        FolderEntity::class,
        MediaEntity::class,
        TagEntity::class,
        MediaTagCrossRef::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun galleryDao(): GalleryDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "tag_gallery_database"
                ).fallbackToDestructiveMigration().build()
                INSTANCE = instance
                instance
            }
        }
    }
}
