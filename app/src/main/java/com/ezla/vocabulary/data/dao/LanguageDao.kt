package com.ezla.vocabulary.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.ezla.vocabulary.data.entity.LanguageEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface LanguageDao {

    @Query("SELECT EXISTS(SELECT 1 FROM languages WHERE LOWER(code) = LOWER(:code))")
    suspend fun existsByCode(code: String): Boolean

    @Query("SELECT * FROM languages WHERE LOWER(code) = LOWER(:code)")
    suspend fun findByCode(code: String): LanguageEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(language: LanguageEntity)

    @Update
    suspend fun update(language: LanguageEntity)

    @Query("SELECT * FROM languages ORDER BY name")
    fun observeAll(): Flow<List<LanguageEntity>>

    @Query("SELECT * FROM languages WHERE active = 1 ORDER BY name")
    fun observeActive(): Flow<List<LanguageEntity>>
}
