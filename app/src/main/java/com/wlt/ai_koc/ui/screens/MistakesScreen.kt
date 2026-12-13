package com.wlt.ai_koc.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.wlt.ai_koc.data.local.MistakeStorage
import com.wlt.ai_koc.model.MistakeQuestionItem
import com.wlt.ai_koc.pdf.MistakePdfExporter

@Composable
fun MistakesScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val storage = remember { MistakeStorage(context) }
    val mistakes by storage.mistakes.collectAsState(initial = emptyList())

    var examType by remember { mutableStateOf("YKS") }
    var subject by remember { mutableStateOf("Matematik") }
    var topic by remember { mutableStateOf("") }
    var sourceName by remember { mutableStateOf("3D Yayınları") }
    var questionNote by remember { mutableStateOf("") }
    var solutionNote by remember { mutableStateOf("") }
    var statusMessage by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "Hatalı Sorular Kütüphanesi",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Yanlış yaptığın soruları notla, tekrar et ve tek tıkla PDF olarak dışa aktar.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Yeni Hatalı Soru Ekle",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = examType,
                            onValueChange = { examType = it },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            label = { Text("Sınav") }
                        )
                        OutlinedTextField(
                            value = subject,
                            onValueChange = { subject = it },
                            modifier = Modifier.weight(1.5f),
                            singleLine = true,
                            label = { Text("Ders") }
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = topic,
                            onValueChange = { topic = it },
                            modifier = Modifier.weight(1.3f),
                            singleLine = true,
                            label = { Text("Konu") }
                        )
                        OutlinedTextField(
                            value = sourceName,
                            onValueChange = { sourceName = it },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            label = { Text("Kaynak") }
                        )
                    }

                    OutlinedTextField(
                        value = questionNote,
                        onValueChange = { questionNote = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Soru özeti / takıldığın yer") }
                    )

                    OutlinedTextField(
                        value = solutionNote,
                        onValueChange = { solutionNote = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Doğru çözüm / dikkat edilecek kural") }
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                if (topic.isNotBlank() && questionNote.isNotBlank()) {
                                    storage.addMistake(
                                        MistakeQuestionItem(
                                            examType = examType.trim().ifEmpty { "YKS" },
                                            subject = subject.trim().ifEmpty { "Genel" },
                                            topic = topic.trim(),
                                            sourceName = sourceName.trim().ifEmpty { "Kaynak" },
                                            questionNote = questionNote.trim(),
                                            solutionNote = solutionNote.trim()
                                        )
                                    )
                                    topic = ""
                                    questionNote = ""
                                    solutionNote = ""
                                    statusMessage = "Hatalı soru kütüphaneye eklendi."
                                } else {
                                    statusMessage = "Lütfen en azından konu ve soru notunu gir."
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Kaydet")
                        }

                        OutlinedButton(
                            onClick = {
                                val result = MistakePdfExporter.exportToPdf(context, mistakes)
                                statusMessage = result.fold(
                                    onSuccess = { path -> "PDF oluşturuldu: $path" },
                                    onFailure = { err -> err.message ?: "PDF oluşturulamadı." }
                                )
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("PDF Dışa Aktar")
                        }
                    }

                    if (statusMessage != null) {
                        Text(
                            text = statusMessage!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        items(mistakes, key = { it.id }) { item ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "[${item.examType}] ${item.subject} • ${item.topic}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Kaynak: ${item.sourceName}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = item.questionNote,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    if (item.solutionNote.isNotBlank()) {
                        Text(
                            text = "Çözüm Notu: ${item.solutionNote}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        OutlinedButton(onClick = { storage.deleteMistake(item.id) }) {
                            Text("Sil")
                        }
                    }
                }
            }
        }
    }
}