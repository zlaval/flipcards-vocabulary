package com.ezla.vocabulary

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.lifecycle.lifecycleScope
import com.ezla.vocabulary.analytics.AnalyticsManager
import com.ezla.vocabulary.core.locale.LocaleManager
import com.ezla.vocabulary.data.repository.HomeRepository
import com.ezla.vocabulary.ui.AppNav
import com.ezla.vocabulary.ui.theme.VocabularyTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {

    @Inject
    lateinit var analyticsManager: AnalyticsManager

    @Inject
    lateinit var homeRepository: HomeRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        lifecycleScope.launch {
            homeRepository.observeSettingsLanguage().collectLatest { languageEntity ->
                val code = languageEntity?.code
                LocaleManager.applyLocale(code)
            }
        }

        setContent {
            VocabularyTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    AppNav(analyticsManager = analyticsManager)
                }
            }
        }
    }
}

