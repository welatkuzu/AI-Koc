package com.wlt.ai_koc.ui.screens

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.wlt.ai_koc.remote.GeminiCoachService
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GeminiCoachScreen(
    modifier: Modifier = Modifier,
    studentContextSummary: String = ""
) {
    val context = LocalContext.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val coroutineScope = rememberCoroutineScope()

    val prefs = remember {
        context.getSharedPreferences("ai_koc_gemini_prefs", Context.MODE_PRIVATE)
    }

    val modelOptions = remember {
        listOf(
            "gemini-3.5-flash-lite" to "Gemini 3.5 Flash-Lite",
            "gemini-3.8-flash" to "Gemini 3.8 Flash",
            "gemini-4-hydrogen" to "Gemini 4 Hydrogen"
        )
    }

    var apiKeyInput by remember {
        mutableStateOf(prefs.getString("gemini_api_key", "") ?: "")
    }
    var selectedModel by remember {
        mutableStateOf(prefs.getString("gemini_model", "gemini-3.5-flash-lite") ?: "gemini-3.5-flash-lite")
    }
    var showApiKey by remember { mutableStateOf(false) }

    val quickPrompts = remember {
        listOf(
            "Bugün için gerçekçi bir çalışma ve soru planı çıkar.",
            "Netlerimi artırmak için öncelik vermem gereken konuları sırala.",
            "Odak süremi korumak ve tekrar yapmak için kısa bir strateji ver."
        )
    }

    var promptText by remember {
        mutableStateOf("Mevcut çalışma durumuma göre bu hafta nasıl bir yol izlemeliyim?")
    }
    var lastSentPrompt by remember { mutableStateOf("") }
    var responseText by remember { mutableStateOf("") }
    var statusMessage by remember { mutableStateOf("") }
    var isError by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }

    fun sendPromptToGemini() {
        val trimmedPrompt = promptText.trim()
        val activeKey = apiKeyInput.trim()

        if (activeKey.isEmpty()) {
            isError = true
            statusMessage = "Önce geçerli bir Gemini API anahtarı gir ve kaydet."
            return
        }
        if (trimmedPrompt.isEmpty() || isLoading) return

        prefs.edit()
            .putString("gemini_api_key", activeKey)
            .putString("gemini_model", selectedModel)
            .apply()

        lastSentPrompt = trimmedPrompt
        promptText = ""
        isLoading = true
        isError = false
        statusMessage = ""
        keyboardController?.hide()

        coroutineScope.launch {
            val result = GeminiCoachService.generateCoachingResponse(
                apiKey = activeKey,
                modelId = selectedModel,
                studentContextSummary = studentContextSummary,
                userPrompt = trimmedPrompt
            )
            isLoading = false
            result.fold(
                onSuccess = { reply ->
                    responseText = reply
                    isError = false
                },
                onFailure = { throwable ->
                    isError = true
                    statusMessage = throwable.message ?: "Gemini isteği sırasında bir hata oluştu."
                }
            )
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Gemini AI Koç",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Gemini API anahtarını bağla; çalışma verilerine göre plan, taktik ve konu tavsiyesi al.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Gemini API Bağlantısı",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    TextButton(onClick = { showApiKey = !showApiKey }) {
                        Text(if (showApiKey) "Gizle" else "Göster")
                    }
                }

                OutlinedTextField(
                    value = apiKeyInput,
                    onValueChange = {
                        apiKeyInput = it
                        statusMessage = ""
                        isError = false
                    },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text("Gemini API Key") },
                    visualTransformation = if (showApiKey) {
                        VisualTransformation.None
                    } else {
                        PasswordVisualTransformation()
                    }
                )

                Text(
                    text = "Model Seçimi",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    modelOptions.forEach { (modelId, modelLabel) ->
                        FilterChip(
                            selected = selectedModel == modelId,
                            onClick = {
                                selectedModel = modelId
                                prefs.edit().putString("gemini_model", modelId).apply()
                                statusMessage = ""
                                isError = false
                            },
                            label = { Text(modelLabel) }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            val cleanKey = apiKeyInput.trim()
                            prefs.edit()
                                .putString("gemini_api_key", cleanKey)
                                .putString("gemini_model", selectedModel)
                                .apply()
                            apiKeyInput = cleanKey
                            isError = false
                            statusMessage = if (cleanKey.isNotEmpty()) {
                                "API anahtarı ve model kaydedildi."
                            } else {
                                "API anahtarı alanı boş."
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Anahtarı Kaydet")
                    }
                    OutlinedButton(
                        onClick = {
                            apiKeyInput = ""
                            prefs.edit().remove("gemini_api_key").apply()
                            isError = false
                            statusMessage = "API anahtarı temizlendi."
                        }
                    ) {
                        Text("Temizle")
                    }
                }

                if (statusMessage.isNotBlank()) {
                    Text(
                        text = statusMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isError) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.primary
                        }
                    )
                }
            }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Koça Sor / Plan Oluştur",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    quickPrompts.forEach { preset ->
                        FilterChip(
                            selected = promptText == preset,
                            onClick = { promptText = preset },
                            label = { Text(preset, maxLines = 1) }
                        )
                    }
                }

                OutlinedTextField(
                    value = promptText,
                    onValueChange = { promptText = it },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3,
                    maxLines = 6,
                    label = { Text("İstemin veya sorunun") },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = { sendPromptToGemini() })
                )

                Button(
                    onClick = { sendPromptToGemini() },
                    enabled = !isLoading && promptText.isNotBlank(),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.padding(vertical = 2.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text("Gemini'ye Sor")
                    }
                }
            }
        }

        if (lastSentPrompt.isNotBlank() || responseText.isNotBlank()) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (lastSentPrompt.isNotBlank()) {
                        Text(
                            text = "Sorun: $lastSentPrompt",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    if (responseText.isNotBlank()) {
                        Text(
                            text = responseText,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        }
    }
}