package com.wlt.ai_koc.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.wlt.ai_koc.data.local.ExamResultEntity
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExamTrendCard(
    allExams: List<ExamResultEntity>,
    filteredExams: List<ExamResultEntity>,
    selectedSubject: String?,
    onSelectSubject: (String?) -> Unit,
    modifier: Modifier = Modifier
) {
    val subjects = listOf("Tümü") + allExams
        .map { it.subject.trim() }
        .filter { it.isNotBlank() }
        .distinct()

    val activeSubject = selectedSubject ?: "Tümü"
    val latestNet = filteredExams.lastOrNull()?.netScore
    val previousNet = if (filteredExams.size >= 2) {
        filteredExams[filteredExams.size - 2].netScore
    } else {
        null
    }
    val deltaNet = if (latestNet != null && previousNet != null) {
        latestNet - previousNet
    } else {
        null
    }
    val averageNet = if (filteredExams.isNotEmpty()) {
        filteredExams.map { it.netScore }.average()
    } else {
        null
    }

    Card(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Deneme Net Trendi",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                if (deltaNet != null) {
                    val sign = if (deltaNet >= 0) "+" else ""
                    Text(
                        text = "$sign${String.format(Locale.US, "%.2f", deltaNet)} net",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = if (deltaNet >= 0) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.error
                        }
                    )
                }
            }

            if (subjects.size > 1) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    subjects.forEach { subject ->
                        FilterChip(
                            selected = activeSubject.equals(subject, ignoreCase = true),
                            onClick = {
                                onSelectSubject(if (subject == "Tümü") null else subject)
                            },
                            label = { Text(subject) }
                        )
                    }
                }
            }

            if (filteredExams.size < 2) {
                Text(
                    text = if (filteredExams.isEmpty()) {
                        "Trend grafiği için henüz deneme kaydı bulunmuyor."
                    } else {
                        "Trend çizgisini görmek için en az 2 deneme kaydı gerekli (Son net: ${String.format(Locale.US, "%.2f", filteredExams.first().netScore)})."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                val lineColor = MaterialTheme.colorScheme.primary
                val gridColor = MaterialTheme.colorScheme.outlineVariant
                val pointColor = MaterialTheme.colorScheme.tertiary

                val scores = filteredExams.map { it.netScore }
                val minVal = (scores.minOrNull() ?: 0.0) - 2.0
                val maxVal = ((scores.maxOrNull() ?: 0.0) + 2.0).coerceAtLeast(minVal + 1.0)
                val range = (maxVal - minVal).coerceAtLeast(1.0)

                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                        .padding(vertical = 4.dp)
                ) {
                    val horizontalSteps = 3
                    for (i in 0..horizontalSteps) {
                        val y = size.height * (i.toFloat() / horizontalSteps)
                        drawLine(
                            color = gridColor,
                            start = Offset(0f, y),
                            end = Offset(size.width, y),
                            strokeWidth = 1.dp.toPx()
                        )
                    }

                    val stepX = if (scores.size > 1) {
                        size.width / (scores.size - 1)
                    } else {
                        0f
                    }

                    val points = scores.mapIndexed { index, value ->
                        val x = index * stepX
                        val normalized = ((value - minVal) / range).toFloat().coerceIn(0f, 1f)
                        val y = size.height - (normalized * size.height)
                        Offset(x, y)
                    }

                    val path = Path().apply {
                        points.forEachIndexed { index, pt ->
                            if (index == 0) moveTo(pt.x, pt.y) else lineTo(pt.x, pt.y)
                        }
                    }

                    drawPath(
                        path = path,
                        color = lineColor,
                        style = Stroke(
                            width = 3.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )

                    points.forEach { pt ->
                        drawCircle(
                            color = pointColor,
                            radius = 4.5.dp.toPx(),
                            center = pt
                        )
                    }
                }

                HorizontalDivider()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Son: ${String.format(Locale.US, "%.2f", latestNet ?: 0.0)}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "Ort: ${String.format(Locale.US, "%.2f", averageNet ?: 0.0)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${filteredExams.size} deneme",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}