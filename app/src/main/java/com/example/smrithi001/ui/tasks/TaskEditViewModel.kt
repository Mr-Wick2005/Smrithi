package com.example.smrithi001.ui.tasks

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.smrithi001.alarm.ReminderScheduler
import com.example.smrithi001.domain.model.Recurrence
import com.example.smrithi001.domain.model.ReminderMode
import com.example.smrithi001.domain.model.Task
import com.example.smrithi001.domain.model.TaskPriority
import com.example.smrithi001.domain.model.TaskStatus
import com.example.smrithi001.domain.repository.TaskRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.ZoneId
import java.util.UUID

data class TaskEditUiState(
    val id: String = UUID.randomUUID().toString(),
    val title: String = "",
    val description: String = "",
    val scheduledDateTimeMillis: Long = System.currentTimeMillis() + 3_600_000L,
    val zoneId: ZoneId = ZoneId.systemDefault(),
    val priority: TaskPriority = TaskPriority.MEDIUM,
    val status: TaskStatus = TaskStatus.PENDING,
    val recurrence: Recurrence = Recurrence.NONE,
    val reminderMode: ReminderMode = ReminderMode.COMBINATION,
    val escalationDelaySeconds: Long = 300L,
    val snoozeMinutes: Int = 10,
    val audioUri: String? = null,
    val transcript: String? = null,
    val callAttention: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val isNew: Boolean = true,
    val saveCompleted: Boolean = false
)

class TaskEditViewModel(
    private val taskRepository: TaskRepository,
    private val reminderScheduler: ReminderScheduler
) : ViewModel() {
    private val _uiState = MutableStateFlow(TaskEditUiState())
    val uiState: StateFlow<TaskEditUiState> = _uiState.asStateFlow()

    fun loadTask(taskId: String?) {
        if (taskId == null) return
        viewModelScope.launch {
            val task = taskRepository.getTaskById(taskId)
            if (task != null) {
                _uiState.update {
                    it.copy(
                        id = task.id,
                        title = task.title,
                        description = task.description,
                        scheduledDateTimeMillis = task.scheduledDateTimeMillis,
                        zoneId = task.zoneId,
                        priority = task.priority,
                        status = task.status,
                        recurrence = task.recurrence,
                        reminderMode = task.reminderMode,
                        escalationDelaySeconds = task.escalationDelaySeconds,
                        snoozeMinutes = task.snoozeMinutes,
                        audioUri = task.audioUri,
                        transcript = task.transcript,
                        callAttention = task.callAttention,
                        createdAt = task.createdAt,
                        isNew = false
                    )
                }
            }
        }
    }

    fun updateTitle(title: String) = _uiState.update { it.copy(title = title) }
    fun updateDescription(desc: String) = _uiState.update { it.copy(description = desc) }
    fun updateScheduledTime(millis: Long) = _uiState.update { it.copy(scheduledDateTimeMillis = millis) }
    fun updatePriority(priority: TaskPriority) = _uiState.update { it.copy(priority = priority) }
    fun updateReminderMode(mode: ReminderMode) = _uiState.update { it.copy(reminderMode = mode) }
    fun updateRecurrence(recurrence: Recurrence) = _uiState.update { it.copy(recurrence = recurrence) }
    fun updateCallAttention(enabled: Boolean) = _uiState.update { it.copy(callAttention = enabled) }

    fun saveTask() {
        val current = _uiState.value
        if (current.title.isBlank()) return
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val task = Task(
                id = current.id,
                title = current.title.trim(),
                description = current.description.trim(),
                scheduledDateTimeMillis = current.scheduledDateTimeMillis,
                zoneId = current.zoneId,
                priority = current.priority,
                status = if (current.isNew) TaskStatus.PENDING else current.status,
                recurrence = current.recurrence,
                reminderMode = current.reminderMode,
                escalationDelaySeconds = current.escalationDelaySeconds,
                snoozeMinutes = current.snoozeMinutes,
                audioUri = current.audioUri,
                transcript = current.transcript,
                callAttention = current.callAttention,
                createdAt = current.createdAt,
                updatedAt = now
            )
            if (current.isNew) {
                taskRepository.insertTask(task)
            } else {
                taskRepository.updateTask(task)
            }
            if (task.isActiveReminder) {
                reminderScheduler.reschedule(task)
            }
            _uiState.update { it.copy(saveCompleted = true) }
        }
    }
}
