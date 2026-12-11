package com.example.smrithi001.domain.model

data class Note(
    val id: String,
    val title: String,
    val content: String,
    val audioUri: String? = null,
    val transcript: String? = null,
    val tags: List<String> = emptyList(),
    val linkedTaskId: String? = null,
    val createdAt: Long,
    val updatedAt: Long
)
