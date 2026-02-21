package com.ezla.vocabulary.data


import android.content.Context
import androidx.room.Room
import androidx.room.RoomDatabase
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

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): AppDatabase {
        val databaseName = "vocabulary_final.db"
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
            )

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
