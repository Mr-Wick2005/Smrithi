package com.example.smrithi001.ui.assistant

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.smrithi001.core.TimeUtils
import com.example.smrithi001.data.remote.AssistantAnswer
import com.example.smrithi001.data.remote.AssistantQueryService
import com.example.smrithi001.domain.model.Task
import com.example.smrithi001.domain.model.TaskStatus
import com.example.smrithi001.domain.repository.NoteRepository
import com.example.smrithi001.domain.repository.TaskRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.IOException
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

data class AssistantTurn(
    val id: Int,
    val question: String,
    val answer: String,
    val suggestion: String? = null
)

data class AssistantUiState(
    val question: String = "",
    val turns: List<AssistantTurn> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null,
    val isConfigured: Boolean = true
)

class AssistantViewModel(
    private val taskRepository: TaskRepository,
    private val noteRepository: NoteRepository,
    private val assistantService: AssistantQueryService
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        AssistantUiState(isConfigured = assistantService.isConfigured())
    )
    val uiState: StateFlow<AssistantUiState> = _uiState

    private var nextTurnId = 1

    fun onQuestionChange(value: String) {
        _uiState.update { it.copy(question = value) }
    }

    fun dismissError() {
        _uiState.update { it.copy(error = null) }
    }

    fun send() {
        val current = _uiState.value
        val question = current.question.trim()
        if (question.isEmpty() || current.isLoading) return
        _uiState.update { it.copy(question = "", isLoading = true, error = null) }
        viewModelScope.launch {
            val result = runCatching {
                val zone = ZoneId.systemDefault()
                assistantService.ask(
                    question = question,
                    context = buildContext(zone),
                    currentDateTime = DateTimeFormatter.ISO_OFFSET_DATE_TIME
                        .format(Instant.now().atZone(zone)),
                    timezone = zone.id
                )
            }
            result.fold(
                onSuccess = { answer: AssistantAnswer ->
                    val turn = AssistantTurn(
                        id = nextTurnId++,
                        question = question,
                        answer = answer.answer,
                        suggestion = answer.suggestion
                    )
                    _uiState.update {
                        it.copy(isLoading = false, turns = it.turns + turn)
                    }
                },
                onFailure = { e ->
                    _uiState.update { it.copy(isLoading = false, error = friendlyError(e)) }
                }
            )
        }
    }

    private fun friendlyError(e: Throwable): String = when {
        e.message?.contains("not configured", ignoreCase = true) == true ->
            "The assistant service is not configured yet. Please try again later."
        e is IOException || e.message?.contains("failed", ignoreCase = true) == true ->
            "Could not reach the assistant. Check your connection and try again."
        else -> e.message?.takeIf { it.isNotBlank() } ?: "Something went wrong. Please try again."
    }

    /**
     * Builds a plain-text snapshot of the user's REAL reminders and notes so answers are
     * grounded in Smrithi data instead of model guesses.
     */
    private suspend fun buildContext(zone: ZoneId): String {
        val now = System.currentTimeMillis()
        val today = LocalDate.now(zone)
        val tasks = taskRepository.getAllTasks().first()
        val notes = noteRepository.getAllNotes().first()
        val dateFormat = DateTimeFormatter.ofPattern("MMM d, h:mm a", Locale.getDefault())

        fun bucketOf(t: Task): String = when {
            t.status == TaskStatus.DONE -> "DONE"
            t.status == TaskStatus.SNOOZED -> "SNOOZED"
            t.scheduledDateTimeMillis < now -> "OVERDUE"
            TimeUtils.isSameLocalDate(t.scheduledDateTimeMillis, today, zone) -> "TODAY"
            else -> "UPCOMING"
        }

        val activeTasks = tasks
            .filter { it.status != TaskStatus.ARCHIVED }
            .sortedBy { it.scheduledDateTimeMillis }

        val taskLines = activeTasks.take(60).map { t ->
            val whenLabel = Instant.ofEpochMilli(t.scheduledDateTimeMillis)
                .atZone(zone).format(dateFormat)
            buildString {
                append("- [${bucketOf(t)}] ${t.title} — $whenLabel, priority ${t.priority.name.lowercase()}")
                if (t.description.isNotBlank() && t.description != t.title) {
                    append(" | details: ${t.description.take(120)}")
                }
            }
        }

        val noteLines = notes.take(40).map { n ->
            val content = n.content.replace('\n', ' ').take(280)
            if (content.isNotBlank()) "- ${n.title}: $content" else "- ${n.title}"
        }

        return buildString {
            append("REMINDERS (").append(activeTasks.size).append(" total):\n")
            append(taskLines.joinToString("\n").ifEmpty { "(none)" })
            append("\n\nNOTES (").append(notes.size).append(" total):\n")
            append(noteLines.joinToString("\n").ifEmpty { "(none)" })
        }
    }
}
