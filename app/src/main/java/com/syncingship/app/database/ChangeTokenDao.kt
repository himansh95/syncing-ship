package com.syncingship.app.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface ChangeTokenDao {
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveToken(token: ChangeTokenEntity)
    
    @Query("SELECT * FROM change_tokens WHERE dataType = :dataType")
    suspend fun getToken(dataType: String): ChangeTokenEntity?
    
    @Query("DELETE FROM change_tokens WHERE dataType = :dataType")
    suspend fun deleteToken(dataType: String)
    
    @Query("SELECT token FROM change_tokens WHERE dataType = :dataType")
    suspend fun getTokenString(dataType: String): String?
}
