package com.example.smrithi001.ui

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.smrithi001.SmritiApplication
import com.example.smrithi001.ui.assistant.AssistantViewModel
import com.example.smrithi001.ui.capture.CaptureViewModel
import com.example.smrithi001.ui.capture.QuickCaptureViewModel
import com.example.smrithi001.ui.home.HomeViewModel
import com.example.smrithi001.ui.settings.SettingsViewModel
import com.example.smrithi001.ui.tasks.TaskEditViewModel
import com.example.smrithi001.ui.tasks.TasksViewModel

object AppViewModelProvider {
    val Factory = viewModelFactory {
        initializer {
            val c = smritiApplication().container
            HomeViewModel(c.taskRepository, c.noteRepository, c.reminderScheduler)
        }
        initializer {
            val c = smritiApplication().container
            AssistantViewModel(c.taskRepository, c.noteRepository, c.assistantQueryService)
        }
        initializer {
            val c = smritiApplication().container
            TasksViewModel(c.taskRepository, c.noteRepository, c.reminderScheduler, c.audioPlayerManager)
        }
        initializer {
            val c = smritiApplication().container
            TaskEditViewModel(c.taskRepository, c.reminderScheduler)
        }
        initializer {
            val c = smritiApplication().container
            CaptureViewModel(
                c.taskRepository,
                c.noteRepository,
                c.settingsRepository,
                c.reminderScheduler,
                c.audioRecorderManager,
                c.audioPlayerManager,
                c.speechRecognitionManager,
                c.reminderParser,
                c.reminderSyncService,
                c.reminderCreator
            )
        }
        initializer {
            val c = smritiApplication().container
            QuickCaptureViewModel(
                c.speechRecognitionManager,
                c.reminderParser,
                c.reminderCreator
            )
        }
        initializer {
            val c = smritiApplication().container
            SettingsViewModel(
                c.settingsRepository,
                c.taskRepository,
                c.noteRepository,
                c.exportManager,
                c.voiceManager
            )
        }
    }
}

fun CreationExtras.smritiApplication(): SmritiApplication =
    (this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as SmritiApplication)
