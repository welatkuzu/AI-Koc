package com.wlt.ai_koc.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.wlt.ai_koc.model.ExamType
import com.wlt.ai_koc.model.TopicItem
import com.wlt.ai_koc.viewmodel.CurriculumViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CurriculumScreen(
    modifier: Modifier = Modifier,
    viewModel: CurriculumViewModel = viewModel()
) {
    val selectedExam by viewModel.selectedExam.collectAsState()
    val currentTopics by viewModel.topics.collectAsState()
    val sources by viewModel.sources.collectAsState()

    var selectedSource by remember { mutableStateOf("") }
    var newSourceName by remember { mutableStateOf("") }
    var activeTestTopic by remember { mutableStateOf<TopicItem?>(null) }

    LaunchedEffect(sources) {
        if (selectedSource.isEmpty() && sources.isNotEmpty()) {
            selectedSource = sources.first()
        }
    }

    val groupedBySubject = currentTopics.groupBy { it.subject }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "Müfredat & Konu Takibi",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Sınav seç, konuları tamamla ve çözdüğün testlerin D/Y/B sonuçlarını gir.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        item {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                ExamType.entries.forEach { exam ->
                    FilterChip(
                        selected = selectedExam == exam,
                        onClick = { viewModel.selectExam(exam) },
                        label = { Text(exam.title) }
                    )
                }
            }
        }

        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Kaynaklarım",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        sources.forEach { source ->
                            FilterChip(
                                selected = selectedSource == source,
                                onClick = { selectedSource = source },
                                label = { Text(source) }
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = newSourceName,
                            onValueChange = { newSourceName = it },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            label = { Text("Yeni kaynak (örn. Orijinal)") }
                        )
                        Button(
                            onClick = {
                                val trimmed = newSourceName.trim()
                                if (trimmed.isNotEmpty()) {
                                    viewModel.addSource(trimmed)
                                    selectedSource = trimmed
                                    newSourceName = ""
                                }
                            }
                        ) {
                            Text("Ekle")
                        }
                    }
                }
            }
        }

        groupedBySubject.forEach { (subject, topics) ->
            val completedCount = topics.count { it.isCompleted }
            val remainingCount = topics.size - completedCount
            val progress = if (topics.isEmpty()) 0f else completedCount.toFloat() / topics.size.toFloat()
            val percent = (progress * 100).toInt()

            item(key = "${selectedExam.name}_$subject") {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "$subject: %$percent Bitti, $remainingCount Konu Kaldı",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier.fillMaxWidth()
                        )
                        topics.forEach { topic ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(
                                        checked = topic.isCompleted,
                                        onCheckedChange = { checked ->
                                            viewModel.toggleTopicCompleted(topic.id, checked)
                                        }
                                    )
                                    Column {
                                        Text(
                                            text = topic.name,
                                            style = MaterialTheme.typography.bodyLarge
                                        )
                                        val statsText = if (topic.totalQuestions > 0) {
                                            "Başarı: %${topic.accuracyPercent} (${topic.totalCorrect}D / ${topic.totalWrong}Y / ${topic.totalBlank}B)"
                                        } else {
                                            "Henüz test girilmedi"
                                        }
                                        Text(
                                            text = statsText,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                OutlinedButton(onClick = { activeTestTopic = topic }) {
                                    Text("Test Gir")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    activeTestTopic?.let { targetTopic ->
        TestEntryDialog(
            topicName = targetTopic.name,
            sourceName = selectedSource.ifEmpty { "Genel" },
            onDismiss = { activeTestTopic = null },
            onSave = { d, y, b ->
                viewModel.addTestResult(targetTopic.id, d, y, b)
                activeTestTopic = null
            }
        )
    }
}

@Composable
private fun TestEntryDialog(
    topicName: String,
    sourceName: String,
    onDismiss: () -> Unit,
    onSave: (correct: Int, wrong: Int, blank: Int) -> Unit
) {
    var correctInput by remember { mutableStateOf("") }
    var wrongInput by remember { mutableStateOf("") }
    var blankInput by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Test Sonucu — $topicName") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Kaynak: $sourceName",
                    style = MaterialTheme.typography.bodySmall
                )
                OutlinedTextField(
                    value = correctInput,
                    onValueChange = { correctInput = it.filter(Char::isDigit) },
                    label = { Text("Doğru sayısı") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )
                OutlinedTextField(
                    value = wrongInput,
                    onValueChange = { wrongInput = it.filter(Char::isDigit) },
                    label = { Text("Yanlış sayısı") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )
                OutlinedTextField(
                    value = blankInput,
                    onValueChange = { blankInput = it.filter(Char::isDigit) },
                    label = { Text("Boş sayısı") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val d = correctInput.toIntOrNull() ?: 0
                    val y = wrongInput.toIntOrNull() ?: 0
                    val b = blankInput.toIntOrNull() ?: 0
                    onSave(d, y, b)
                }
            ) {
                Text("Kaydet")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("İptal")
            }
        }
    )
}