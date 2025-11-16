package com.ezla.vocabulary.data.dao

import androidx.room.Dao
import androidx.room.Query
import com.ezla.vocabulary.data.entity.LanguageEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface LanguageDao {

    @Query("SELECT EXISTS(SELECT 1 FROM languages WHERE LOWER(code) = LOWER(:code))")
    suspend fun existsByCode(code: String): Boolean

    @Query("SELECT * FROM languages ORDER BY name")
    fun observeAll(): Flow<List<LanguageEntity>>

    @Query("SELECT * FROM languages WHERE active = 1 ORDER BY name")
    fun observeActive(): Flow<List<LanguageEntity>>
}
