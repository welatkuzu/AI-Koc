package com.wlt.ai_koc.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

object GeminiCoachService {

    suspend fun generateCoachingResponse(
        apiKey: String,
        modelId: String,
        studentContextSummary: String,
        userPrompt: String
    ): Result<String> = withContext(Dispatchers.IO) {
        val cleanKey = apiKey.trim()
        val cleanModel = modelId.trim().ifEmpty { "gemini-4-hydrogen" }
        val cleanPrompt = userPrompt.trim()

        if (cleanKey.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("Lütfen önce Gemini API anahtarını gir ve kaydet."))
        }
        if (cleanPrompt.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("Lütfen koça sormak istediğin soruyu veya isteği yaz."))
        }

        var connection: HttpURLConnection? = null
        try {
            val encodedKey = URLEncoder.encode(cleanKey, "UTF-8")
            val endpoint =
                "https://generativelanguage.googleapis.com/v1beta/models/$cleanModel:generateContent?key=$encodedKey"
            val url = URL(endpoint)

            connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 20_000
                readTimeout = 30_000
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                setRequestProperty("Accept", "application/json")
            }

            val fullPrompt = buildString {
                appendLine("Sen Türkiye'deki sınavlara (YKS, LGS, KPSS vb.) hazırlanan öğrenciler için çalışan samimi, net ve uygulanabilir bir AI çalışma koçusun.")
                appendLine("Cevaplarını Türkçe, kısa maddeler ve somut adımlarla ver.")
                if (studentContextSummary.isNotBlank()) {
                    appendLine()
                    appendLine("--- Öğrenci Güncel Durum Özeti ---")
                    appendLine(studentContextSummary.trim())
                }
                appendLine()
                appendLine("--- Öğrenci İsteği ---")
                appendLine(cleanPrompt)
            }

            val payload = JSONObject().apply {
                put(
                    "contents",
                    JSONArray().apply {
                        put(
                            JSONObject().apply {
                                put(
                                    "parts",
                                    JSONArray().apply {
                                        put(JSONObject().put("text", fullPrompt))
                                    }
                                )
                            }
                        )
                    }
                )
            }

            OutputStreamWriter(connection.outputStream, Charsets.UTF_8).use { writer ->
                writer.write(payload.toString())
                writer.flush()
            }

            val responseCode = connection.responseCode
            val stream = if (responseCode in 200..299) {
                connection.inputStream
            } else {
                connection.errorStream
            }

            val rawResponse = stream?.let { inputStream ->
                BufferedReader(InputStreamReader(inputStream, Charsets.UTF_8)).use { reader ->
                    reader.readText()
                }
            }.orEmpty()

            if (responseCode !in 200..299) {
                val apiErrorMessage = runCatching {
                    JSONObject(rawResponse).optJSONObject("error")?.optString("message")
                }.getOrNull()
                val detail = apiErrorMessage?.takeIf { it.isNotBlank() } ?: "HTTP $responseCode"
                return@withContext Result.failure(RuntimeException("Gemini API hatası: $detail"))
            }

            val jsonResponse = JSONObject(rawResponse)
            val candidates = jsonResponse.optJSONArray("candidates")
            val firstCandidate = candidates?.optJSONObject(0)
            val parts = firstCandidate?.optJSONObject("content")?.optJSONArray("parts")

            val textBuilder = StringBuilder()
            if (parts != null) {
                for (i in 0 until parts.length()) {
                    val partText = parts.optJSONObject(i)?.optString("text").orEmpty()
                    if (partText.isNotBlank()) {
                        if (textBuilder.isNotEmpty()) textBuilder.append("\n")
                        textBuilder.append(partText)
                    }
                }
            }

            val resultText = textBuilder.toString().trim()
            if (resultText.isEmpty()) {
                Result.failure(RuntimeException("Modelden boş yanıt döndü."))
            } else {
                Result.success(resultText)
            }
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            connection?.disconnect()
        }
    }
}