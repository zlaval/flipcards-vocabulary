package com.ezla.vocabulary.data.repository

import com.ezla.vocabulary.data.dao.ProgressDao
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
    val lexemeId: String,
    val lexeme: String,
    val level: Level,
    val status: ReviewStatus,
    val lastReview: Long,
    val translation: String,
    val chapter: String,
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
) : WordBankRepository {

    override suspend fun load(
        status: ReviewStatus,
        limit: Int,
        offset: Int
    ): List<WordBankEntry> {
        val rows = progressDao.loadWordBank(
            status = status.name,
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
        level = level,
        status = status,
        lastReview = lastReview,
        lexemeId = lexemeId,
        translation = translation,
        chapter = chapter,
        topic = topic,
    )
}
