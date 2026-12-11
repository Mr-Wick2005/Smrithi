package com.example.smrithi001.data.repository

import android.content.Context
import com.example.smrithi001.domain.model.Note
import com.example.smrithi001.domain.model.Task
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

class ExportManager(private val context: Context) {
    fun getAudioDirectory(): File =
        File(context.filesDir, "smriti_audio").apply { if (!exists()) mkdirs() }

    fun calculateAudioStorageBytes(): Long =
        getAudioDirectory().listFiles()?.sumOf { it.length() } ?: 0L

    fun deleteAllAudioFiles(): Int {
        val files = getAudioDirectory().listFiles() ?: return 0
        var count = 0
        files.forEach { if (it.delete()) count++ }
        return count
    }

    fun exportToJsonFile(tasks: List<Task>, notes: List<Note>): File {
        val root = JSONObject().apply {
            put("app", "Smriti")
            put("exportedAt", System.currentTimeMillis())
            put("tasks", JSONArray().apply {
                tasks.forEach { task ->
                    put(JSONObject().apply {
                        put("id", task.id)
                        put("title", task.title)
                        put("description", task.description)
                        put("scheduledDateTimeMillis", task.scheduledDateTimeMillis)
                        put("zoneId", task.zoneId.id)
                        put("priority", task.priority.name)
                        put("status", task.status.name)
                        put("recurrence", task.recurrence.name)
                        put("reminderMode", task.reminderMode.name)
                        put("transcript", task.transcript ?: "")
                        put("audioUri", task.audioUri ?: "")
                        put("createdAt", task.createdAt)
                        put("completedAt", task.completedAt ?: JSONObject.NULL)
                    })
                }
            })
            put("notes", JSONArray().apply {
                notes.forEach { note ->
                    put(JSONObject().apply {
                        put("id", note.id)
                        put("title", note.title)
                        put("content", note.content)
                        put("transcript", note.transcript ?: "")
                        put("audioUri", note.audioUri ?: "")
                        put("tags", JSONArray(note.tags))
                        put("linkedTaskId", note.linkedTaskId ?: JSONObject.NULL)
                        put("createdAt", note.createdAt)
                    })
                }
            })
        }
        val exportDir = File(context.filesDir, "exports").apply { if (!exists()) mkdirs() }
        val file = File(exportDir, "smriti_export_${System.currentTimeMillis()}.json")
        file.writeText(root.toString(2))
        return file
    }
}
