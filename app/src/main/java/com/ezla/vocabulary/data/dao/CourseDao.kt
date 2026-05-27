package com.ezla.vocabulary.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.ezla.vocabulary.data.entity.CourseEntity
import com.ezla.vocabulary.data.entity.Level
import kotlinx.coroutines.flow.Flow

@Dao
interface CourseDao {

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(entity: CourseEntity)

    @Update
    suspend fun update(entity: CourseEntity): Int

    @Query("SELECT * FROM courses")
    fun observeAll(): Flow<List<CourseEntity>>

    @Query("SELECT * FROM courses WHERE active = 1")
    suspend fun findActive(): CourseEntity?

    @Query("UPDATE courses SET active = 0")
    suspend fun deactivateAll()

    @Query(
        """
        SELECT * FROM courses
        WHERE level = :level
        LIMIT 1
        """
    )
    suspend fun findByLevel(level: Level): CourseEntity?

    @Query(
        """
        SELECT * FROM courses
        WHERE level = :level AND custom_name = :customName AND language_code = :languageCode
        LIMIT 1
        """
    )
    suspend fun findCustomCourse(level: Level, customName: String, languageCode: String): CourseEntity?

    @Query("SELECT * FROM courses WHERE id = :id LIMIT 1")
    suspend fun findById(id: String): CourseEntity?

    @Query("DELETE FROM courses WHERE id = :id")
    suspend fun deleteById(id: String)

    @Transaction
    suspend fun replaceActive(entity:CourseEntity) {
        deactivateAll()
        val updated = update(entity)
        if (updated == 0) {
            insert(entity)
        }
    }

}
