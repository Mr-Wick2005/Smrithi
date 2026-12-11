package com.example.smrithi001.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.smrithi001.domain.model.Note

@Entity(tableName = "notes")
data class NoteEntity(
    @PrimaryKey val id: String,
    val title: String,
    val content: String,
    val audioUri: String? = null,
    val transcript: String? = null,
    val tagsCsv: String = "",
    val linkedTaskId: String? = null,
    val createdAt: Long,
    val updatedAt: Long
)

fun NoteEntity.toDomain() = Note(
    id = id,
    title = title,
    content = content,
    audioUri = audioUri,
    transcript = transcript,
    tags = tagsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() },
    linkedTaskId = linkedTaskId,
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun Note.toEntity() = NoteEntity(
    id = id,
    title = title,
    content = content,
    audioUri = audioUri,
    transcript = transcript,
    tagsCsv = tags.joinToString(","),
    linkedTaskId = linkedTaskId,
    createdAt = createdAt,
    updatedAt = updatedAt
)
