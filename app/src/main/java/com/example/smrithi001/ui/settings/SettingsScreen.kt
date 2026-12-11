package com.example.smrithi001.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Label
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mood
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.PhoneIphone
import androidx.compose.material.icons.rounded.Policy
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.smrithi001.R
import com.example.smrithi001.ui.AppViewModelProvider
import com.example.smrithi001.ui.components.GlassCard
import com.example.smrithi001.ui.components.SectionHeader
import com.example.smrithi001.ui.components.SettingsRow
import com.example.smrithi001.ui.theme.SmritiRadius
import com.example.smrithi001.ui.theme.SmritiSpacing
import com.example.smrithi001.ui.theme.SmritiTheme

@Composable
fun SettingsScreen(
    onOpenPrivacy: () -> Unit,
    onOpenBackup: () -> Unit,
    onOpenAppearance: () -> Unit,
    onOpenStates: () -> Unit,
    viewModel: SettingsViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val settings by viewModel.settings.collectAsState()
    val statusMsg by viewModel.statusMessage.collectAsState()
    val palette = SmritiTheme.palette

    var showNameDialog by remember { mutableStateOf(false) }
    var nameInput by remember(settings.userName) { mutableStateOf(settings.userName) }
    var showMoodDialog by remember { mutableStateOf(false) }
    var showTagsDialog by remember { mutableStateOf(false) }
    var tagsInput by remember(settings.defaultTags) { mutableStateOf(settings.defaultTags) }
    var showEraseDialog by remember { mutableStateOf(false) }
    var infoDialogTitle by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        viewModel.refreshStorage()
    }

    val initials = remember(settings.userName) {
        settings.userName.split(" ")
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString("") { it.first().uppercase() }
            .ifBlank { "VG" }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = SmritiSpacing.screen, vertical = SmritiSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(SmritiSpacing.sm)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = SmritiSpacing.sm),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Settings",
                style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
                color = palette.primaryText
            )
            Image(
                painter = painterResource(id = R.drawable.smrithi_logo),
                contentDescription = "Smrithi Logo",
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(11.dp))
            )
        }

        statusMsg?.let { msg ->
            Surface(
                modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
                shape = RoundedCornerShape(SmritiRadius.md),
                color = palette.elevatedSurface,
                border = BorderStroke(1.dp, palette.accent)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(msg, style = MaterialTheme.typography.bodyMedium, color = palette.primaryText, modifier = Modifier.weight(1f))
                    TextButton(onClick = { viewModel.clearStatusMessage() }) {
                        Text("OK", color = palette.accent)
                    }
                }
            }
        }

        // 1. PROFILE (Name, Photo)
        SectionHeader("Profile")
        GlassCard(onClick = { showNameDialog = true }) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(palette.primary, palette.secondary)))
                            .padding(2.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                                .background(palette.elevatedSurface),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = initials,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = palette.primaryText
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column {
                        Text(
                            text = settings.userName,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.primaryText
                        )
                        Text(
                            text = "Name & Photo",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.mutedText
                        )
                    }
                }
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = palette.mutedText)
            }
        }

        // 2. PRIVACY & SECURITY
        SectionHeader("Privacy & Security")
        GlassCard {
            SettingsRow(
                icon = Icons.Rounded.Lock,
                title = "App Lock",
                subtitle = "Passcode after ${settings.autoLockMinutes} min",
                trailingValue = if (settings.appLockEnabled) "On" else "Off",
                onClick = onOpenPrivacy
            )
            SettingsRow(
                icon = Icons.Rounded.Fingerprint,
                title = "Biometric Lock",
                subtitle = if (settings.biometricLockEnabled) "Face ID enabled" else "Disabled",
                iconTint = palette.accent,
                onClick = onOpenPrivacy
            )
            SettingsRow(
                icon = Icons.Rounded.Shield,
                title = "Data Permissions",
                subtitle = "Photos, Mic, Location",
                showDivider = false,
                onClick = onOpenPrivacy
            )
        }

        // 3. MEMORIES
        SectionHeader("Memories")
        GlassCard {
            SettingsRow(
                icon = Icons.Rounded.Mood,
                title = "Default Mood",
                trailingValue = settings.defaultMood,
                onClick = { showMoodDialog = true }
            )
            SettingsRow(
                icon = Icons.Rounded.Label,
                title = "Default Tags",
                trailingValue = settings.defaultTags,
                onClick = { showTagsDialog = true }
            )
            SettingsRow(
                icon = Icons.Rounded.NotificationsNone,
                title = "Memory Reminders",
                trailingValue = settings.memoryReminderTime,
                iconTint = palette.accent,
                showDivider = false,
                onClick = {
                    val next = if (settings.memoryReminderTime == "9:00 PM") "8:00 AM" else "9:00 PM"
                    viewModel.setMemoryReminderTime(next)
                }
            )
        }

        // 4. BACKUP & SYNC
        SectionHeader("Backup & Sync")
        GlassCard {
            SettingsRow(
                icon = Icons.Rounded.PhoneIphone,
                title = "Device Backup",
                trailingValue = if (settings.deviceBackupEnabled) "Enabled" else "Off",
                onClick = onOpenBackup
            )
            SettingsRow(
                icon = Icons.Rounded.CloudDone,
                title = "iCloud Backup",
                trailingValue = if (settings.icloudBackupEnabled) settings.lastBackupLabel else "Off",
                iconTint = palette.accent,
                onClick = onOpenBackup
            )
            SettingsRow(
                icon = Icons.Rounded.Storage,
                title = "Storage",
                trailingValue = "1.8 / 5 GB",
                showDivider = false,
                onClick = onOpenBackup
            )
        }

        // 5. APPEARANCE
        SectionHeader("Appearance")
        GlassCard {
            SettingsRow(
                icon = Icons.Rounded.DarkMode,
                title = "Theme",
                trailingValue = settings.themeMode.name.lowercase().replaceFirstChar { it.uppercase() },
                onClick = onOpenAppearance
            )
            SettingsRow(
                icon = Icons.Rounded.ColorLens,
                title = "Accent Color",
                trailingValue = settings.accentOption.label,
                onClick = onOpenAppearance
            )
            SettingsRow(
                icon = Icons.Rounded.FormatSize,
                title = "Text Size",
                trailingValue = settings.textScaleOption.label,
                showDivider = false,
                onClick = onOpenAppearance
            )
        }

        // 6. DATA
        SectionHeader("Data")
        GlassCard {
            SettingsRow(
                icon = Icons.Rounded.Upload,
                title = "Export Memories",
                onClick = { viewModel.exportAllData() }
            )
            SettingsRow(
                icon = Icons.Rounded.Download,
                title = "Download Data",
                iconTint = palette.accent,
                onClick = { viewModel.exportAllData() }
            )
            SettingsRow(
                icon = Icons.Rounded.DeleteOutline,
                title = "Erase All Data",
                iconTint = palette.pink,
                titleColor = palette.pink,
                showDivider = false,
                onClick = { showEraseDialog = true }
            )
        }

        // 7. ABOUT
        SectionHeader("About")
        GlassCard {
            SettingsRow(
                icon = Icons.Rounded.Info,
                title = "About Smrithi",
                trailingValue = "v1.0",
                onClick = { infoDialogTitle = "About Smrithi" }
            )
            SettingsRow(
                icon = Icons.Rounded.Policy,
                title = "Privacy Policy",
                onClick = { infoDialogTitle = "Privacy Policy" }
            )
            SettingsRow(
                icon = Icons.Rounded.Description,
                title = "Terms",
                onClick = { infoDialogTitle = "Terms" }
            )
            SettingsRow(
                icon = Icons.Rounded.AutoAwesome,
                title = "UI States Preview",
                subtitle = "Empty, Success, Error & Loading",
                iconTint = palette.accent,
                showDivider = false,
                onClick = onOpenStates
            )
        }
    }

    if (showNameDialog) {
        AlertDialog(
            onDismissRequest = { showNameDialog = false },
            title = { Text("Edit Profile Name") },
            text = {
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { nameInput = it },
                    singleLine = true,
                    label = { Text("Name") }
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.setUserName(nameInput)
                    showNameDialog = false
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showNameDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showMoodDialog) {
        val moods = listOf("😊 Excited", "😌 Calm", "🙏 Grateful", "✨ Inspired")
        AlertDialog(
            onDismissRequest = { showMoodDialog = false },
            title = { Text("Default Mood") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    moods.forEach { mood ->
                        TextButton(onClick = {
                            viewModel.setDefaultMood(mood)
                            showMoodDialog = false
                        }) { Text(mood) }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showMoodDialog = false }) { Text("Close") }
            }
        )
    }

    if (showTagsDialog) {
        AlertDialog(
            onDismissRequest = { showTagsDialog = false },
            title = { Text("Default Tags") },
            text = {
                OutlinedTextField(
                    value = tagsInput,
                    onValueChange = { tagsInput = it },
                    singleLine = true,
                    label = { Text("Comma-separated tags") }
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.setDefaultTags(tagsInput)
                    showTagsDialog = false
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showTagsDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showEraseDialog) {
        AlertDialog(
            onDismissRequest = { showEraseDialog = false },
            title = { Text("Erase All Data?") },
            text = { Text("This clears stored voice recordings and resets local references. Exported JSON backups are untouched.") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.eraseAllData()
                    showEraseDialog = false
                }) { Text("Erase", color = palette.pink) }
            },
            dismissButton = {
                TextButton(onClick = { showEraseDialog = false }) { Text("Cancel") }
            }
        )
    }

    infoDialogTitle?.let { title ->
        AlertDialog(
            onDismissRequest = { infoDialogTitle = null },
            title = { Text(title) },
            text = {
                Text(
                    when (title) {
                        "About Smrithi" -> "Smrithi v1.0 — A private digital place where your life becomes a beautiful timeline."
                        "Privacy Policy" -> "Your memories are stored privately on your device and encrypted when backed up."
                        else -> "Smrithi is designed for personal memory preservation and reflection."
                    }
                )
            },
            confirmButton = {
                TextButton(onClick = { infoDialogTitle = null }) { Text("Close") }
            }
        )
    }
}
