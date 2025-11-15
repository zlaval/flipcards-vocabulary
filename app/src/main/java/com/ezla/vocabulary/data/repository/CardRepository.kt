package com.ezla.vocabulary.data.repository

import androidx.room.withTransaction
import com.ezla.vocabulary.core.sortedByChapterOrder
import com.ezla.vocabulary.data.AppDatabase
import com.ezla.vocabulary.data.dao.CourseDao
import com.ezla.vocabulary.data.dao.DictionaryDao
import com.ezla.vocabulary.data.dao.ProgressDao
import com.ezla.vocabulary.data.domain.CardDTO
import com.ezla.vocabulary.data.entity.CourseEntity
import com.ezla.vocabulary.data.entity.DictionaryEntity
import com.ezla.vocabulary.data.entity.ProgressEntity
import com.ezla.vocabulary.data.entity.ReviewStatus
import com.ezla.vocabulary.data.entity.Topic
import com.ezla.vocabulary.data.entity.nextReview
import com.ezla.vocabulary.data.entity.resolveStatusTimestamp
import jakarta.inject.Inject
import jakarta.inject.Singleton
import java.time.Instant

data class DeckSummary(
    val remaining: Int = 0,
    val review: Int = 0,
    val know: Int = 0,
)

data class DeckLoadResult(
    val cards: List<CardDTO>,
    val summary: DeckSummary,
    val courseId: String,
)

interface CardRepository {
    suspend fun refreshDeck(): DeckLoadResult
    suspend fun markProgress(progressId: String, status: ReviewStatus): DeckLoadResult
    suspend fun loadMemorized(courseId: String? = null): List<CardDTO>
}

@Singleton
class DefaultCardRepository @Inject constructor(
    private val database: AppDatabase,
    private val courseDao: CourseDao,
    private val progressDao: ProgressDao,
    private val dictionaryDao: DictionaryDao,
) : CardRepository {

    override suspend fun refreshDeck(): DeckLoadResult {
        val course = courseDao.findActive()
            ?: return DeckLoadResult(emptyList(), DeckSummary(), "")
        return database.withTransaction {
            val deck = loadDeck(course, fillLearnDeck = true)
            val cards = toCards(deck)
            val summary = buildSummary(course)
            DeckLoadResult(cards, summary, course.id)
        }
    }

    override suspend fun markProgress(progressId: String, status: ReviewStatus): DeckLoadResult {
        val progress = progressDao.findById(progressId) ?: return refreshDeck()
        val course = courseDao.findById(progress.courseId)
            ?: return DeckLoadResult(emptyList(), DeckSummary(), "")
        return database.withTransaction {
            val originalStatus = progress.status
            val updated = when {
                originalStatus == ReviewStatus.REVIEW || status == ReviewStatus.REVIEW -> {
                    progress.nextReview(true)
                }

                else -> {
                    val now = Instant.now().toEpochMilli()
                    val updatedStatusAt = progress.resolveStatusTimestamp(status, now)
                    progress.copy(
                        status = status,
                        lastReview = now,
                        nextReview = null,
                        statusUpdatedAt = updatedStatusAt
                    )
                }
            }
            progressDao.update(updated)
            val deck = loadDeck(course, fillLearnDeck = originalStatus != ReviewStatus.REVIEW)
            val cards = toCards(deck)
            val summary = buildSummary(course)
            DeckLoadResult(cards, summary, course.id)
        }
    }


    override suspend fun loadMemorized(courseId: String?): List<CardDTO> {
        val course = when {
            courseId.isNullOrBlank() -> courseDao.findActive()
            else -> courseDao.findById(courseId)
        } ?: return emptyList()

        return database.withTransaction {
            val progresses = progressDao.findByCurriculumAndStatus(
                course.id,
                ReviewStatus.REVIEW.name
            )
            toCards(progresses)
        }
    }

    private suspend fun loadDeck(
        course: CourseEntity,
        fillLearnDeck: Boolean
    ): List<ProgressEntity> {
        val now = Instant.now().toEpochMilli()
        val dueReviews = progressDao.findDueReviews(
            courseId = course.id,
            status = ReviewStatus.REVIEW.name,
            now = now
        )

        val learnDeck = loadLearnDeck(course, fillLearnDeck)
        if (dueReviews.isEmpty()) return learnDeck
        val combined = mutableListOf<ProgressEntity>()
        combined.addAll(dueReviews)
        val reviewIds = dueReviews.mapTo(mutableSetOf()) { it.id }
        learnDeck.forEach { progress ->
            if (reviewIds.add(progress.id)) {
                combined.add(progress)
            }
        }
        return combined
    }

    private suspend fun loadLearnDeck(
        course: CourseEntity,
        fillMissing: Boolean
    ): List<ProgressEntity> {
        val current = progressDao.findByCurriculumAndStatus(
            course.id,
            ReviewStatus.LEARN.name
        )
        val needed = (course.deckSize - current.size).coerceAtLeast(0)
        if (fillMissing && needed > 0) {
            val filters = resolveFilters(course)
            if (filters != null) {
                val newLexemes = dictionaryDao.pickNextLexemes(
                    level = course.level,
                    limit = needed,
                    topics = filters.topics,
                    chapters = filters.chapters,
                )
                if (newLexemes.isNotEmpty()) {
                    val newProgresses = newLexemes.map { lexeme ->
                        ProgressEntity(
                            courseId = course.id,
                            lexemeCode = lexeme.lexemeCode,
                            status = ReviewStatus.LEARN,
                        )
                    }
                    progressDao.insertAll(newProgresses)
                }
            }
        }
        return progressDao.findByCurriculumAndStatus(
            course.id,
            ReviewStatus.LEARN.name
        )
    }

    private suspend fun toCards(
        progresses: List<ProgressEntity>,
    ): List<CardDTO> {
        if (progresses.isEmpty()) {
            return emptyList()
        }

        val lexemeIds = progresses.map { it.lexemeCode }
        val dictionary = dictionaryDao.findByIds(lexemeIds).associateBy { it.lexemeCode }
        return progresses.mapNotNull { progress ->
            val entry = dictionary[progress.lexemeCode] ?: return@mapNotNull null
            entry.toCardDTO(progress)
        }
    }

    private fun DictionaryEntity.toCardDTO(progress: ProgressEntity): CardDTO {
        return CardDTO(
            progress = progress,
            word = this
        )
    }

    private suspend fun buildSummary(course: CourseEntity): DeckSummary {

        val filters = resolveFilters(course)
        val remaining = if (filters == null) {
            0
        } else {
            dictionaryDao.countRemaining(
                level = course.level,
                topics = filters.topics,
                chapters = filters.chapters
            )
        }
        val review = progressDao.countByCurriculumAndStatus(
            course.id,
            ReviewStatus.REVIEW.name
        )
        val know = progressDao.countByCurriculumAndStatus(
            course.id,
            ReviewStatus.KNOW.name
        )
        return DeckSummary(
            remaining = remaining,
            review = review,
            know = know
        )
    }

    private suspend fun resolveFilters(course: CourseEntity): CourseFilters? {
        val topicFilters = course.topics().ifEmpty { Topic.entries.map { it.name } }
        if (topicFilters.isEmpty()) {
            return null
        }
        val chapterFilters = course.chapters().ifEmpty {
            dictionaryDao.loadDistinctChaptersByLevel(course.level)
        }.sortedByChapterOrder()
        if (chapterFilters.isEmpty()) {
            return null
        }
        return CourseFilters(
            topics = topicFilters,
            chapters = chapterFilters
        )
    }

    private data class CourseFilters(
        val topics: List<String>,
        val chapters: List<String>,
    )

}
