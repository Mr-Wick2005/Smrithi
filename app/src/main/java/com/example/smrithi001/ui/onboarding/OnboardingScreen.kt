package com.example.smrithi001.ui.onboarding

import android.Manifest
import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.ui.platform.LocalContext
import com.example.smrithi001.notifications.NotificationManagerHelper
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.smrithi001.ui.theme.SmritiRadius
import com.example.smrithi001.ui.theme.SmritiSpacing
import com.example.smrithi001.ui.theme.SmritiTheme

private data class OnboardingPage(
    val icon: ImageVector,
    val title: String,
    val body: String
)

private val pages = listOf(
    OnboardingPage(
        icon = Icons.Filled.Psychology,
        title = "Your personal memory system",
        body = "Smriti remembers what matters so your mind stays calm and focused."
    ),
    OnboardingPage(
        icon = Icons.Filled.GraphicEq,
        title = "Capture with text or your own voice",
        body = "Record a voice note, dictate naturally, and let Smriti play your own voice back when it counts."
    ),
    OnboardingPage(
        icon = Icons.Filled.NotificationsActive,
        title = "Important reminders call your attention",
        body = "Critical reminders arrive like an incoming call — clear, unmistakable, and impossible to miss."
    )
)

@Composable
fun OnboardingScreen(
    onFinish: () -> Unit
) {
    val palette = SmritiTheme.palette
    val context = LocalContext.current
    var step by remember { mutableIntStateOf(0) }

    val notificationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    val micLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    val page = pages[step]

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = SmritiSpacing.xl, vertical = SmritiSpacing.xl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "SMRITI",
                style = MaterialTheme.typography.labelMedium,
                letterSpacing = 3.sp,
                color = palette.primary
            )
            TextButton(onClick = onFinish) {
                Text("Skip", color = palette.secondaryText)
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(SmritiSpacing.lg)
        ) {
            Box(
                modifier = Modifier
                    .size(96.dp)
                    .clip(CircleShape)
                    .background(palette.primary.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = page.icon,
                    contentDescription = null,
                    tint = palette.primary,
                    modifier = Modifier.size(42.dp)
                )
            }

            Text(
                text = page.title,
                style = MaterialTheme.typography.headlineMedium,
                color = palette.primaryText,
                textAlign = TextAlign.Center
            )

            Text(
                text = page.body,
                style = MaterialTheme.typography.bodyLarge,
                color = palette.secondaryText,
                textAlign = TextAlign.Center
            )

            if (step == 1) {
                OutlinedButton(
                    onClick = { micLauncher.launch(Manifest.permission.RECORD_AUDIO) },
                    shape = RoundedCornerShape(SmritiRadius.pill)
                ) {
                    Text("Enable Microphone")
                }
            } else if (step == 2) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    OutlinedButton(
                        onClick = { notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                        shape = RoundedCornerShape(SmritiRadius.pill)
                    ) {
                        Text("Enable Notifications")
                    }
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
                    if (!alarmManager.canScheduleExactAlarms()) {
                        OutlinedButton(
                            onClick = {
                                val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                                    data = Uri.parse("package:${context.packageName}")
                                }
                                runCatching { context.startActivity(intent) }
                            },
                            shape = RoundedCornerShape(SmritiRadius.pill)
                        ) {
                            Text("Allow Exact Alarms")
                        }
                    }
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE &&
                    !NotificationManagerHelper.canUseFullScreenIntent(context)
                ) {
                    OutlinedButton(
                        onClick = {
                            val intent = Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT).apply {
                                data = Uri.parse("package:${context.packageName}")
                            }
                            runCatching { context.startActivity(intent) }
                        },
                        shape = RoundedCornerShape(SmritiRadius.pill)
                    ) {
                        Text("Allow Full-Screen Calls")
                    }
                }
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(SmritiSpacing.md)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                pages.indices.forEach { idx ->
                    Box(
                        modifier = Modifier
                            .size(width = if (idx == step) 20.dp else 8.dp, height = 8.dp)
                            .clip(CircleShape)
                            .background(if (idx == step) palette.primary else palette.borderSubtle)
                    )
                }
            }

            Spacer(modifier = Modifier.height(SmritiSpacing.xs))

            Button(
                onClick = {
                    if (step < pages.lastIndex) step++ else onFinish()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(SmritiRadius.pill),
                colors = ButtonDefaults.buttonColors(containerColor = palette.primary)
            ) {
                Text(
                    text = if (step < pages.lastIndex) "Continue" else "Enter Smriti",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}
