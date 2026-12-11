package com.example.smrithi001.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.smrithi001.ui.components.EmptyState
import com.example.smrithi001.ui.components.ErrorState
import com.example.smrithi001.ui.components.GlassCard
import com.example.smrithi001.ui.components.GradientButton
import com.example.smrithi001.ui.components.LoadingState
import com.example.smrithi001.ui.components.ScreenHeader
import com.example.smrithi001.ui.components.SectionHeader
import com.example.smrithi001.ui.components.SuccessState
import com.example.smrithi001.ui.theme.SmritiSpacing
import com.example.smrithi001.ui.theme.SmritiTheme

@Composable
fun StatesShowcaseScreen(
    onBack: () -> Unit,
    onNavigateToCapture: () -> Unit,
    onNavigateToBackup: () -> Unit
) {
    val palette = SmritiTheme.palette
    var pressCounter by remember { mutableStateOf(0) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = SmritiSpacing.screen, vertical = SmritiSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(SmritiSpacing.md)
    ) {
        ScreenHeader(title = "UI States", onBack = onBack)

        SectionHeader("Empty States")
        EmptyState(
            icon = Icons.Rounded.FolderOpen,
            title = "This collection is empty",
            description = "Save your first photo, voice note, or reflection into Ideas.",
            actionLabel = "Add First Memory",
            onAction = onNavigateToCapture
        )
        EmptyState(
            icon = Icons.Rounded.Search,
            title = "No search results",
            description = "Nothing matched “Shimla 2024”. Try another place, mood, or collection.",
            actionLabel = "Clear Search",
            isPrimaryAction = false,
            iconTint = palette.accent,
            onAction = onBack
        )

        SectionHeader("Success States")
        SuccessState(
            icon = Icons.Rounded.Check,
            title = "Memory saved",
            description = "Trip to Manali ❄️ was added to Travel and your timeline.",
            actionLabel = "View in Timeline",
            onAction = onBack
        )
        SuccessState(
            icon = Icons.Rounded.CloudDone,
            title = "Backup complete",
            description = "All 246 memories & 18 collections are safely synced to iCloud.",
            footerMeta = "Last synced · Just now"
        )

        SectionHeader("Error States")
        ErrorState(
            icon = Icons.Rounded.ErrorOutline,
            title = "Upload failed",
            description = "Connection interrupted while uploading Manali_Snowfall.heic. Your draft is safe on device.",
            actionLabel = "Retry Upload",
            onAction = onNavigateToBackup
        )
        ErrorState(
            icon = Icons.Rounded.Storage,
            title = "Storage full",
            description = "5.0 GB of 5.0 GB used. Free up space or export older videos to continue syncing.",
            actionLabel = "Manage Storage",
            isPrimaryAction = false,
            progressFraction = 1f,
            onAction = onNavigateToBackup
        )

        SectionHeader("Loading & Press States")
        LoadingState(title = "Saving memory…", subtitle = "Encrypting reflection & metadata")
        LoadingState(title = "Uploading photo…", subtitle = "Manali_Snowfall.heic", progress = 0.68f)
        LoadingState(title = "Searching vault…", subtitle = "Scanning 246 memories")
        LoadingState(title = "Syncing with iCloud…", subtitle = "246 items")

        GlassCard(onClick = { pressCounter++ }) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Interactive Card-Press (Tap me)", style = MaterialTheme.typography.titleMedium, color = palette.primaryText)
                Text("Subtle 0.975 scale + violet border glow · Taps: $pressCounter", style = MaterialTheme.typography.bodyMedium, color = palette.mutedText)
            }
        }

        GradientButton(text = "Interactive Button-Press (Tap me)", onClick = { pressCounter++ })
    }
}
