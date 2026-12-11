package com.example.smrithi001.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.smrithi001.domain.model.AccentOption
import com.example.smrithi001.domain.model.TextScaleOption
import com.example.smrithi001.domain.model.ThemeMode
import com.example.smrithi001.ui.AppViewModelProvider
import com.example.smrithi001.ui.components.GlassCard
import com.example.smrithi001.ui.components.MemoryCard
import com.example.smrithi001.ui.components.ScreenHeader
import com.example.smrithi001.ui.theme.SmritiRadius
import com.example.smrithi001.ui.theme.SmritiSpacing
import com.example.smrithi001.ui.theme.SmritiTheme

@Composable
fun AppearanceScreen(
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
        verticalArrangement = Arrangement.spacedBy(SmritiSpacing.md)
    ) {
        ScreenHeader(title = "Appearance", onBack = onBack)

        MemoryCard(
            title = "Trip to Manali ❄️",
            body = "First snowfall over the valley — crisp mountain air and quiet mornings.",
            meta = "Dec 22, 2026 · Manali, Himachal Pradesh",
            moodBadge = "😊 Excited"
        )

        GlassCard {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Theme",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = palette.primaryText
                )
                SegmentedOptionRow(
                    options = ThemeMode.entries.map { it.name.lowercase().replaceFirstChar { c -> c.uppercase() } },
                    selectedIndex = ThemeMode.entries.indexOf(settings.themeMode),
                    onSelect = { idx -> viewModel.setThemeMode(ThemeMode.entries[idx]) }
                )
            }
        }

        GlassCard {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Accent Color",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = palette.primaryText
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AccentOption.entries.forEach { option ->
                        val selected = option == settings.accentOption
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .clip(RoundedCornerShape(SmritiRadius.md))
                                .clickable { viewModel.setAccentOption(option) },
                            shape = RoundedCornerShape(SmritiRadius.md),
                            color = Color(option.hex),
                            border = BorderStroke(
                                width = if (selected) 2.5.dp else 0.dp,
                                color = if (selected) palette.primaryText else Color.Transparent
                            )
                        ) {}
                    }
                }
            }
        }

        GlassCard {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Text Size",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = palette.primaryText
                )
                SegmentedOptionRow(
                    options = TextScaleOption.entries.map { it.label },
                    selectedIndex = TextScaleOption.entries.indexOf(settings.textScaleOption),
                    onSelect = { idx -> viewModel.setTextScaleOption(TextScaleOption.entries[idx]) }
                )
            }
        }
    }
}

@Composable
private fun SegmentedOptionRow(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit
) {
    val palette = SmritiTheme.palette
    Surface(
        shape = RoundedCornerShape(SmritiRadius.md),
        color = palette.elevatedSurface,
        border = BorderStroke(1.dp, palette.borderSubtle)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(5.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            options.forEachIndexed { idx, label ->
                val active = idx == selectedIndex
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .height(38.dp)
                        .clickable { onSelect(idx) },
                    shape = RoundedCornerShape(12.dp),
                    color = if (active) palette.primary else Color.Transparent
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = if (active) palette.primaryText else palette.mutedText
                        )
                    }
                }
            }
        }
    }
}
