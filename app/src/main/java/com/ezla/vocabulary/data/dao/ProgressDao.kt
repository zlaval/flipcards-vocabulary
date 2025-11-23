package com.ezla.vocabulary.data.dao

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.ezla.vocabulary.data.entity.Level
import com.ezla.vocabulary.data.entity.ProgressEntity
import com.ezla.vocabulary.data.entity.ReviewStatus
import com.ezla.vocabulary.data.entity.Topic
import kotlinx.coroutines.flow.Flow

@Dao
interface ProgressDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: ProgressEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(entities: List<ProgressEntity>)

    @Update
    suspend fun update(entity: ProgressEntity)

    @Query("SELECT * FROM progresses WHERE id = :id LIMIT 1")
    suspend fun findById(id: String): ProgressEntity?

    @Query("SELECT * FROM progresses")
    suspend fun findAll(): List<ProgressEntity>


    @Query(
        """
        SELECT * FROM progresses 
        WHERE course_id = :courseId 
          AND status = :status
        ORDER BY last_review ASC
        """
    )
    suspend fun findByCurriculumAndStatus(
        courseId: String,
        status: String
    ): List<ProgressEntity>

    @Query(
        """
        SELECT p.* 
        FROM progresses p
        WHERE p.course_id = :courseId 
          AND p.status = :status
        ORDER BY p.last_review ASC
        LIMIT :limit
        """
    )
    suspend fun findByCurriculumAndStatusLimited(
        courseId: String,
        status: String,
        limit: Int
    ): List<ProgressEntity>

    @Query(
        """
        SELECT COUNT(*) 
        FROM progresses 
        WHERE course_id = :courseId AND status = :status
        """
    )
    suspend fun countByCurriculumAndStatus(
        courseId: String,
        status: String
    ): Int

    @Query(
        """
        SELECT * FROM progresses
        WHERE course_id = :courseId
          AND status = :status
          AND next_review IS NOT NULL
          AND next_review <= :now
        ORDER BY next_review ASC, last_review ASC
        """
    )
    suspend fun findDueReviews(
        courseId: String,
        status: String,
        now: Long
    ): List<ProgressEntity>

    @Query(
        """
        SELECT
            p.id AS progress_id,
            p.lexeme_code AS lexeme_code,
            p.status AS status,
            p.last_review AS last_review,
            p.language_code AS progress_language_code,
            d.level AS level,
            d.lexeme AS lexeme,
            d.topic AS topic,
            d.definition AS course_definition,
            d.example AS course_example,
            d.synonyms AS course_synonyms,
            s.lexeme AS settings_lexeme,
            s.definition AS settings_definition,
            s.example AS settings_example,
            lang.flag AS language_flag,
            lang.name AS language_name
        FROM progresses p
        INNER JOIN dictionary d
            ON d.lexeme_code = p.lexeme_code
           AND d.language_code = p.language_code
        LEFT JOIN dictionary s
            ON s.lexeme_code = p.lexeme_code
           AND s.language_code = :settingsLanguage
        LEFT JOIN languages lang
            ON lang.code = p.language_code
        WHERE p.status = :status
        ORDER BY p.language_code ASC, d.level ASC, d.lexeme COLLATE NOCASE ASC
        LIMIT :limit OFFSET :offset
        """
    )
    suspend fun loadWordBank(
        status: String,
        settingsLanguage: String,
        limit: Int,
        offset: Int
    ): List<WordBankRow>

    @Query(
        """
        SELECT
            date(status_updated_at / 1000, 'unixepoch') AS day,
            status AS status,
            COUNT(*) AS total
        FROM progresses
        WHERE status_updated_at >= :since
          AND status IN (:statuses)
        GROUP BY day, status
        ORDER BY day ASC
        """
    )
    fun observeStatusHistory(
        since: Long,
        statuses: List<String>
    ): Flow<List<ProgressStatusHistoryRow>>

    @Query(
        """
        UPDATE progresses 
        SET status = :status,
            last_review = strftime('%s','now') * 1000,
            status_updated_at = CASE
                WHEN (status = 'LEARN' AND :status != 'LEARN')
                  OR (status = 'REVIEW' AND :status = 'KNOW')
                THEN strftime('%s','now') * 1000
                ELSE status_updated_at
            END
        WHERE id = :progressId
        """
    )
    suspend fun updateStatus(progressId: String, status: String)

    @Query(
        """
        SELECT * FROM progresses 
        WHERE course_id = :courseId 
          AND status = :status
        """
    )
    fun observeByCurriculumAndStatus(
        courseId: String,
        status: String = ReviewStatus.LEARN.name
    ): Flow<List<ProgressEntity>>

    @Transaction
    suspend fun replaceStatus(progressId: String, status: String) {
        updateStatus(progressId, status)
    }
}

data class WordBankRow(
    @ColumnInfo(name = "progress_id")
    val progressId: String,
    @ColumnInfo(name = "lexeme_code")
    val lexemeCode: String,
    @ColumnInfo(name = "progress_language_code")
    val progressLanguageCode: String,
    @ColumnInfo(name = "status")
    val status: ReviewStatus,
    @ColumnInfo(name = "last_review")
    val lastReview: Long,
    @ColumnInfo(name = "level")
    val level: Level,
    @ColumnInfo(name = "lexeme")
    val lexeme: String,
    @ColumnInfo(name = "topic")
    val topic: Topic,
    @ColumnInfo(name = "settings_lexeme")
    val settingsLexeme: String? = null,
    @ColumnInfo(name = "course_definition")
    val courseDefinition: String? = null,
    @ColumnInfo(name = "course_example")
    val courseExample: String? = null,
    @ColumnInfo(name = "course_synonyms")
    val courseSynonyms: String? = null,
    @ColumnInfo(name = "settings_definition")
    val settingsDefinition: String? = null,
    @ColumnInfo(name = "settings_example")
    val settingsExample: String? = null,
    @ColumnInfo(name = "language_flag")
    val languageFlag: String? = null,
    @ColumnInfo(name = "language_name")
    val languageName: String? = null,
)

data class ProgressStatusHistoryRow(
    @ColumnInfo(name = "day")
    val day: String,
    @ColumnInfo(name = "status")
    val status: String,
    @ColumnInfo(name = "total")
    val total: Int,
)
