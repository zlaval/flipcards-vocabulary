package com.ezla.vocabulary.data.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.ezla.vocabulary.data.IdProvider
import java.time.Instant
import java.time.temporal.ChronoUnit
import kotlin.random.Random

@Entity(
    tableName = "progresses",
    indices = [
        Index(
            value = ["lexeme_code", "status"],
            unique = true,
            name = "index_progresses_lexeme_code_status"
        ),
        Index(value = ["status", "next_review"], name = "index_progresses_status_next_review"),
        Index(value = ["status_updated_at"], name = "index_progresses_status_updated_at"),
    ],
    foreignKeys = [
        ForeignKey(
            entity = DictionaryEntity::class,
            parentColumns = ["lexeme_code", "language_code"],
            childColumns = ["lexeme_code", "language_code"],
            onDelete = ForeignKey.RESTRICT
        ),
        ForeignKey(
            entity = CourseEntity::class,
            parentColumns = ["id"],
            childColumns = ["course_id"],
            onDelete = ForeignKey.CASCADE
        ),
    ]
)
data class ProgressEntity(
    @PrimaryKey
    val id: String = IdProvider.newId(),

    @ColumnInfo(name = "course_id")
    val courseId: String,

    @ColumnInfo(name = "lexeme_code")
    val lexemeCode: String,

    @ColumnInfo(name = "language_code")
    val languageCode: String,

    @ColumnInfo(name = "status")
    val status: ReviewStatus,

    @ColumnInfo(name = "last_review")
    val lastReview: Long = Instant.now().toEpochMilli(),

    @ColumnInfo(name = "interval")
    var interval: Int = 1,

    @ColumnInfo(name = "streak")
    val streak: Int = 0,

    @ColumnInfo(name = "next_review")
    val nextReview: Long? = null,

    @ColumnInfo(name = "status_updated_at")
    val statusUpdatedAt: Long? = null,
)

enum class ReviewStatus {
    LEARN, REVIEW, KNOW
}

const val MAX_REVIEW_COUNT = 5

fun ProgressEntity.resolveStatusTimestamp(
    newStatus: ReviewStatus,
    nowMillis: Long
): Long? {
    val learnToOther = status == ReviewStatus.LEARN && newStatus != ReviewStatus.LEARN
    val reviewToKnow = status == ReviewStatus.REVIEW && newStatus == ReviewStatus.KNOW
    return if (learnToOther || reviewToKnow) {
        nowMillis
    } else {
        statusUpdatedAt
    }
}

fun ProgressEntity.nextReview(isCorrect: Boolean): ProgressEntity {
    if (streak >= MAX_REVIEW_COUNT) return this
    if (status == ReviewStatus.KNOW) return this
    val now = Instant.now()
    val nowMillis = now.toEpochMilli()
    val newStreak: Int
    val newInterval: Int
    val newNextReview: Long?

    if (isCorrect) {
        newStreak = streak + 1
        newInterval = when (newStreak) {
            1 -> Random.nextInt(1, 3)
            2 -> Random.nextInt(2, 4)
            3 -> Random.nextInt(3, 6)
            4 -> Random.nextInt(5, 8)
            5 -> Random.nextInt(7, 9)
            else -> (interval.toDouble() * 1.3).toInt()
        }

        newNextReview = if (newStreak >= MAX_REVIEW_COUNT) {
            null
        } else {
            now.plus(newInterval.toLong(), ChronoUnit.DAYS).toEpochMilli()
        }
    } else {
        newStreak = 0
        newInterval = 1
        newNextReview = now.plus(newInterval.toLong(), ChronoUnit.DAYS).toEpochMilli()
    }

    val newStatus = if (newNextReview == null) {
        ReviewStatus.KNOW
    } else {
        ReviewStatus.REVIEW
    }
    val updatedStatusAt = resolveStatusTimestamp(newStatus, nowMillis)

    return this.copy(
        streak = newStreak,
        interval = newInterval,
        nextReview = newNextReview,
        lastReview = nowMillis,
        status = newStatus,
        statusUpdatedAt = updatedStatusAt
    )
}
