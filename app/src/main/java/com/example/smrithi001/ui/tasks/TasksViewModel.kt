package com.example.smrithi001.ui.tasks

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.smrithi001.alarm.ReminderScheduler
import com.example.smrithi001.core.TimeUtils
import com.example.smrithi001.domain.model.Note
import com.example.smrithi001.domain.model.Recurrence
import com.example.smrithi001.domain.model.ReminderMode
import com.example.smrithi001.domain.model.Task
import com.example.smrithi001.domain.model.TaskPriority
import com.example.smrithi001.domain.model.TaskStatus
import com.example.smrithi001.domain.repository.NoteRepository
import com.example.smrithi001.domain.repository.TaskRepository
import com.example.smrithi001.voice.AudioPlayerManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.ZoneId
import java.util.UUID

enum class TasksTab { ACTIVE, COMPLETED, ARCHIVED, NOTES }

data class TasksUiState(
    val selectedTab: TasksTab = TasksTab.ACTIVE,
    val tasks: List<Task> = emptyList(),
    val notes: List<Note> = emptyList(),
    val playingPath: String? = null
)

class TasksViewModel(
    private val taskRepository: TaskRepository,
    private val noteRepository: NoteRepository,
    private val reminderScheduler: ReminderScheduler,
    private val audioPlayerManager: AudioPlayerManager
) : ViewModel() {

    private val selectedTab = MutableStateFlow(TasksTab.ACTIVE)

    val uiState: StateFlow<TasksUiState> = combine(
        selectedTab,
        taskRepository.getAllTasks(),
        noteRepository.getAllNotes(),
        audioPlayerManager.activePath
    ) { tab, allTasks, allNotes, activePath ->
        val filteredTasks = when (tab) {
            TasksTab.ACTIVE -> allTasks.filter { it.isActiveReminder || it.status == TaskStatus.MISSED }
            TasksTab.COMPLETED -> allTasks.filter { it.status == TaskStatus.DONE || it.status == TaskStatus.SKIPPED }
            TasksTab.ARCHIVED -> allTasks.filter { it.status == TaskStatus.ARCHIVED }
            TasksTab.NOTES -> emptyList()
        }
        TasksUiState(
            selectedTab = tab,
            tasks = filteredTasks,
            notes = allNotes,
            playingPath = activePath
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), TasksUiState())

    fun selectTab(tab: TasksTab) {
        selectedTab.value = tab
    }

    fun toggleTaskDone(task: Task) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            if (task.status == TaskStatus.DONE) {
                val reopened = task.copy(status = TaskStatus.PENDING, completedAt = null, updatedAt = now)
                taskRepository.updateTask(reopened)
                reminderScheduler.schedule(reopened)
            } else {
                reminderScheduler.cancel(task.id)
                val next = TimeUtils.getNextOccurrence(
                    task.scheduledDateTimeMillis,
                    task.zoneId,
                    task.recurrence,
                    task.customIntervalDays
                )
                val updated = if (next != null) {
                    task.copy(status = TaskStatus.PENDING, scheduledDateTimeMillis = next, updatedAt = now)
                } else {
                    task.copy(status = TaskStatus.DONE, completedAt = now, updatedAt = now)
                }
                taskRepository.updateTask(updated)
                if (next != null) reminderScheduler.schedule(updated)
            }
        }
    }

    fun archiveTask(task: Task) {
        viewModelScope.launch {
            reminderScheduler.cancel(task.id)
            taskRepository.updateTask(task.copy(status = TaskStatus.ARCHIVED, updatedAt = System.currentTimeMillis()))
        }
    }

    fun duplicateTask(task: Task) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val copy = task.copy(
                id = UUID.randomUUID().toString(),
                title = "${task.title} (Copy)",
                status = TaskStatus.PENDING,
                completedAt = null,
                createdAt = now,
                updatedAt = now
            )
            taskRepository.insertTask(copy)
            reminderScheduler.schedule(copy)
        }
    }

    fun deleteTask(task: Task) {
        viewModelScope.launch {
            reminderScheduler.cancel(task.id)
            taskRepository.deleteTask(task)
        }
    }

    fun convertNoteToReminder(note: Note, scheduledMillis: Long) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val taskId = UUID.randomUUID().toString()
            val task = Task(
                id = taskId,
                title = note.title,
                description = note.content,
                scheduledDateTimeMillis = scheduledMillis,
                zoneId = ZoneId.systemDefault(),
                priority = TaskPriority.MEDIUM,
                status = TaskStatus.PENDING,
                recurrence = Recurrence.NONE,
                reminderMode = if (note.audioUri != null) ReminderMode.ORIGINAL_VOICE else ReminderMode.COMBINATION,
                escalationDelaySeconds = 300L,
                snoozeMinutes = 10,
                audioUri = note.audioUri,
                transcript = note.transcript,
                callAttention = false,
                createdAt = now,
                updatedAt = now
            )
            taskRepository.insertTask(task)
            reminderScheduler.schedule(task)
            noteRepository.updateNote(note.copy(linkedTaskId = taskId, updatedAt = now))
        }
    }

    fun deleteNote(note: Note) {
        viewModelScope.launch {
            noteRepository.deleteNote(note)
        }
    }

    fun toggleAudio(path: String) {
        if (audioPlayerManager.activePath.value == path && audioPlayerManager.isPlaying.value) {
            audioPlayerManager.stop()
        } else {
            audioPlayerManager.play(path, asAlarm = false)
        }
    }
}
