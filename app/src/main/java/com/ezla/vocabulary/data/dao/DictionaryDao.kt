package com.ezla.vocabulary.data.dao

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Query
import com.ezla.vocabulary.data.entity.DictionaryEntity
import com.ezla.vocabulary.data.entity.Level

@Dao
interface DictionaryDao {

    @Query(
        """
        SELECT d.*
        FROM dictionary d
        WHERE  d.level = :level
          AND d.topic in (:topics)
          AND d.chapter in (:chapters) 
          AND NOT EXISTS (
              SELECT 1 
              FROM progresses p 
              WHERE p.lexeme_id = d.lexemeCode 
          )
        LIMIT :limit
        """
    )
    suspend fun pickNextLexemes(
        level: Level,
        topics: List<String>,
        chapters: List<String>,
        limit: Int
    ): List<DictionaryEntity>

    @Query(
        """
        SELECT COUNT(*)
        FROM dictionary d
        WHERE d.level = :level
          AND d.topic  in  (:topics)
          AND d.chapter in (:chapters)
          AND NOT EXISTS (
              SELECT 1
              FROM progresses p
              WHERE p.lexeme_id = d.lexemeCode
          )
        """
    )
    suspend fun countRemaining(
        level: Level,
        topics: List<String>,
        chapters: List<String>,
    ): Int

    @Query("SELECT * FROM dictionary WHERE lexemeCode IN ( :ids )")
    suspend fun findByIds(ids: List<String>): List<DictionaryEntity>

    @Query(
        """
        SELECT DISTINCT chapter
        FROM dictionary
        WHERE chapter IS NOT NULL AND TRIM(chapter) != ''
        ORDER BY chapter ASC
        """
    )
    suspend fun loadDistinctChapters(): List<String>

    @Query(
        """
        SELECT DISTINCT chapter
        FROM dictionary
        WHERE level = :level
          AND chapter IS NOT NULL AND TRIM(chapter) != ''
        ORDER BY chapter ASC
        """
    )
    suspend fun loadDistinctChaptersByLevel(level: Level): List<String>

}

data class DictionaryWithLocal(
    @Embedded(prefix = "base_")
    val base: DictionaryEntity,
    @Embedded(prefix = "local_")
    val localization: DictionaryLocalization? = null
)

data class DictionaryLocalization(
    @ColumnInfo(name = "lexeme")
    val lexeme: String? = null,
    @ColumnInfo(name = "definition")
    val definition: String? = null,
    @ColumnInfo(name = "example")
    val example: String? = null,
)
