package com.example.smrithi001.ui.assistant

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.smrithi001.ui.AppViewModelProvider
import com.example.smrithi001.ui.theme.SmritiRadius
import com.example.smrithi001.ui.theme.SmritiSpacing
import com.example.smrithi001.ui.theme.SmritiTheme

@Composable
fun AssistantScreen(
    onBack: () -> Unit,
    viewModel: AssistantViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val palette = SmritiTheme.palette
    val listState = rememberLazyListState()

    LaunchedEffect(state.turns.size, state.isLoading) {
        val count = listState.layoutInfo.totalItemsCount
        if (count > 0) listState.animateScrollToItem(count - 1)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        palette.background,
                        palette.background,
                        palette.primary.copy(alpha = 0.06f)
                    )
                )
            )
            .imePadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = SmritiSpacing.sm, vertical = SmritiSpacing.md),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = palette.primaryText
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Assistant",
                    style = MaterialTheme.typography.titleLarge,
                    color = palette.primaryText
                )
                Text(
                    text = "Grounded in your reminders & notes",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.secondaryText
                )
            }
            Icon(
                Icons.Filled.AutoAwesome,
                contentDescription = null,
                tint = palette.primary
            )
        }

        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(
                horizontal = SmritiSpacing.lg,
                vertical = SmritiSpacing.md
            ),
            verticalArrangement = Arrangement.spacedBy(SmritiSpacing.md)
        ) {
            if (state.turns.isEmpty() && !state.isLoading) {
                item(key = "empty") {
                    AssistantEmptyState(
                        onPickSuggestion = { viewModel.onQuestionChange(it) }
                    )
                }
            }
            state.turns.forEach { turn ->
                item(key = "q_${turn.id}") { QuestionBubble(turn.question) }
                item(key = "a_${turn.id}") {
                    AnswerCard(
                        turn = turn,
                        onUseSuggestion = { viewModel.onQuestionChange(it) }
                    )
                }
            }
            if (state.isLoading) {
                item(key = "thinking") { ThinkingIndicator() }
            }
        }

        state.error?.let { message ->
            Surface(
                shape = RoundedCornerShape(SmritiRadius.sm),
                color = palette.danger.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, palette.danger.copy(alpha = 0.5f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = SmritiSpacing.lg, vertical = SmritiSpacing.xs)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(
                        horizontal = SmritiSpacing.md,
                        vertical = SmritiSpacing.xs
                    )
                ) {
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.primaryText,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = viewModel::dismissError) {
                        Icon(
                            Icons.Filled.Close,
                            contentDescription = "Dismiss",
                            tint = palette.danger,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        Surface(color = palette.surface, border = BorderStroke(1.dp, palette.borderSubtle)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = SmritiSpacing.md, vertical = SmritiSpacing.xs)
            ) {
                TextField(
                    value = state.question,
                    onValueChange = viewModel::onQuestionChange,
                    placeholder = {
                        Text("Ask about your memories...", color = palette.mutedText)
                    },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = { viewModel.send() }),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                        focusedTextColor = palette.primaryText,
                        unfocusedTextColor = palette.primaryText,
                        cursorColor = palette.primary
                    ),
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = viewModel::send,
                    enabled = !state.isLoading && state.question.isNotBlank()
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Send question",
                        tint = if (state.question.isNotBlank()) palette.primary else palette.mutedText
                    )
                }
            }
        }
    }
}

@Composable
private fun AssistantEmptyState(onPickSuggestion: (String) -> Unit) {
    val palette = SmritiTheme.palette
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = SmritiSpacing.xxl, horizontal = SmritiSpacing.lg),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(palette.primary.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.AutoMirrored.Filled.Chat,
                contentDescription = null,
                tint = palette.primary,
                modifier = Modifier.size(28.dp)
            )
        }
        Text(
            text = "Ask Smrithi anything about your day",
            style = MaterialTheme.typography.titleMedium,
            color = palette.primaryText,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = SmritiSpacing.md)
        )
        Text(
            text = "Answers come from your real reminders and notes — never invented.",
            style = MaterialTheme.typography.bodySmall,
            color = palette.secondaryText,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = SmritiSpacing.xs)
        )
        Column(
            verticalArrangement = Arrangement.spacedBy(SmritiSpacing.sm),
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(top = SmritiSpacing.lg)
        ) {
            listOf(
                "What's due today?",
                "What's overdue?",
                "Summarize my recent notes"
            ).forEach { prompt ->
                Surface(
                    shape = RoundedCornerShape(SmritiRadius.pill),
                    color = palette.elevatedSurface,
                    border = BorderStroke(1.dp, palette.borderSubtle),
                    modifier = Modifier.clickable { onPickSuggestion(prompt) }
                ) {
                    Text(
                        text = prompt,
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.secondaryText,
                        modifier = Modifier.padding(
                            horizontal = SmritiSpacing.lg,
                            vertical = SmritiSpacing.sm
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun QuestionBubble(text: String) {
    val palette = SmritiTheme.palette
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
        Surface(
            shape = RoundedCornerShape(SmritiRadius.md),
            color = palette.primary.copy(alpha = 0.22f),
            border = BorderStroke(1.dp, palette.primary.copy(alpha = 0.4f)),
            modifier = Modifier.widthIn(max = 300.dp)
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.primaryText,
                modifier = Modifier.padding(
                    horizontal = SmritiSpacing.lg,
                    vertical = SmritiSpacing.sm
                )
            )
        }
    }
}

@Composable
private fun AnswerCard(
    turn: AssistantTurn,
    onUseSuggestion: (String) -> Unit
) {
    val palette = SmritiTheme.palette
    Surface(
        shape = RoundedCornerShape(SmritiRadius.md),
        color = palette.surface,
        border = BorderStroke(1.dp, palette.borderSubtle),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(SmritiSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(SmritiSpacing.sm)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Filled.AutoAwesome,
                    contentDescription = null,
                    tint = palette.primary,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "SMRITHI",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.primary,
                    modifier = Modifier.padding(start = SmritiSpacing.sm)
                )
            }
            Text(
                text = turn.answer,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.primaryText
            )
            turn.suggestion?.let { suggestion ->
                Surface(
                    shape = RoundedCornerShape(SmritiRadius.pill),
                    color = palette.accent.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.4f)),
                    modifier = Modifier.clickable { onUseSuggestion(suggestion) }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(
                            horizontal = SmritiSpacing.md,
                            vertical = SmritiSpacing.xs
                        )
                    ) {
                        Icon(
                            Icons.Filled.Lightbulb,
                            contentDescription = null,
                            tint = palette.accent,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = suggestion,
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.accent,
                            modifier = Modifier.padding(start = SmritiSpacing.xs)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ThinkingIndicator() {
    val palette = SmritiTheme.palette
    val transition = rememberInfiniteTransition(label = "thinking")
    val alpha by transition.animateFloat(
        initialValue = 0.25f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(600), RepeatMode.Reverse),
        label = "thinkingAlpha"
    )
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.padding(start = SmritiSpacing.sm, vertical = SmritiSpacing.xs)
    ) {
        repeat(3) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(palette.primary.copy(alpha = alpha))
            )
        }
    }
}
