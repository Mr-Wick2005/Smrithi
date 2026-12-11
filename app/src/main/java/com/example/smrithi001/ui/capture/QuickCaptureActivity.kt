package com.example.smrithi001.ui.capture

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.util.Log
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.example.smrithi001.SmritiApplication
import com.example.smrithi001.domain.model.AppSettings
import com.example.smrithi001.ui.AppViewModelProvider
import com.example.smrithi001.ui.theme.SmritiTheme

class QuickCaptureActivity : ComponentActivity() {

    private val viewModel: QuickCaptureViewModel by viewModels { AppViewModelProvider.Factory }

    private val micPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.onPermissionGranted()
        } else {
            viewModel.onPermissionDenied()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureLockScreenBehavior(intent)
        enableEdgeToEdge()

        val settingsRepo = (applicationContext as SmritiApplication).container.settingsRepository

        setContent {
            val settings by settingsRepo.settings.collectAsState(initial = AppSettings(onboardingCompleted = true))
            val uiState by viewModel.uiState.collectAsState()

            SmritiTheme(
                themeMode = settings.themeMode,
                accentOption = settings.accentOption,
                textScaleOption = settings.textScaleOption
            ) {
                QuickCaptureScreen(
                    state = uiState,
                    onRetry = { checkAndStartVoiceCapture() },
                    onRequestPermission = { requestOrOpenSettings() },
                    onStopEarly = { viewModel.stopAndProcessEarly() },
                    onResolveClarification = { millis -> viewModel.resolveClarification(millis) },
                    onResolveAmPm = { date, hour24, minute -> viewModel.resolveAmPm(date, hour24, minute) },
                    onCancel = {
                        viewModel.cancelCapture()
                        finish()
                    },
                    onAutoFinish = { finish() }
                )
            }
        }

        if (savedInstanceState == null) {
            checkAndStartVoiceCapture()
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        configureLockScreenBehavior(intent)
        checkAndStartVoiceCapture()
    }

    private fun configureLockScreenBehavior(intent: Intent?) {
        val isAssistant = intent?.getBooleanExtra(QuickCaptureManager.EXTRA_FROM_ASSISTANT, false) == true ||
            intent?.action == Intent.ACTION_ASSIST ||
            intent?.action == Intent.ACTION_VOICE_COMMAND
        if (!isAssistant) return

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
            )
        }
    }

    override fun onResume() {
        super.onResume()
        val currentState = viewModel.uiState.value
        if (currentState is QuickCaptureUiState.Error &&
            currentState.isPermissionDenied &&
            hasMicPermission()
        ) {
            viewModel.onPermissionGranted()
        }
    }

    private fun hasMicPermission(): Boolean =
        ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED

    private fun checkAndStartVoiceCapture() {
        val source = intent?.getStringExtra(QuickCaptureManager.EXTRA_ENTRY_SOURCE) ?: "direct"
        Log.i(TAG, "SMRITHI_ASSISTANT: QuickCaptureActivity checkAndStartVoiceCapture (source=$source)")
        if (hasMicPermission()) {
            Log.i(TAG, "SMRITHI_ASSISTANT: microphone starting")
            viewModel.onPermissionGranted()
        } else {
            Log.i(TAG, "SMRITHI_ASSISTANT: requesting microphone permission")
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    private fun requestOrOpenSettings() {
        if (hasMicPermission()) {
            viewModel.onPermissionGranted()
            return
        }
        if (ActivityCompat.shouldShowRequestPermissionRationale(this, Manifest.permission.RECORD_AUDIO)) {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        } else {
            // Permission was permanently denied or first time; try launching system prompt first,
            // and if already denied permanently, open app settings.
            val intent = Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.fromParts("package", packageName, null)
            )
            startActivity(intent)
        }
    }

    companion object {
        private const val TAG = "SMRITHI_ASSISTANT"
        const val ACTION_QUICK_CAPTURE = "com.example.smrithi001.action.QUICK_CAPTURE"
    }
}
