package com.example.smrithi001.domain.extensibility

/**
 * Architectural seam for future Smriti Core integrations (Laptop bridge, Antigravity, Codex,
 * and semantic memory search). Implementations are intentionally deferred to future phases.
 */
data class AssistantCommand(
    val id: String,
    val rawUtterance: String,
    val targetSystem: String,
    val createdAt: Long
)

data class AssistantResponse(
    val commandId: String,
    val summary: String,
    val succeeded: Boolean
)

interface ExternalMemoryBridge {
    suspend fun isConnected(): Boolean
    suspend fun dispatch(command: AssistantCommand): AssistantResponse
}
