package com.rudroid.notegenius.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

class GeminiSummaryService {

    suspend fun summarize(
        content: String,
        apiKey: String?
    ): Result<String> = withContext(Dispatchers.IO) {
        if (content.isBlank()) {
            return@withContext Result.failure(
                IllegalArgumentException("Add note content first.")
            )
        }

        if (apiKey.isNullOrBlank()) {
            return@withContext Result.success(localSummary(content))
        }

        runCatching {
            val endpoint =
                "https://generativelanguage.googleapis.com/v1beta/models/gemini-1.5-flash-latest:generateContent?key=$apiKey"

            val body = JSONObject()
                .put(
                    "contents",
                    JSONArray().put(
                        JSONObject().put(
                            "parts",
                            JSONArray().put(
                                JSONObject().put(
                                    "text",
                                    "Summarize this note in 4 concise bullet points:\n$content"
                                )
                            )
                        )
                    )
                )
                .toString()

            val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                setRequestProperty("Content-Type", "application/json")
                doOutput = true
            }

            connection.outputStream.use { output ->
                output.write(body.toByteArray())
            }

            val response = connection.inputStream
                .bufferedReader()
                .use { it.readText() }

            JSONObject(response)
                .getJSONArray("candidates")
                .getJSONObject(0)
                .getJSONObject("content")
                .getJSONArray("parts")
                .getJSONObject(0)
                .getString("text")
        }.recover {
            localSummary(content)
        }
    }

    private fun localSummary(content: String): String {
        val sentences = content
            .split(Regex("(?<=[.!?])\\s+"))
            .map { it.trim() }
            .filter { it.isNotBlank() }

        return sentences
            .take(4)
            .joinToString("\n") { "- $it" }
            .ifBlank {
                "- ${content.take(220)}"
            }
    }
}