package com.ezla.vocabulary.data.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.ezla.vocabulary.data.IdProvider
import java.time.Instant

@Entity(
    tableName = "courses",
    indices = [
        Index(
            value = ["language_code", "level", "custom_name"],
            unique = true,
            name = "index_courses_language_code_level"
        )
    ],
    foreignKeys = [
        ForeignKey(
            entity = LanguageEntity::class,
            parentColumns = ["code"],
            childColumns = ["language_code"],
            onDelete = ForeignKey.RESTRICT
        ),
    ]
)
data class CourseEntity(
    @PrimaryKey
    val id: String = IdProvider.newId(),

    @ColumnInfo(name = "language_code")
    val languageCode: String = "en",

    @ColumnInfo(name = "level")
    val level: Level,

    @ColumnInfo(name = "custom_name")
    val customName: String? = null,

    @ColumnInfo(name = "topics")
    val topics: String,

    @ColumnInfo(name = "deck_size")
    val deckSize: Int = 10,

    @ColumnInfo(name = "order")
    val order: Order = Order.Alphabetical,

    @ColumnInfo(name = "frequency_tier")
    var frequencyTier: FrequencyTier = FrequencyTier.ALL,

    @ColumnInfo(name = "active_topic")
    val activeTopic: Topic,

    @ColumnInfo(name = "active")
    val active: Boolean = true,

    @ColumnInfo(name = "started_at")
    val startedAt: Long = Instant.now().toEpochMilli()
) {

    fun topics(): List<String> = parseSqlList(topics)
}

enum class Order {
    Frequency, Alphabetical, Topic
}

enum class FrequencyTier {
    CORE, COMMON, RARE, ALL
}


fun parseSqlList(raw: String): List<String> {
    if (raw.isBlank()) return emptyList()
    return raw.split(",")
        .map { it.trim() }
        .map { it.removeSurrounding("'") }
        .map { it.replace("''", "'") }
        .filter { it.isNotBlank() }
}

fun Collection<String>.toSqlListLiteral(): String {
    if (isEmpty()) return ""
    return this
        .filter { it.isNotBlank() }
        .joinToString(",") { value ->
            val escaped = value.replace("'", "''")
            "'$escaped'"
        }
}
