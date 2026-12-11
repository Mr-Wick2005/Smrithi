package com.example.smrithi001

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import com.example.smrithi001.domain.model.AppSettings
import com.example.smrithi001.ui.navigation.SmritiNavigation
import com.example.smrithi001.ui.onboarding.OnboardingScreen
import com.example.smrithi001.ui.theme.SmritiTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val initialTaskId = intent?.getStringExtra("EXTRA_TASK_ID")
        val settingsRepo = (applicationContext as SmritiApplication).container.settingsRepository

        setContent {
            val settings by settingsRepo.settings.collectAsState(initial = AppSettings(onboardingCompleted = true))
            val scope = rememberCoroutineScope()

            SmritiTheme(
                themeMode = settings.themeMode,
                accentOption = settings.accentOption,
                textScaleOption = settings.textScaleOption
            ) {
                if (!settings.onboardingCompleted) {
                    OnboardingScreen(
                        onFinish = {
                            scope.launch { settingsRepo.setOnboardingCompleted(true) }
                        }
                    )
                } else {
                    SmritiNavigation(initialTaskId = initialTaskId)
                }
            }
        }
    }
}
