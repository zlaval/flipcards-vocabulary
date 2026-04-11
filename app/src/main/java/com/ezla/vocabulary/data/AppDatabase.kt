package com.ezla.vocabulary.data

import androidx.room.Database
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.room.RoomDatabase
import com.ezla.vocabulary.data.dao.CourseDao
import com.ezla.vocabulary.data.dao.DictionaryDao
import com.ezla.vocabulary.data.dao.LanguageDao
import com.ezla.vocabulary.data.dao.ProgressDao
import com.ezla.vocabulary.data.dao.SettingsDao
import com.ezla.vocabulary.data.entity.CourseEntity
import com.ezla.vocabulary.data.entity.DictionaryEntity
import com.ezla.vocabulary.data.entity.LanguageEntity
import com.ezla.vocabulary.data.entity.ProgressEntity
import com.ezla.vocabulary.data.entity.SettingsEntity


@Database(
    entities = [
        CourseEntity::class,
        DictionaryEntity::class,
        LanguageEntity::class,
        ProgressEntity::class,
        SettingsEntity::class
    ],
    version = 3,
    exportSchema = true,
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun courseDao(): CourseDao
    abstract fun dictionaryDao(): DictionaryDao
    abstract fun languageDao(): LanguageDao
    abstract fun progressDao(): ProgressDao
    abstract fun settingsDao(): SettingsDao


}
