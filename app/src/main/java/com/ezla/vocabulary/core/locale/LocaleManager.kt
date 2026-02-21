package com.ezla.vocabulary.core.locale

import android.app.LocaleManager
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import android.os.LocaleList
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import java.util.Locale

object LocaleManager {

    fun setLocale(context: Context, languageCode: String?): Context {
        val locale = if (languageCode.isNullOrEmpty()) {
            // If no language is selected, we fall back to the system default.
            // However, Android's resource system automatically handles this if we don't force a specific locale.
            // But if the user *previously* selected a language and now wants "System Default" (if that's an option),
            // we might need to clear the override.
            // For this specific requirement, if 'languageCode' is null, we do nothing and let system take over
            // or we use a default fallback like English if that's what "default" implies in your context.
            // Based on the user request: "use default if not [strings.xml for language exists]".
            // This usually means we should just let the configuration be standard.
            // But if the user *explicitly* chose a language in settings, we must force it.

            // If the user hasn't selected anything yet (first run), we do nothing here and let the Activity use base context.
            return context
        } else {
             Locale(languageCode)
        }

        Locale.setDefault(locale)

        val resources = context.resources
        val configuration = resources.configuration
        configuration.setLocale(locale)
        configuration.setLayoutDirection(locale)

        return context.createConfigurationContext(configuration)
    }

    fun updateResources(context: Context, languageCode: String?): Context {
        if (languageCode.isNullOrEmpty()) return context

        val locale = Locale(languageCode)
        Locale.setDefault(locale)

        val res = context.resources
        val config = res.configuration
        config.setLocale(locale)
        config.setLayoutDirection(locale)

        return context.createConfigurationContext(config)
    }

    fun applyLocale(languageCode: String?) {
        val appLocale = if (languageCode.isNullOrEmpty()) {
            LocaleListCompat.getEmptyLocaleList()
        } else {
            LocaleListCompat.forLanguageTags(languageCode)
        }
        AppCompatDelegate.setApplicationLocales(appLocale)
    }
}
