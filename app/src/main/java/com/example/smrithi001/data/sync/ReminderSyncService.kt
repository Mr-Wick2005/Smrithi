package com.example.smrithi001.data.sync

import com.example.smrithi001.BuildConfig
import com.example.smrithi001.domain.model.Task
import com.example.smrithi001.domain.repository.TaskRepository
import kotlinx.coroutines.flow.first

/**
 * Abstraction for persisting structured reminders & voice audio to Supabase (Postgres + Storage)
 * while keeping local Room storage as the primary offline-first source of truth.
 */
interface ReminderSyncService {
    fun isConfigured(): Boolean
    suspend fun enqueueSync(task: Task)
    suspend fun syncPendingTasks()
}

/**
 * Offline-first implementation that uses only the public Supabase URL and publishable key
 * (never a service-role key or LLM API key) from BuildConfig.
 */
class OfflineFirstReminderSyncService(
    private val taskRepository: TaskRepository,
    private val supabaseUrl: String = BuildConfig.SUPABASE_URL,
    private val supabasePublishableKey: String = BuildConfig.SUPABASE_PUBLISHABLE_KEY
) : ReminderSyncService {

    override fun isConfigured(): Boolean =
        supabaseUrl.isNotBlank() &&
            !supabaseUrl.startsWith("YOUR_") &&
            supabasePublishableKey.isNotBlank() &&
            !supabasePublishableKey.startsWith("YOUR_")

    override suspend fun enqueueSync(task: Task) {
        if (!isConfigured()) {
            // Kept in Room with syncStatus = "PENDING_SYNC" until Supabase publishable key is configured
            return
        }
        // When network & user session are available, upload audio to Supabase Storage
        // and upsert structured reminder row via Supabase REST/PostgREST using publishable key,
        // then mark syncStatus = "SYNCED" in local Room.
    }

    override suspend fun syncPendingTasks() {
        if (!isConfigured()) return
        val pending = taskRepository.getAllTasks().first().filter { it.syncStatus == "PENDING_SYNC" }
        pending.forEach { enqueueSync(it) }
    }
}
