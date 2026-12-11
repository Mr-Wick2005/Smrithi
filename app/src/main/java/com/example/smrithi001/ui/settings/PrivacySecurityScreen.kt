package com.example.smrithi001.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.smrithi001.ui.AppViewModelProvider
import com.example.smrithi001.ui.components.GlassCard
import com.example.smrithi001.ui.components.ScreenHeader
import com.example.smrithi001.ui.components.SectionHeader
import com.example.smrithi001.ui.components.SettingsRow
import com.example.smrithi001.ui.components.ToggleRow
import com.example.smrithi001.ui.theme.SmritiSpacing
import com.example.smrithi001.ui.theme.SmritiTheme

@Composable
fun PrivacySecurityScreen(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val settings by viewModel.settings.collectAsState()
    val palette = SmritiTheme.palette

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = SmritiSpacing.screen, vertical = SmritiSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(SmritiSpacing.sm)
    ) {
        ScreenHeader(title = "Privacy & Security", onBack = onBack)

        GlassCard(elevated = true) {
            Row(
                modifier = Modifier.padding(18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    modifier = Modifier.size(44.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = palette.accent.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.45f))
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = palette.accent)
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "Vault Protection Active",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.primaryText
                    )
                    Text(
                        text = "Memories encrypted locally on device",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.mutedText
                    )
                }
            }
        }

        SectionHeader("Access Lock")
        GlassCard {
            ToggleRow(
                title = "App Lock",
                subtitle = "Require passcode to open Smrithi",
                checked = settings.appLockEnabled,
                onCheckedChange = { viewModel.setAppLockEnabled(it) }
            )
            ToggleRow(
                title = "Biometric Lock",
                subtitle = "Unlock with Face ID or fingerprint",
                checked = settings.biometricLockEnabled,
                onCheckedChange = { viewModel.setBiometricLockEnabled(it) }
            )
            SettingsRow(
                icon = Icons.Rounded.Lock,
                title = "Auto-Lock Timing",
                trailingValue = "After ${settings.autoLockMinutes} min",
                showDivider = false,
                onClick = {
                    val next = when (settings.autoLockMinutes) {
                        1 -> 5
                        5 -> 15
                        else -> 1
                    }
                    viewModel.setAutoLockMinutes(next)
                }
            )
        }

        SectionHeader("Data Permissions")
        GlassCard {
            ToggleRow(
                title = "Photo Library",
                subtitle = "Import photos & videos into your timeline",
                checked = settings.photosPermissionEnabled,
                onCheckedChange = { viewModel.setPhotosPermissionEnabled(it) }
            )
            ToggleRow(
                title = "Microphone",
                subtitle = "Record voice notes and reflections",
                checked = settings.micPermissionEnabled,
                onCheckedChange = { viewModel.setMicPermissionEnabled(it) }
            )
            ToggleRow(
                title = "Location",
                subtitle = "Tag places like Manali, Himachal Pradesh",
                checked = settings.locationPermissionEnabled,
                onCheckedChange = { viewModel.setLocationPermissionEnabled(it) },
                showDivider = false
            )
        }
    }
}
