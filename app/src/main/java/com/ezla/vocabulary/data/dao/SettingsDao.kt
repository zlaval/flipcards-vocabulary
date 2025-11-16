package com.ezla.vocabulary.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.ezla.vocabulary.data.entity.SettingsEntity

@Dao
interface SettingsDao {

    @Query("SELECT COUNT(*) FROM settings")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: SettingsEntity)
}
