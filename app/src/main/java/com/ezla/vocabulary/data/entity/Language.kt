package com.ezla.vocabulary.data.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.Locale

private const val FLAG_UNICODE_OFFSET = 0x1F1E6
private const val ASCII_UPPERCASE_OFFSET = 'A'.code

@Entity(tableName = "languages")
data class LanguageEntity(

    @PrimaryKey
    @ColumnInfo(name = "code")
    val code: String,

    @ColumnInfo(name = "name")
    val name: String,

    @ColumnInfo(name = "flag")
    val flag: String,

    @ColumnInfo(name = "active")
    val active: Boolean = false,

    @ColumnInfo(name = "downloaded")
    val downloaded: Boolean = false,

    @ColumnInfo(name = "version")
    val version: Int = 1,
) {
    fun toFlagEmoji(): String {
        val upper = flag.uppercase(Locale.ROOT)
        val flag = if (upper.length != 2) {
            "US"
        } else if (upper.any { it !in 'A'..'Z' })
            "US"
        else {
            upper
        }

        val firstCodePoint = FLAG_UNICODE_OFFSET + (flag[0].code - ASCII_UPPERCASE_OFFSET)
        val secondCodePoint = FLAG_UNICODE_OFFSET + (flag[1].code - ASCII_UPPERCASE_OFFSET)

        return String(Character.toChars(firstCodePoint)) + String(Character.toChars(secondCodePoint))
    }
}