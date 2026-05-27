package com.ezla.vocabulary.data


import android.content.Context
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.ezla.vocabulary.data.dao.CourseDao
import com.ezla.vocabulary.data.dao.DictionaryDao
import com.ezla.vocabulary.data.dao.LanguageDao
import com.ezla.vocabulary.data.dao.ProgressDao
import com.ezla.vocabulary.data.dao.SettingsDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import jakarta.inject.Singleton
import java.util.UUID
import java.util.concurrent.Executors

@Module
@InstallIn(SingletonComponent::class)
object DatabaseProvider {

    private val MIGRATION_2_3 = object : Migration(2, 3) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE courses ADD COLUMN custom_name TEXT")
            db.execSQL("ALTER TABLE dictionary ADD COLUMN custom_collection_id TEXT")

            // Drop old index and recreate with custom_name
            db.execSQL("DROP INDEX IF EXISTS index_courses_language_code_level")
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_courses_language_code_level ON courses (language_code, level, custom_name)")

            // Backfill existing CUS dictionary entries
            db.execSQL("UPDATE dictionary SET custom_collection_id = (SELECT id FROM courses WHERE courses.language_code = dictionary.language_code AND courses.level = 'CUS' LIMIT 1) WHERE level = 'CUS' AND custom_collection_id IS NULL")
        }
    }

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): AppDatabase {
        val databaseName = "vocabulary_db_test_v3.db"
        val databaseFile = context.getDatabasePath(databaseName)
        val builder = Room.databaseBuilder(
            context,
            AppDatabase::class.java,
            databaseName
        ).setJournalMode(RoomDatabase.JournalMode.WRITE_AHEAD_LOGGING)
            .setQueryCallback(
                queryCallback = { sqlQuery, bindArgs ->
                    println("SQL Query: $sqlQuery SQL Args: $bindArgs")
                },
                executor = Executors.newSingleThreadExecutor()
            ).addMigrations(MIGRATION_2_3)

        if (!databaseFile.exists()) {
            builder.createFromAsset("databases/vocabulary.db")
        }

        return builder.build()
    }

    @Provides
    @Singleton
    fun provideCourseDao(database: AppDatabase): CourseDao {
        return database.courseDao()
    }

    @Provides
    @Singleton
    fun provideProgressDao(database: AppDatabase): ProgressDao {
        return database.progressDao()
    }

    @Provides
    @Singleton
    fun provideDictionaryDao(database: AppDatabase): DictionaryDao {
        return database.dictionaryDao()
    }

    @Provides
    @Singleton
    fun provideLanguageDao(database: AppDatabase): LanguageDao {
        return database.languageDao()
    }

    @Provides
    @Singleton
    fun provideSettingsDao(database: AppDatabase): SettingsDao {
        return database.settingsDao()
    }

}

object IdProvider {
    fun newId(): String {
        return UUID.randomUUID().toString()
    }
}
