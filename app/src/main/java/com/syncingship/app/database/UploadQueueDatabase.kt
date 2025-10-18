package com.syncingship.app.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
    entities = [UploadQueueEntity::class],
    version = 1,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class UploadQueueDatabase : RoomDatabase() {
    
    abstract fun uploadQueueDao(): UploadQueueDao
    
    companion object {
        @Volatile
        private var INSTANCE: UploadQueueDatabase? = null
        
        fun getDatabase(context: Context): UploadQueueDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    UploadQueueDatabase::class.java,
                    "upload_queue_database"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
