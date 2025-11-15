package com.ezla.vocabulary.data.repository

import com.ezla.vocabulary.core.sortedByChapterOrder
import com.ezla.vocabulary.data.dao.CourseDao
import com.ezla.vocabulary.data.dao.DictionaryDao
import com.ezla.vocabulary.data.dao.ProgressDao
import com.ezla.vocabulary.data.dao.ProgressStatusHistoryRow
import com.ezla.vocabulary.data.entity.CourseEntity
import com.ezla.vocabulary.data.entity.DefaultCourseEntity
import com.ezla.vocabulary.data.entity.Level
import com.ezla.vocabulary.data.entity.ReviewStatus
import jakarta.inject.Inject
import jakarta.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.time.ZoneId


data class DailyStatusCount(
    val date: LocalDate,
    val status: ReviewStatus,
    val count: Int,
)

interface HomeRepository {
    suspend fun findActiveCourse(): CourseEntity?
    fun observeCourses(): Flow<List<CourseEntity>>
    fun observeDailyStatusCounts(days: Int): Flow<List<DailyStatusCount>>
    suspend fun saveCourse(
        level: Level,
        deckSize: Int,
        topics: String,
        chapters: String,
    )

    suspend fun activateCourse(id: String)
    suspend fun updateActiveCourse(
        deckSize: Int,
        topics: String,
        chapters: String
    )

    suspend fun loadAvailableChapters(): List<String>
}

@Singleton
class DefaultHomeRepository @Inject constructor(
    private val courseDao: CourseDao,
    private val progressDao: ProgressDao,
    private val dictionaryDao: DictionaryDao,
) : HomeRepository {


    override suspend fun findActiveCourse(): CourseEntity? {
        return courseDao.findActive()
    }

    override fun observeCourses(): Flow<List<CourseEntity>> {
        return courseDao.observeAll()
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
        level: Level,
        deckSize: Int,
        topics: String,
        chapters: String,
    ) {
        val course = courseDao.findByLevel(level) ?: DefaultCourseEntity
        val target = course.copy(
            level = level,
            deckSize = deckSize,
            topics = topics,
            chapters = chapters,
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
        chapters: String
    ) {
        val active = courseDao.findActive() ?: return
        val updated = active.copy(
            deckSize = deckSize,
            topics = topics,
            chapters = chapters,
        )
        courseDao.update(updated)
    }

    override suspend fun loadAvailableChapters(): List<String> {
        return dictionaryDao.loadDistinctChapters().sortedByChapterOrder()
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
