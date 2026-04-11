package com.ezla.vocabulary.data.repository

import com.ezla.vocabulary.core.sortedByChapterOrder
import com.ezla.vocabulary.data.dao.CourseDao
import com.ezla.vocabulary.data.dao.DictionaryDao
import com.ezla.vocabulary.data.dao.LanguageDao
import com.ezla.vocabulary.data.dao.ProgressDao
import com.ezla.vocabulary.data.dao.ProgressStatusHistoryRow
import com.ezla.vocabulary.data.dao.SettingsDao
import com.ezla.vocabulary.data.entity.CourseEntity
import com.ezla.vocabulary.data.IdProvider
import com.ezla.vocabulary.data.entity.DictionaryEntity
import com.ezla.vocabulary.data.entity.toSqlListLiteral
import com.ezla.vocabulary.data.entity.FrequencyTier
import com.ezla.vocabulary.data.entity.LanguageEntity
import com.ezla.vocabulary.data.entity.Level
import com.ezla.vocabulary.data.entity.Order
import com.ezla.vocabulary.data.entity.ReviewStatus
import com.ezla.vocabulary.data.entity.SettingsEntity
import com.ezla.vocabulary.data.entity.Topic
import jakarta.inject.Inject
import jakarta.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale


data class DailyStatusCount(
    val date: LocalDate,
    val status: ReviewStatus,
    val count: Int,
)

interface HomeRepository {
    suspend fun findActiveCourse(): CourseEntity?
    fun observeCourses(): Flow<List<CourseEntity>>
    fun observeLanguages(): Flow<List<LanguageEntity>>
    fun observeAvailableLanguages(): Flow<List<LanguageEntity>>
    fun observeSettingsLanguage(): Flow<LanguageEntity?>
    fun observeCourseLanguage(courseId: String?): Flow<LanguageEntity?>
    fun observeDailyStatusCounts(days: Int): Flow<List<DailyStatusCount>>
    suspend fun updateSettingsLanguage(languageCode: String)
    suspend fun saveCourse(
        languageCode: String,
        level: Level,
        deckSize: Int,
        topics: String,
        order: Order,
        frequencyTier: FrequencyTier,
        activeTopic: Topic,
    )

    suspend fun activateCourse(id: String)
    suspend fun updateActiveCourse(
        deckSize: Int,
        topics: String,
        order: Order,
        frequencyTier: FrequencyTier,
    )

    suspend fun importCustomDictionary(lines: List<String>, collectionName: String)

    suspend fun deleteCourse(courseId: String)
}

