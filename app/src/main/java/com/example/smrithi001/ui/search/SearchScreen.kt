package com.example.smrithi001.ui.search

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.smrithi001.SmritiApplication
import com.example.smrithi001.core.TimeUtils
import com.example.smrithi001.ui.components.PriorityBadge
import com.example.smrithi001.ui.components.SmritiCard
import com.example.smrithi001.ui.components.SmritiEmptyState
import com.example.smrithi001.ui.theme.SmritiSpacing
import com.example.smrithi001.ui.theme.SmritiTheme

@Composable
fun SearchScreen(
    onBack: () -> Unit,
    onOpenTask: (String) -> Unit
) {
    val context = LocalContext.current
    val container = (context.applicationContext as SmritiApplication).container
    val palette = SmritiTheme.palette

    var query by remember { mutableStateOf("") }
    val allTasks by container.taskRepository.getAllTasks().collectAsState(initial = emptyList())
    val allNotes by container.noteRepository.getAllNotes().collectAsState(initial = emptyList())

    val trimmed = query.trim().lowercase()
    val matchedTasks = remember(allTasks, trimmed) {
        if (trimmed.isEmpty()) emptyList()
        else allTasks.filter {
            it.title.lowercase().contains(trimmed) ||
                it.description.lowercase().contains(trimmed) ||
                (it.transcript?.lowercase()?.contains(trimmed) == true)
        }
    }
    val matchedNotes = remember(allNotes, trimmed) {
        if (trimmed.isEmpty()) emptyList()
        else allNotes.filter {
            it.title.lowercase().contains(trimmed) ||
                it.content.lowercase().contains(trimmed) ||
                (it.transcript?.lowercase()?.contains(trimmed) == true) ||
                it.tags.any { tag -> tag.lowercase().contains(trimmed) }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .padding(top = SmritiSpacing.md)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = SmritiSpacing.sm),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = palette.primaryText)
            }
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search tasks, notes, transcripts...") },
                singleLine = true,
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Filled.Close, contentDescription = "Clear")
                        }
                    }
                },
                modifier = Modifier
                    .weight(1f)
                    .padding(end = SmritiSpacing.md)
            )
        }

        Spacer(modifier = Modifier.height(SmritiSpacing.md))

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = SmritiSpacing.lg, vertical = SmritiSpacing.sm),
            verticalArrangement = Arrangement.spacedBy(SmritiSpacing.sm)
        ) {
            if (trimmed.isEmpty()) {
                item {
                    SmritiEmptyState(
                        icon = Icons.Filled.Search,
                        title = "Search your memory",
                        subtitle = "Find reminders, notes, voice transcripts, or completed items."
                    )
                }
            } else if (matchedTasks.isEmpty() && matchedNotes.isEmpty()) {
                item {
                    SmritiEmptyState(
                        icon = Icons.Filled.Search,
                        title = "No matches found",
                        subtitle = "Try another keyword or tag."
                    )
                }
            } else {
                if (matchedTasks.isNotEmpty()) {
                    item {
                        Text("REMINDERS & TASKS", style = MaterialTheme.typography.labelSmall, color = palette.mutedText)
                    }
                    items(matchedTasks, key = { "st_${it.id}" }) { task ->
                        SmritiCard(onClick = { onOpenTask(task.id) }) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(SmritiSpacing.md),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = task.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = palette.primaryText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${TimeUtils.formatFullDateTime(task.scheduledDateTimeMillis, task.zoneId)} · ${task.status.name}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.secondaryText
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(SmritiSpacing.xs)
                                ) {
                                    if (!task.audioUri.isNullOrBlank()) {
                                        Icon(Icons.Filled.GraphicEq, contentDescription = null, tint = palette.voice, modifier = Modifier.size(16.dp))
                                    }
                                    PriorityBadge(task.priority)
                                }
                            }
                        }
                    }
                }

                if (matchedNotes.isNotEmpty()) {
                    item {
                        Spacer(modifier = Modifier.height(SmritiSpacing.sm))
                        Text("NOTES & VOICE MEMORIES", style = MaterialTheme.typography.labelSmall, color = palette.mutedText)
                    }
                    items(matchedNotes, key = { "sn_${it.id}" }) { note ->
                        SmritiCard {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(SmritiSpacing.md),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(note.title, style = MaterialTheme.typography.titleMedium, color = palette.primaryText)
                                if (note.content.isNotBlank()) {
                                    Text(
                                        text = note.content,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.secondaryText,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
