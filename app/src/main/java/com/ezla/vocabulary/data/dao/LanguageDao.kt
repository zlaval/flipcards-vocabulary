package com.ezla.vocabulary.data.dao

import androidx.room.Dao
import androidx.room.Query

@Dao
interface LanguageDao {

    @Query("SELECT EXISTS(SELECT 1 FROM languages WHERE LOWER(code) = LOWER(:code))")
    suspend fun existsByCode(code: String): Boolean
}