@Singleton
class DefaultHomeRepository @Inject constructor(
    private val courseDao: CourseDao,
    private val progressDao: ProgressDao,
    private val dictionaryDao: DictionaryDao,
    private val languageDao: LanguageDao,
    private val settingsDao: SettingsDao,
) : HomeRepository {


    override suspend fun findActiveCourse(): CourseEntity? {
        return courseDao.findActive()
    }

    override fun observeCourses(): Flow<List<CourseEntity>> {
        return courseDao.observeAll()
    }

    override fun observeLanguages(): Flow<List<LanguageEntity>> {
        return languageDao.observeAll()
    }

    override fun observeAvailableLanguages(): Flow<List<LanguageEntity>> {
        return combine(
            languageDao.observeActive(),
            settingsDao.observeSettings()
        ) { languages, settings ->
            val settingsCode = settings?.language?.lowercase(Locale.ROOT)
            languages.filter { language ->
                val code = language.code.lowercase(Locale.ROOT)
                code != settingsCode
            }
        }
    }

    override fun observeSettingsLanguage(): Flow<LanguageEntity?> {
        return combine(
            settingsDao.observeSettings(),
            languageDao.observeAll()
        ) { settings, languages ->
            val code = settings?.language?.lowercase(Locale.ROOT)
            languages.firstOrNull { entry ->
                entry.code.lowercase(Locale.ROOT) == code
            }
        }
    }

    override fun observeCourseLanguage(courseId: String?): Flow<LanguageEntity?> {
        return combine(
            courseDao.observeAll(),
            languageDao.observeAll()
        ) { courses, languages ->
            val targetCourse = when {
                courseId.isNullOrBlank() -> courses.firstOrNull { it.active }
                else -> courses.firstOrNull { it.id == courseId }
            } ?: return@combine null
            val code = targetCourse.languageCode.lowercase(Locale.ROOT)
            languages.firstOrNull { entry ->
                entry.code.lowercase(Locale.ROOT) == code
            }
        }
    }

    override fun observeDailyStatusCounts(days: Int): Flow<List<DailyStatusCount>> {
        val historyDays = days.coerceAtLeast(1)
        val zoneId = ZoneId.systemDefault()
        val startDate = LocalDate.now(zoneId).minusDays((historyDays - 1).toLong())
        val since = startDate.atStartOfDay(zoneId).toInstant().toEpochMilli()
        val statuses = listOf(ReviewStatus.REVIEW, ReviewStatus.KNOW)
        return progressDao.observeStatusHistory(
            since = since,
            statuses = statuses.map(ReviewStatus::name)
        ).map { rows ->
            rows.mapNotNull(ProgressStatusHistoryRow::toDailyStatusCount)
        }
    }

    override suspend fun saveCourse(
        languageCode: String,
        level: Level,
        deckSize: Int,
        topics: String,
        order: Order,
        frequencyTier: FrequencyTier,
        activeTopic: Topic,
    ) {
        val target = CourseEntity(
            languageCode = languageCode,
            level = level,
            topics = topics,
            deckSize = deckSize,
            order = order,
            frequencyTier = frequencyTier,
            activeTopic = activeTopic,
            active = true
        )
        courseDao.replaceActive(target)
    }

    override suspend fun activateCourse(id: String) {
        val target = courseDao.findById(id) ?: return
        val updated = target.copy(active = true)
        courseDao.replaceActive(updated)
    }

    override suspend fun updateActiveCourse(
        deckSize: Int,
        topics: String,
        order: Order,
        frequencyTier: FrequencyTier,
    ) {
        val active = courseDao.findActive() ?: return
        val updated = active.copy(
            deckSize = deckSize,
            topics = topics,
            order = order,
            frequencyTier = frequencyTier,
        )
        courseDao.update(updated)
    }

    override suspend fun updateSettingsLanguage(languageCode: String) {
        val normalized = languageCode.lowercase(Locale.ROOT)
        val current = settingsDao.getSettings()
        if (current == null) {
            settingsDao.insert(SettingsEntity(language = normalized))
        } else {
            val updated = current.copy(language = normalized)
            settingsDao.update(updated)
        }
    }

    override suspend fun deleteCourse(courseId: String) {
        courseDao.deleteById(courseId)
        dictionaryDao.deleteByCustomCollectionId(courseId)
    }

    override suspend fun importCustomDictionary(lines: List<String>, collectionName: String) {
        val dataRows = lines.drop(1).filter { it.isNotBlank() }
        if (dataRows.isEmpty()) return

        val firstRowParts = dataRows.first().split(",").map { it.trim() }
        if (firstRowParts.size < 4) return

        val l1Code = firstRowParts[0]

        ensureLanguageActive(l1Code)

        var course = courseDao.findCustomCourse(Level.CUS, collectionName, l1Code)
        if (course == null) {
            course = CourseEntity(
                languageCode = l1Code,
                level = Level.CUS,
                customName = collectionName,
                topics = listOf(Topic.custom.name).toSqlListLiteral(),
                deckSize = 10,
                order = Order.Alphabetical,
                frequencyTier = FrequencyTier.ALL,
                activeTopic = Topic.custom,
                active = false
            )
            courseDao.insert(course)
        }

        dataRows.forEach { row ->
            val parts = row.split(",").map { it.trim() }
            if (parts.size >= 4) {
                val l1CodeRow = parts[0]
                val l2CodeRow = parts[1]
                val w1 = parts[2]
                val w2 = parts[3]

                ensureLanguageActive(l1CodeRow)
                ensureLanguageActive(l2CodeRow)

                val w1Exists = dictionaryDao.countByLanguageAndLexemeAndLevel(l1CodeRow, w1, Level.CUS, course.id) > 0
                val w2Exists = dictionaryDao.countByLanguageAndLexemeAndLevel(l2CodeRow, w2, Level.CUS, course.id) > 0

                if (!w1Exists && !w2Exists) {
                    val lexemeCode = IdProvider.newId()
                    val d1 = DictionaryEntity(
                        lexemeCode = lexemeCode,
                        languageCode = l1CodeRow,
                        lexeme = w1,
                        level = Level.CUS,
                        topic = Topic.custom,
                        customCollectionId = course.id,
                        frequency = 10
                    )
                    val d2 = DictionaryEntity(
                        lexemeCode = lexemeCode,
                        languageCode = l2CodeRow,
                        lexeme = w2,
                        level = Level.CUS,
                        topic = Topic.custom,
                        customCollectionId = course.id,
                        frequency = 10
                    )
                    dictionaryDao.insertAll(listOf(d1, d2))
                }
            }
        }
    }

    private suspend fun ensureLanguageActive(code: String) {
        val existing = languageDao.findByCode(code)
        if (existing == null) {
            val flag = code.uppercase(Locale.ROOT)
            val entity = LanguageEntity(
                code = code,
                name = code,
                flag = flag,
                active = true,
                downloaded = true
            )
            languageDao.insert(entity)
        } else if (!existing.active || !existing.downloaded) {
            val updated = existing.copy(active = true, downloaded = true)
            languageDao.update(updated)
        }
    }

}

private fun ProgressStatusHistoryRow.toDailyStatusCount(): DailyStatusCount? {
    val status = runCatching { ReviewStatus.valueOf(this.status) }.getOrNull() ?: return null
    val date = runCatching { LocalDate.parse(day) }.getOrNull() ?: return null
    return DailyStatusCount(
        date = date,
        status = status,
        count = total
    )
}
