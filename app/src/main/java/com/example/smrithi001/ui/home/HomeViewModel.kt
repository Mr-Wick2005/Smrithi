package com.example.smrithi001.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.smrithi001.alarm.ReminderScheduler
import com.example.smrithi001.core.TimeUtils
import com.example.smrithi001.domain.model.Note
import com.example.smrithi001.domain.model.Task
import com.example.smrithi001.domain.model.TaskPriority
import com.example.smrithi001.domain.model.TaskStatus
import com.example.smrithi001.domain.repository.NoteRepository
import com.example.smrithi001.domain.repository.TaskRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

data class HomeUiState(
    val greeting: String = TimeUtils.greetingForHour(),
    val dateLabel: String = LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, MMMM d", Locale.getDefault())),
    val completedTodayCount: Int = 0,
    val totalTodayCount: Int = 0,
    val upNextTask: Task? = null,
    val overdueTasks: List<Task> = emptyList(),
    val todayTasks: List<Task> = emptyList(),
    val importantReminders: List<Task> = emptyList(),
    val recentNotes: List<Note> = emptyList()
)

class HomeViewModel(
    private val taskRepository: TaskRepository,
    private val noteRepository: NoteRepository,
    private val reminderScheduler: ReminderScheduler
) : ViewModel() {

    val uiState: StateFlow<HomeUiState> = combine(
        taskRepository.getAllTasks(),
        noteRepository.getAllNotes()
    ) { tasks, notes ->
        val now = System.currentTimeMillis()
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)

        val activeTasks = tasks.filter { it.isActiveReminder }.sortedBy { it.scheduledDateTimeMillis }
        val overdue = activeTasks.filter { it.scheduledDateTimeMillis < now }
        val upcoming = activeTasks.filter { it.scheduledDateTimeMillis >= now }
        val upNext = upcoming.firstOrNull() ?: overdue.firstOrNull()

        val todayAll = tasks.filter {
            it.status != TaskStatus.ARCHIVED && TimeUtils.isSameLocalDate(it.scheduledDateTimeMillis, today, zone)
        }
        val completedToday = todayAll.count { it.status == TaskStatus.DONE }
        val todayPending = activeTasks.filter {
            TimeUtils.isSameLocalDate(it.scheduledDateTimeMillis, today, zone) && it.id != upNext?.id
        }
        val important = activeTasks.filter {
            (it.priority == TaskPriority.HIGH || it.priority == TaskPriority.URGENT || it.callAttention) &&
                it.id != upNext?.id
        }.take(4)

        HomeUiState(
            greeting = TimeUtils.greetingForHour(),
            dateLabel = today.format(DateTimeFormatter.ofPattern("EEEE, MMMM d", Locale.getDefault())),
            completedTodayCount = completedToday,
            totalTodayCount = todayAll.size,
            upNextTask = upNext,
            overdueTasks = overdue.filter { it.id != upNext?.id }.take(5),
            todayTasks = todayPending,
            importantReminders = important,
            recentNotes = notes.take(3)
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = HomeUiState()
    )

    fun completeTask(task: Task) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            reminderScheduler.cancel(task.id)
            val nextMillis = TimeUtils.getNextOccurrence(
                task.scheduledDateTimeMillis,
                task.zoneId,
                task.recurrence
            )
            val updatedTask = if (nextMillis != null) {
                task.copy(
                    status = TaskStatus.PENDING,
                    scheduledDateTimeMillis = nextMillis,
                    updatedAt = now
                )
            } else {
                task.copy(
                    status = TaskStatus.DONE,
                    completedAt = now,
                    updatedAt = now
                )
            }
            taskRepository.updateTask(updatedTask)
            if (nextMillis != null) {
                reminderScheduler.schedule(updatedTask)
            }
        }
    }
}
