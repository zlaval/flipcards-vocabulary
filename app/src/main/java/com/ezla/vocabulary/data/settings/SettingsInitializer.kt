package com.ezla.vocabulary.data.settings

import com.ezla.vocabulary.data.dao.LanguageDao
import com.ezla.vocabulary.data.dao.SettingsDao
import com.ezla.vocabulary.data.entity.SettingsEntity
import jakarta.inject.Inject
import jakarta.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

private const val FALLBACK_LANGUAGE_CODE = "en"

@Singleton
class SettingsInitializer @Inject constructor(
    private val settingsDao: SettingsDao,
    private val languageDao: LanguageDao,
) {

    suspend fun ensureDefaults() = withContext(Dispatchers.IO) {
        val hasSettings = settingsDao.count() > 0
        if (hasSettings) return@withContext

        val systemLanguage = Locale.getDefault().language
            .lowercase(Locale.ROOT)
            .takeIf { it.isNotBlank() }

        val resolvedLanguage = when {
            systemLanguage == null -> FALLBACK_LANGUAGE_CODE
            languageDao.existsByCode(systemLanguage) -> systemLanguage
            else -> FALLBACK_LANGUAGE_CODE
        }

        settingsDao.insert(SettingsEntity(language = resolvedLanguage))
    }
}
