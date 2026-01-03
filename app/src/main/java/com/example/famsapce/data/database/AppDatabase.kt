package com.example.famsapce.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.famsapce.data.dao.FileDao
import com.example.famsapce.data.dao.FolderDao
import com.example.famsapce.data.dao.MemberDao
import com.example.famsapce.data.dao.MemberQrDao
import com.example.famsapce.data.dao.SpaceDao
import com.example.famsapce.data.entity.FileEntity
import com.example.famsapce.data.entity.FolderEntity
import com.example.famsapce.data.entity.MemberEntity
import com.example.famsapce.data.entity.MemberQrEntity
import com.example.famsapce.data.entity.SpaceEntity

@Database(
    entities = [
        SpaceEntity::class,
        MemberEntity::class,
        FolderEntity::class,
        FileEntity::class,
        MemberQrEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun spaceDao(): SpaceDao
    abstract fun memberDao(): MemberDao
    abstract fun folderDao(): FolderDao
    abstract fun fileDao(): FileDao
    abstract fun memberQrDao(): MemberQrDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "famspace_db"
                ).fallbackToDestructiveMigration().build()
                INSTANCE = instance
                instance
            }
        }
    }
}
