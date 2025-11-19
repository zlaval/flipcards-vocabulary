package com.ezla.vocabulary.data.repository

import androidx.room.withTransaction
import com.ezla.vocabulary.data.AppDatabase
import com.ezla.vocabulary.data.dao.CourseDao
import com.ezla.vocabulary.data.dao.DictionaryDao
import com.ezla.vocabulary.data.dao.ProgressDao
import com.ezla.vocabulary.data.dao.SettingsDao
import com.ezla.vocabulary.data.domain.CardDTO
import com.ezla.vocabulary.data.entity.CourseEntity
import com.ezla.vocabulary.data.entity.DictionaryEntity
import com.ezla.vocabulary.data.entity.FrequencyTier
import com.ezla.vocabulary.data.entity.Level
import com.ezla.vocabulary.data.entity.Order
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
    val level: Level?,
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
    private val settingsDao: SettingsDao,
) : CardRepository {

    override suspend fun refreshDeck(): DeckLoadResult {
        val course = courseDao.findActive()
            ?: return DeckLoadResult(emptyList(), DeckSummary(), "", null)
        return database.withTransaction {
            val deck = loadDeck(course, fillLearnDeck = true)
            val settingsLanguage = resolveSettingsLanguage()
            val cards = toCards(deck, course.languageCode, settingsLanguage)
            val summary = buildSummary(course)
            DeckLoadResult(cards, summary, course.id, course.level)
        }
    }

    override suspend fun markProgress(progressId: String, status: ReviewStatus): DeckLoadResult {
        val progress = progressDao.findById(progressId) ?: return refreshDeck()
        val course = courseDao.findById(progress.courseId)
            ?: return DeckLoadResult(emptyList(), DeckSummary(), "", null)
        return database.withTransaction {
            val settingsLanguage = resolveSettingsLanguage()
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
            val cards = toCards(deck, course.languageCode, settingsLanguage)
            val summary = buildSummary(course)
            DeckLoadResult(cards, summary, course.id, course.level)
        }
    }


    override suspend fun loadMemorized(courseId: String?): List<CardDTO> {
        val course = when {
            courseId.isNullOrBlank() -> courseDao.findActive()
            else -> courseDao.findById(courseId)
        } ?: return emptyList()

        return database.withTransaction {
            val settingsLanguage = resolveSettingsLanguage()
            val progresses = progressDao.findByCurriculumAndStatus(
                course.id,
                ReviewStatus.REVIEW.name
            )
            toCards(progresses, course.languageCode, settingsLanguage)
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
                val newLexemes = pickLexemes(filters, course.order, needed)
                if (newLexemes.isNotEmpty()) {
                    val baseTimestamp = Instant.now().toEpochMilli()
                    val newProgresses = newLexemes.mapIndexed { index, lexeme ->
                        ProgressEntity(
                            courseId = course.id,
                            lexemeCode = lexeme.lexemeCode,
                            status = ReviewStatus.LEARN,
                            languageCode = course.languageCode,
                            lastReview = baseTimestamp + index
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
        courseLanguage: String,
        settingsLanguage: String?
    ): List<CardDTO> {
        if (progresses.isEmpty()) {
            return emptyList()
        }

        val lexemeIds = progresses.map { it.lexemeCode }
        if (lexemeIds.isEmpty()) return emptyList()

        val languageCodes = mutableSetOf<String>()
        languageCodes.add(courseLanguage)
        progresses.forEach { languageCodes.add(it.languageCode) }
        settingsLanguage?.takeIf { it.isNotBlank() }?.let { languageCodes.add(it) }
        if (languageCodes.isEmpty()) return emptyList()

        val dictionaryByLexeme = dictionaryDao
            .findByLexemeCodesAndLanguages(lexemeIds, languageCodes.toList())
            .groupBy { it.lexemeCode }

        return progresses.mapNotNull { progress ->
            val entries = dictionaryByLexeme[progress.lexemeCode] ?: return@mapNotNull null
            val backWord = entries.firstOrNull { it.languageCode == courseLanguage }
                ?: entries.firstOrNull { it.languageCode == progress.languageCode }
                ?: return@mapNotNull null
            val frontWord = settingsLanguage?.let { lang ->
                entries.firstOrNull { it.languageCode == lang }
            } ?: backWord
            CardDTO(
                progress = progress,
                frontWord = frontWord,
                backWord = backWord
            )
        }
    }

    private suspend fun buildSummary(course: CourseEntity): DeckSummary {

        val filters = resolveFilters(course)
        val remaining = if (filters == null) {
            0
        } else {
            dictionaryDao.countRemaining(
                level = filters.level,
                languageCode = filters.languageCode,
                topics = filters.topicsForQuery,
                minFrequency = filters.minFrequency,
                maxFrequency = filters.maxFrequency,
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
        val orderedTopicsRaw = course.topics().ifEmpty { Topic.entries.map { it.name } }
        val orderedTopics = orderedTopicsRaw.filter { it.isNotBlank() }
        val resolvedOrderedTopics = orderedTopics.ifEmpty { Topic.entries.map { it.name } }
        if (resolvedOrderedTopics.isEmpty()) {
            return null
        }
        val bounds = resolveFrequencyBounds(course.level, course.frequencyTier)
        val topicsForQuery = resolvedOrderedTopics.distinct()
        if (topicsForQuery.isEmpty()) {
            return null
        }
        return CourseFilters(
            level = course.level,
            languageCode = course.languageCode,
            orderedTopics = resolvedOrderedTopics,
            topicsForQuery = topicsForQuery,
            minFrequency = bounds?.min,
            maxFrequency = bounds?.max
        )
    }

    private suspend fun pickLexemes(
        filters: CourseFilters,
        order: Order,
        limit: Int
    ): List<DictionaryEntity> {
        if (limit <= 0) return emptyList()
        if (filters.topicsForQuery.isEmpty()) return emptyList()
        return when (order) {
            Order.Alphabetical -> dictionaryDao.pickNextLexemesAlphabetical(
                level = filters.level,
                languageCode = filters.languageCode,
                topics = filters.topicsForQuery,
                minFrequency = filters.minFrequency,
                maxFrequency = filters.maxFrequency,
                limit = limit
            )

            Order.Frequency -> dictionaryDao.pickNextLexemesByFrequency(
                level = filters.level,
                languageCode = filters.languageCode,
                topics = filters.topicsForQuery,
                minFrequency = filters.minFrequency,
                maxFrequency = filters.maxFrequency,
                limit = limit
            )

            Order.Topic -> pickLexemesByTopicSequence(filters, limit)
        }
    }

    private suspend fun pickLexemesByTopicSequence(
        filters: CourseFilters,
        limit: Int
    ): List<DictionaryEntity> {
        if (limit <= 0) return emptyList()
        val collected = mutableListOf<DictionaryEntity>()
        for (topic in filters.orderedTopics) {
            if (collected.size >= limit) break
            val remaining = limit - collected.size
            val chunk = dictionaryDao.pickNextLexemesAlphabetical(
                level = filters.level,
                languageCode = filters.languageCode,
                topics = listOf(topic),
                minFrequency = filters.minFrequency,
                maxFrequency = filters.maxFrequency,
                limit = remaining
            )
            collected.addAll(chunk)
        }
        return collected
    }

    private suspend fun resolveSettingsLanguage(): String? {
        return settingsDao.getLanguageCode()?.takeIf { it.isNotBlank() }
    }

    private fun resolveFrequencyBounds(level: Level, tier: FrequencyTier): FrequencyBounds? {
        if (tier == FrequencyTier.ALL) return null
        return when (level) {
            Level.A1 -> when (tier) {
                FrequencyTier.CORE -> FrequencyBounds(min = 9, max = null)
                FrequencyTier.COMMON -> FrequencyBounds(min = 8, max = 8)
                FrequencyTier.RARE -> FrequencyBounds(min = null, max = 7)
                FrequencyTier.ALL -> null
            }

            Level.A2 -> when (tier) {
                FrequencyTier.CORE -> FrequencyBounds(min = 7, max = null)
                FrequencyTier.COMMON -> FrequencyBounds(min = 5, max = 6)
                FrequencyTier.RARE -> FrequencyBounds(min = null, max = 4)
                FrequencyTier.ALL -> null
            }

            Level.B1 -> when (tier) {
                FrequencyTier.CORE -> FrequencyBounds(min = 6, max = null)
                FrequencyTier.COMMON -> FrequencyBounds(min = 4, max = 5)
                FrequencyTier.RARE -> FrequencyBounds(min = null, max = 3)
                FrequencyTier.ALL -> null
            }

            Level.B2 -> when (tier) {
                FrequencyTier.CORE -> FrequencyBounds(min = 5, max = null)
                FrequencyTier.COMMON -> FrequencyBounds(min = 3, max = 4)
                FrequencyTier.RARE -> FrequencyBounds(min = null, max = 2)
                FrequencyTier.ALL -> null
            }

            Level.C1, Level.C2 -> when (tier) {
                FrequencyTier.CORE -> FrequencyBounds(min = 3, max = null)
                FrequencyTier.COMMON -> FrequencyBounds(min = 2, max = 2)
                FrequencyTier.RARE -> FrequencyBounds(min = null, max = 1)
                FrequencyTier.ALL -> null
            }
        }
    }

    private data class CourseFilters(
        val level: Level,
        val languageCode: String,
        val orderedTopics: List<String>,
        val topicsForQuery: List<String>,
        val minFrequency: Int?,
        val maxFrequency: Int?,
    )

    private data class FrequencyBounds(
        val min: Int?,
        val max: Int?,
    )
}
