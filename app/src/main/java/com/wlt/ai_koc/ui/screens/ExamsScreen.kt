package com.wlt.ai_koc.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.wlt.ai_koc.data.local.ExamRecord
import com.wlt.ai_koc.data.local.ExamStorage
import com.wlt.ai_koc.model.ExamType
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExamsScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val examStorage = remember { ExamStorage(context) }

    var selectedExam by remember { mutableStateOf(ExamType.YKS) }
    var examTitle by remember { mutableStateOf("") }
    var netInput by remember { mutableStateOf("") }

    val records = remember { mutableStateListOf<ExamRecord>() }

    fun reloadRecords() {
        records.clear()
        records.addAll(examStorage.getExamRecords(selectedExam.name))
    }

    LaunchedEffect(selectedExam) {
        reloadRecords()
    }

    val averageNet = if (records.isEmpty()) 0.0 else records.map { it.netScore }.average()
    val bestNet = records.maxOfOrNull { it.netScore } ?: 0.0

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "Denemeler & Net Trendi",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Deneme netlerini kaydet, ortalama/en yüksek netini gör ve gelişim grafiğini takip et.",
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
                        onClick = { selectedExam = exam },
                        label = { Text(exam.title) }
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Card(modifier = Modifier.weight(1f)) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("Ortalama Net", style = MaterialTheme.typography.labelMedium)
                        Text(
                            text = String.format(Locale.US, "%.2f", averageNet),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Card(modifier = Modifier.weight(1f)) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("En Yüksek Net", style = MaterialTheme.typography.labelMedium)
                        Text(
                            text = String.format(Locale.US, "%.2f", bestNet),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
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
                        text = "Net Trend Grafiği",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    NetTrendChart(
                        scores = records.map { it.netScore },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(160.dp)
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
                        text = "Yeni Deneme Ekle",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    OutlinedTextField(
                        value = examTitle,
                        onValueChange = { examTitle = it },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        label = { Text("Deneme adı (örn. TYT Genel #1)") }
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = netInput,
                            onValueChange = { netInput = it.filter { ch -> ch.isDigit() || ch == '.' || ch == ',' } },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            label = { Text("Net (örn. 74.5)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                        )
                        Button(
                            onClick = {
                                val titleTrimmed = examTitle.trim()
                                val parsedNet = netInput.replace(',', '.').toDoubleOrNull()
                                if (titleTrimmed.isNotEmpty() && parsedNet != null) {
                                    val dateStr = SimpleDateFormat("dd.MM", Locale.getDefault()).format(Date())
                                    examStorage.insertExamRecord(
                                        examType = selectedExam.name,
                                        title = titleTrimmed,
                                        netScore = parsedNet,
                                        dateLabel = dateStr
                                    )
                                    examTitle = ""
                                    netInput = ""
                                    reloadRecords()
                                }
                            }
                        ) {
                            Text("Kaydet")
                        }
                    }
                }
            }
        }

        items(records, key = { it.id }) { item ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(item.title, fontWeight = FontWeight.SemiBold)
                        Text(
                            text = item.dateLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = "${String.format(Locale.US, "%.2f", item.netScore)} Net",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@Composable
private fun NetTrendChart(
    scores: List<Double>,
    modifier: Modifier = Modifier
) {
    val lineColor = MaterialTheme.colorScheme.primary
    val gridColor = MaterialTheme.colorScheme.outlineVariant

    Canvas(modifier = modifier) {
        val horizontalLines = 4
        for (i in 0..horizontalLines) {
            val y = size.height * (i.toFloat() / horizontalLines)
            drawLine(
                color = gridColor,
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = 1.dp.toPx()
            )
        }

        if (scores.size < 2) {
            if (scores.size == 1) {
                drawCircle(
                    color = lineColor,
                    radius = 5.dp.toPx(),
                    center = Offset(size.width / 2f, size.height / 2f)
                )
            }
            return@Canvas
        }

        val minVal = (scores.minOrNull() ?: 0.0) - 2.0
        val maxVal = (scores.maxOrNull() ?: 1.0) + 2.0
        val span = (maxVal - minVal).coerceAtLeast(1.0)

        val points = scores.mapIndexed { index, value ->
            val x = size.width * (index.toFloat() / (scores.size - 1))
            val normalized = ((value - minVal) / span).toFloat().coerceIn(0f, 1f)
            val y = size.height - (normalized * (size.height - 24.dp.toPx())) - 12.dp.toPx()
            Offset(x, y)
        }

        val path = Path().apply {
            moveTo(points.first().x, points.first().y)
            for (i in 1 until points.size) {
                lineTo(points[i].x, points[i].y)
            }
        }

        drawPath(
            path = path,
            color = lineColor,
            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
        )

        points.forEach { pt ->
            drawCircle(
                color = lineColor,
                radius = 4.5.dp.toPx(),
                center = pt
            )
        }
    }
}