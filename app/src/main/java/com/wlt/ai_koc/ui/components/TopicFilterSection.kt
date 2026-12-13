package com.wlt.ai_koc.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.wlt.ai_koc.data.local.CurriculumStorage
import com.wlt.ai_koc.model.ExamType

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TopicFilterSection(
    curriculumStorage: CurriculumStorage,
    examType: ExamType,
    refreshKey: Int = 0,
    modifier: Modifier = Modifier
) {
    val subjects = remember(curriculumStorage, examType, refreshKey) {
        val list = curriculumStorage.getFilteredTopics(examType = examType.name)
            .map { it.subject }
            .distinct()
        listOf("Tümü") + list
    }

    var selectedSubject by remember(examType) { mutableStateOf("Tümü") }
    var onlyIncomplete by remember { mutableStateOf(false) }
    var onlyWithMistakesOrBlanks by remember { mutableStateOf(false) }

    val filteredTopics = remember(
        curriculumStorage,
        examType,
        selectedSubject,
        onlyIncomplete,
        onlyWithMistakesOrBlanks,
        refreshKey
    ) {
        curriculumStorage.getFilteredTopics(
            examType = examType.name,
            subject = selectedSubject,
            onlyIncomplete = onlyIncomplete,
            onlyWithMistakesOrBlanks = onlyWithMistakesOrBlanks
        )
    }

    Card(modifier = modifier.fillMaxWidth()) {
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
                    text = "Eksik & Konu Filtreleme (${examType.title})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "${filteredTopics.size} konu",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                subjects.forEach { subject ->
                    FilterChip(
                        selected = selectedSubject == subject,
                        onClick = { selectedSubject = subject },
                        label = { Text(subject) }
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                FilterChip(
                    selected = onlyIncomplete,
                    onClick = { onlyIncomplete = !onlyIncomplete },
                    label = { Text("Tamamlanmayanlar") }
                )
                FilterChip(
                    selected = onlyWithMistakesOrBlanks,
                    onClick = { onlyWithMistakesOrBlanks = !onlyWithMistakesOrBlanks },
                    label = { Text("Yanlış / Boş Olanlar") }
                )
            }

            HorizontalDivider()

            if (filteredTopics.isEmpty()) {
                Text(
                    text = "Seçilen filtrelere uygun konu bulunamadı.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                filteredTopics.forEachIndexed { index, topic ->
                    if (index > 0) {
                        HorizontalDivider()
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = topic.name,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "${topic.subject} • D: ${topic.totalCorrect} / Y: ${topic.totalWrong} / B: ${topic.totalBlank}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = if (topic.isCompleted) "Tamam" else "Eksik",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = if (topic.isCompleted) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.error
                            }
                        )
                    }
                }
            }
        }
    }
}