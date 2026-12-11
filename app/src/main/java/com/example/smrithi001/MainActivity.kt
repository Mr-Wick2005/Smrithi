package com.example.smrithi001

import android.Manifest
import android.os.Build
import android.os.Bundle
import android.content.pm.PackageManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import com.example.smrithi001.domain.model.AppSettings
import com.example.smrithi001.ui.navigation.SmritiNavigation
import com.example.smrithi001.ui.onboarding.OnboardingScreen
import com.example.smrithi001.ui.theme.SmritiTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        ensureNotificationPermission()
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

    private fun ensureNotificationPermission() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        val granted = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
        if (!granted) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}
