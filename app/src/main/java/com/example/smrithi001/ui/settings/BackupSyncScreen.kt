package com.example.smrithi001.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.smrithi001.ui.AppViewModelProvider
import com.example.smrithi001.ui.components.ErrorState
import com.example.smrithi001.ui.components.GlassCard
import com.example.smrithi001.ui.components.GradientButton
import com.example.smrithi001.ui.components.LoadingState
import com.example.smrithi001.ui.components.ScreenHeader
import com.example.smrithi001.ui.components.SecondaryActionButton
import com.example.smrithi001.ui.components.SectionHeader
import com.example.smrithi001.ui.components.SuccessState
import com.example.smrithi001.ui.components.ToggleRow
import com.example.smrithi001.ui.theme.SmritiRadius
import com.example.smrithi001.ui.theme.SmritiSpacing
import com.example.smrithi001.ui.theme.SmritiTheme

@Composable
fun BackupSyncScreen(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val settings by viewModel.settings.collectAsState()
    val backupState by viewModel.backupState.collectAsState()
    val palette = SmritiTheme.palette

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = SmritiSpacing.screen, vertical = SmritiSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(SmritiSpacing.md)
    ) {
        ScreenHeader(title = "Backup & Sync", onBack = onBack)

        GlassCard {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Vault Storage",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.primaryText
                        )
                        Text(
                            text = "246 Memories · 18 Collections",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.mutedText
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(SmritiRadius.pill),
                        color = palette.elevatedSurface,
                        border = BorderStroke(1.dp, palette.borderSubtle)
                    ) {
                        Text(
                            text = "1.8 GB / 5 GB",
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.primaryText,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
                LinearProgressIndicator(
                    progress = { 0.36f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(CircleShape),
                    color = palette.primary,
                    trackColor = palette.elevatedSurface
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Photos 1.1 GB", style = MaterialTheme.typography.labelMedium, color = palette.mutedText)
                    Text("Videos 0.5 GB", style = MaterialTheme.typography.labelMedium, color = palette.mutedText)
                    Text("Audio 0.2 GB", style = MaterialTheme.typography.labelMedium, color = palette.mutedText)
                }
            }
        }

        SectionHeader("Backup Destinations")
        GlassCard {
            ToggleRow(
                title = "Device Backup",
                subtitle = "Encrypted local snapshot · ${settings.lastBackupLabel}",
                checked = settings.deviceBackupEnabled,
                onCheckedChange = { viewModel.setDeviceBackupEnabled(it) }
            )
            ToggleRow(
                title = "iCloud Backup",
                subtitle = "Sync automatically over Wi-Fi",
                checked = settings.icloudBackupEnabled,
                onCheckedChange = { viewModel.setIcloudBackupEnabled(it) },
                showDivider = false
            )
        }

        when (val state = backupState) {
            is BackupUiState.Idle -> Unit
            is BackupUiState.Loading -> {
                LoadingState(
                    title = "Syncing vault…",
                    subtitle = state.stepLabel,
                    progress = state.progress
                )
            }
            is BackupUiState.Success -> {
                SuccessState(
                    icon = Icons.Rounded.CloudDone,
                    title = "Backup complete",
                    description = state.message,
                    footerMeta = "Last synced · Just now"
                )
            }
            is BackupUiState.Error -> {
                ErrorState(
                    icon = Icons.Rounded.ErrorOutline,
                    title = state.title,
                    description = state.message,
                    actionLabel = "Retry Backup",
                    onAction = { viewModel.runBackupNow(simulateError = false) }
                )
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        GradientButton(
            text = if (backupState is BackupUiState.Loading) "Backing up…" else "Back Up Now",
            enabled = backupState !is BackupUiState.Loading,
            onClick = { viewModel.runBackupNow(simulateError = false) }
        )

        SecondaryActionButton(
            text = "Test Upload Error State",
            onClick = { viewModel.runBackupNow(simulateError = true) }
        )
    }
}
