package com.example.smrithi001.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

data class AssistantAnswer(
    val answer: String,
    val suggestion: String?
)

/**
 * Calls the server-side Supabase Edge Function `assistant-query`, which holds the Gemini
 * API key. The Gemini secret never exists in the Android client.
 */
interface AssistantQueryService {
    fun isConfigured(): Boolean
    suspend fun ask(
        question: String,
        context: String,
        currentDateTime: String,
        timezone: String
    ): AssistantAnswer
}

class SupabaseAssistantService(
    private val supabaseUrl: String,
    private val publishableKey: String,
    private val functionName: String = "assistant-query"
) : AssistantQueryService {

    override fun isConfigured(): Boolean =
        supabaseUrl.isNotBlank() &&
            !supabaseUrl.startsWith("YOUR_") &&
            publishableKey.isNotBlank() &&
            !publishableKey.startsWith("YOUR_")

    override suspend fun ask(
        question: String,
        context: String,
        currentDateTime: String,
        timezone: String
    ): AssistantAnswer {
        if (!isConfigured()) {
            throw IllegalStateException("Assistant service is not configured")
        }
        return withContext(Dispatchers.IO) {
            val endpoint = URL("${supabaseUrl.trimEnd('/')}/functions/v1/$functionName")
            val conn = (endpoint.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 5_000
                readTimeout = 30_000
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("apikey", publishableKey)
                setRequestProperty("Authorization", "Bearer $publishableKey")
            }
            try {
                val payload = JSONObject().apply {
                    put("question", question)
                    put("context", context)
                    put("currentDateTime", currentDateTime)
                    put("timezone", timezone)
                }
                OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
                    writer.write(payload.toString())
                    writer.flush()
                }
                val code = conn.responseCode
                val body = (if (code in 200..299) conn.inputStream else conn.errorStream)
                    ?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                    .orEmpty()
                if (code !in 200..299) {
                    throw java.io.IOException("Assistant request failed ($code)")
                }
                val root = JSONObject(body)
                if (root.has("error")) {
                    throw IllegalStateException(root.optString("error", "Assistant unavailable"))
                }
                val answer = root.optString("answer", "").trim()
                if (answer.isEmpty()) {
                    throw IllegalStateException("Assistant returned no answer")
                }
                val suggestion = root.optString("suggestion", "").trim().ifEmpty { null }
                AssistantAnswer(answer = answer, suggestion = suggestion)
            } finally {
                conn.disconnect()
            }
        }
    }
}
