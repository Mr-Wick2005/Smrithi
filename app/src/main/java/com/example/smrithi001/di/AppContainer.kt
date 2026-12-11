package com.example.smrithi001.di

import android.content.Context
import androidx.room.Room
import com.example.smrithi001.BuildConfig
import com.example.smrithi001.alarm.AndroidAlarmScheduler
import com.example.smrithi001.alarm.ReminderScheduler
import com.example.smrithi001.data.local.SmritiDatabase
import com.example.smrithi001.data.remote.AssistantQueryService
import com.example.smrithi001.data.remote.RemoteReminderParserService
import com.example.smrithi001.data.remote.SupabaseAssistantService
import com.example.smrithi001.data.remote.SupabaseEdgeReminderParser
import com.example.smrithi001.data.repository.DataStoreSettingsRepository
import com.example.smrithi001.data.repository.ExportManager
import com.example.smrithi001.data.repository.OfflineNoteRepository
import com.example.smrithi001.data.repository.OfflineTaskRepository
import com.example.smrithi001.data.sync.OfflineFirstReminderSyncService
import com.example.smrithi001.data.sync.ReminderSyncService
import com.example.smrithi001.domain.parser.CompositeReminderParser
import com.example.smrithi001.domain.parser.IntelligentReminderParser
import com.example.smrithi001.domain.parser.ReminderParser
import com.example.smrithi001.domain.repository.NoteRepository
import com.example.smrithi001.domain.repository.SettingsRepository
import com.example.smrithi001.domain.repository.TaskRepository
import com.example.smrithi001.domain.service.ReminderCreator
import com.example.smrithi001.voice.AndroidSpeechRecognitionManager
import com.example.smrithi001.voice.AndroidVoiceManager
import com.example.smrithi001.voice.AudioPlayerManager
import com.example.smrithi001.voice.AudioRecorderManager
import com.example.smrithi001.voice.SpeechRecognitionManager
import com.example.smrithi001.voice.VoiceManager

interface AppContainer {
    val taskRepository: TaskRepository
    val noteRepository: NoteRepository
    val settingsRepository: SettingsRepository
    val reminderScheduler: ReminderScheduler
    val voiceManager: VoiceManager
    val audioRecorderManager: AudioRecorderManager
    val audioPlayerManager: AudioPlayerManager
    val speechRecognitionManager: SpeechRecognitionManager
    val exportManager: ExportManager
    val reminderParser: ReminderParser
    val reminderSyncService: ReminderSyncService
    val reminderCreator: ReminderCreator
    val assistantQueryService: AssistantQueryService
}

class DefaultAppContainer(private val context: Context) : AppContainer {
    private val database: SmritiDatabase by lazy {
        Room.databaseBuilder(context, SmritiDatabase::class.java, "smriti_db")
            .addMigrations(SmritiDatabase.MIGRATION_2_3, SmritiDatabase.MIGRATION_3_4)
            .fallbackToDestructiveMigration(true)
            .build()
    }

    override val taskRepository: TaskRepository by lazy {
        OfflineTaskRepository(database.taskDao())
    }

    override val noteRepository: NoteRepository by lazy {
        OfflineNoteRepository(database.noteDao())
    }

    override val settingsRepository: SettingsRepository by lazy {
        DataStoreSettingsRepository(context)
    }

    override val reminderScheduler: ReminderScheduler by lazy {
        AndroidAlarmScheduler(context, taskRepository)
    }

    override val voiceManager: VoiceManager by lazy {
        AndroidVoiceManager(context)
    }

    override val audioRecorderManager: AudioRecorderManager by lazy {
        AudioRecorderManager(context)
    }

    override val audioPlayerManager: AudioPlayerManager by lazy {
        AudioPlayerManager()
    }

    override val speechRecognitionManager: SpeechRecognitionManager by lazy {
        AndroidSpeechRecognitionManager(context)
    }

    override val exportManager: ExportManager by lazy {
        ExportManager(context)
    }

    override val reminderParser: ReminderParser by lazy {
        val remote: RemoteReminderParserService = SupabaseEdgeReminderParser(
            supabaseUrl = BuildConfig.SUPABASE_URL,
            publishableKey = BuildConfig.SUPABASE_PUBLISHABLE_KEY
        )
        CompositeReminderParser(
            remoteParser = remote,
            localFallback = IntelligentReminderParser()
        )
    }

    override val reminderSyncService: ReminderSyncService by lazy {
        OfflineFirstReminderSyncService(
            taskRepository = taskRepository,
            supabaseUrl = BuildConfig.SUPABASE_URL,
            supabasePublishableKey = BuildConfig.SUPABASE_PUBLISHABLE_KEY
        )
    }

    override val reminderCreator: ReminderCreator by lazy {
        ReminderCreator(
            taskRepository = taskRepository,
            settingsRepository = settingsRepository,
            reminderScheduler = reminderScheduler,
            reminderSyncService = reminderSyncService
        )
    }

    override val assistantQueryService: AssistantQueryService by lazy {
        SupabaseAssistantService(
            supabaseUrl = BuildConfig.SUPABASE_URL,
            publishableKey = BuildConfig.SUPABASE_PUBLISHABLE_KEY
        )
    }
}
