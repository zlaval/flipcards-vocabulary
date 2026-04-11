package com.ezla.vocabulary.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.ezla.vocabulary.data.entity.DictionaryEntity
import com.ezla.vocabulary.data.entity.Level

@Dao
interface DictionaryDao {

    @Query(
        """
        SELECT COUNT(*)
        FROM dictionary
        WHERE language_code = :languageCode
          AND LOWER(lexeme) = LOWER(:lexeme)
          AND level = :level
          AND (:customCollectionId IS NULL OR custom_collection_id = :customCollectionId)
        """
    )
    suspend fun countByLanguageAndLexemeAndLevel(
        languageCode: String,
        lexeme: String,
        level: Level,
        customCollectionId: String? = null
    ): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(items: List<DictionaryEntity>)

    @Query(
        """
        SELECT d.*
        FROM dictionary d
        WHERE d.level = :level
          AND d.topic IN (:topics)
          AND d.language_code = :languageCode
          AND (:customCollectionId IS NULL OR d.custom_collection_id = :customCollectionId)
          AND (:minFrequency IS NULL OR d.frequency >= :minFrequency)
          AND (:maxFrequency IS NULL OR d.frequency <= :maxFrequency)
          AND NOT EXISTS (
              SELECT 1 
              FROM progresses p 
              WHERE p.lexeme_code = d.lexeme_code
                AND p.language_code = :languageCode
          )
        ORDER BY d.lexeme ASC
        LIMIT :limit
        """
    )
    suspend fun pickNextLexemesAlphabetical(
        level: Level,
        languageCode: String,
        topics: List<String>,
        customCollectionId: String?,
        minFrequency: Int?,
        maxFrequency: Int?,
        limit: Int
    ): List<DictionaryEntity>

    @Query(
        """
        SELECT lexeme
        FROM dictionary
        WHERE language_code = :languageCode
          AND lexeme_code != :excludeLexemeCode
          AND LOWER(lexeme) LIKE LOWER(:prefix) || '%'
        ORDER BY RANDOM()
        LIMIT :limit
        """
    )
    suspend fun pickLexemesByPrefix(
        languageCode: String,
        prefix: String,
        excludeLexemeCode: String,
        limit: Int
    ): List<String>

    @Query(
        """
        SELECT lexeme
        FROM dictionary
        WHERE language_code = :languageCode
        ORDER BY RANDOM()
        LIMIT :limit
        """
    )
    suspend fun pickRandomLexemes(
        languageCode: String,
        limit: Int
    ): List<String>

    @Query(
        """
        SELECT d.*
        FROM dictionary d
        WHERE d.level = :level
          AND d.topic IN (:topics)
          AND d.language_code = :languageCode
          AND (:customCollectionId IS NULL OR d.custom_collection_id = :customCollectionId)
          AND (:minFrequency IS NULL OR d.frequency >= :minFrequency)
          AND (:maxFrequency IS NULL OR d.frequency <= :maxFrequency)
          AND NOT EXISTS (
              SELECT 1 
              FROM progresses p 
              WHERE p.lexeme_code = d.lexeme_code
                AND p.language_code = :languageCode
          )
        ORDER BY d.frequency DESC, d.lexeme ASC
        LIMIT :limit
        """
    )
    suspend fun pickNextLexemesByFrequency(
        level: Level,
        languageCode: String,
        topics: List<String>,
        customCollectionId: String?,
        minFrequency: Int?,
        maxFrequency: Int?,
        limit: Int
    ): List<DictionaryEntity>

    @Query(
        """
        SELECT COUNT(*)
        FROM dictionary d
        WHERE d.level = :level
          AND d.topic IN (:topics)
          AND d.language_code = :languageCode
          AND (:customCollectionId IS NULL OR d.custom_collection_id = :customCollectionId)
          AND (:minFrequency IS NULL OR d.frequency >= :minFrequency)
          AND (:maxFrequency IS NULL OR d.frequency <= :maxFrequency)
          AND NOT EXISTS (
              SELECT 1
              FROM progresses p
              WHERE p.lexeme_code = d.lexeme_code
                AND p.language_code = :languageCode
          )
        """
    )
    suspend fun countRemaining(
        level: Level,
        languageCode: String,
        topics: List<String>,
        customCollectionId: String?,
        minFrequency: Int?,
        maxFrequency: Int?,
    ): Int

    @Query(
        """
        SELECT * FROM dictionary 
        WHERE lexeme_code IN (:ids) 
          AND language_code IN (:languageCodes)
        """
    )
    suspend fun findByLexemeCodesAndLanguages(
        ids: List<String>,
        languageCodes: List<String>
    ): List<DictionaryEntity>

    @Query("DELETE FROM dictionary WHERE custom_collection_id = :customCollectionId")
    suspend fun deleteByCustomCollectionId(customCollectionId: String)

}
