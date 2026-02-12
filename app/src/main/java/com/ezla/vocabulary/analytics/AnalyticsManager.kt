package com.ezla.vocabulary.analytics

import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.analytics.ktx.logEvent
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AnalyticsManager @Inject constructor(
    private val firebaseAnalytics: FirebaseAnalytics
) {

    fun trackScreenView(screenName: String) {
        firebaseAnalytics.logEvent(FirebaseAnalytics.Event.SCREEN_VIEW) {
            param(FirebaseAnalytics.Param.SCREEN_NAME, screenName)
        }
    }

    fun trackNewCourse(language: String, level: String) {
        firebaseAnalytics.logEvent("new_course") {
            param("language", language)
            param("level", level)
        }
    }

    fun trackCardStatus(status: String) {
        firebaseAnalytics.logEvent("card_status") {
            param("status", status)
        }
    }
}
