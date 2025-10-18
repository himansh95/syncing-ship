package com.syncingship.app.database

import androidx.room.TypeConverter

class Converters {
    @TypeConverter
    fun fromUploadStatus(value: UploadStatus): String {
        return value.name
    }
    
    @TypeConverter
    fun toUploadStatus(value: String): UploadStatus {
        return UploadStatus.valueOf(value)
    }
}
