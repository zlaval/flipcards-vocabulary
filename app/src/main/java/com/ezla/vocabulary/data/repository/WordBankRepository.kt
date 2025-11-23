package com.ezla.vocabulary.data.repository

import com.ezla.vocabulary.data.dao.ProgressDao
import com.ezla.vocabulary.data.dao.SettingsDao
import com.ezla.vocabulary.data.dao.WordBankRow
import com.ezla.vocabulary.data.entity.Level
import com.ezla.vocabulary.data.entity.ReviewStatus
import com.ezla.vocabulary.data.entity.Topic
import com.ezla.vocabulary.data.entity.nextReview
import com.ezla.vocabulary.data.entity.resolveStatusTimestamp
import jakarta.inject.Inject
import jakarta.inject.Singleton
import java.time.Instant

data class WordBankEntry(
    val progressId: String,
    val lexemeCode: String,
    val lexeme: String,
    val settingsLexeme: String?,
    val courseDefinition: String?,
    val courseExample: String?,
    val courseSynonyms: String?,
    val settingsDefinition: String?,
    val settingsExample: String?,
    val languageCode: String,
    val languageFlag: String?,
    val languageName: String?,
    val level: Level,
    val status: ReviewStatus,
    val lastReview: Long,
    val topic: Topic
)

interface WordBankRepository {
    suspend fun load(
        status: ReviewStatus,
        limit: Int,
        offset: Int
    ): List<WordBankEntry>

    suspend fun rescheduleToReview(progressId: String)
}

@Singleton
class DefaultWordBankRepository @Inject constructor(
    private val progressDao: ProgressDao,
    private val settingsDao: SettingsDao,
) : WordBankRepository {

    override suspend fun load(
        status: ReviewStatus,
        limit: Int,
        offset: Int
    ): List<WordBankEntry> {
        val settingsLanguage = settingsDao.getLanguageCode()
        val rows = progressDao.loadWordBank(
            status = status.name,
            settingsLanguage = settingsLanguage,
            limit = limit,
            offset = offset
        )
        return rows.map(WordBankRow::toEntry)
    }

    override suspend fun rescheduleToReview(progressId: String) {
        val current = progressDao.findById(progressId) ?: return
        val now = Instant.now().toEpochMilli()
        val updatedStatusAt = current.resolveStatusTimestamp(ReviewStatus.REVIEW, now)
        val reset = current.copy(
            status = ReviewStatus.REVIEW,
            streak = 0,
            statusUpdatedAt = updatedStatusAt
        )
        val updated = reset.nextReview(isCorrect = false)
        progressDao.update(updated)
    }
}

private fun WordBankRow.toEntry(): WordBankEntry {
    return WordBankEntry(
        progressId = progressId,
        lexeme = lexeme,
        settingsLexeme = settingsLexeme,
        courseDefinition = courseDefinition,
        courseExample = courseExample,
        courseSynonyms = courseSynonyms,
        settingsDefinition = settingsDefinition,
        settingsExample = settingsExample,
        languageCode = progressLanguageCode,
        languageFlag = languageFlag,
        languageName = languageName,
        level = level,
        status = status,
        lastReview = lastReview,
        lexemeCode = lexemeCode,
        topic = topic,
    )
}
