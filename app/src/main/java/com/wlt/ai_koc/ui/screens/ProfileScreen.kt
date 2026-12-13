package com.wlt.ai_koc.ui.screens

import android.Manifest
import android.app.Application
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.wlt.ai_koc.data.local.CurriculumStorage
import com.wlt.ai_koc.data.local.ExamStorage
import com.wlt.ai_koc.model.ExamType
import com.wlt.ai_koc.model.ScoreSimulator
import com.wlt.ai_koc.notification.StudyReminderManager
import com.wlt.ai_koc.ui.components.ExamTrendCard
import com.wlt.ai_koc.viewmodel.StudyCoachViewModel
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(
    modifier: Modifier = Modifier,
    studyCoachViewModel: StudyCoachViewModel = viewModel()
) {
    val context = LocalContext.current
    val app = context.applicationContext as Application

    var showMistakesLibrary by rememberSaveable { mutableStateOf(false) }
    var showGeminiCoach by rememberSaveable { mutableStateOf(false) }

    val profilePrefs = remember {
        context.getSharedPreferences("ai_koc_profile_prefs", Context.MODE_PRIVATE)
    }
    val focusPrefs = remember {
        context.getSharedPreferences("ai_koc_focus_prefs", Context.MODE_PRIVATE)
    }

    val curriculumStorage = remember { runCatching { CurriculumStorage(app) }.getOrNull() }
    val examStorage = remember { runCatching { ExamStorage(app) }.getOrNull() }

    val allExams by studyCoachViewModel.examResults.collectAsState()
    val filteredExams by studyCoachViewModel.filteredTrendExams.collectAsState()
    val selectedSubject by studyCoachViewModel.selectedTrendSubject.collectAsState()

    var studentName by remember {
        mutableStateOf(profilePrefs.getString("student_name", "Öğrenci") ?: "Öğrenci")
    }
    var targetExam by remember {
        val savedEnum = profilePrefs.getString("target_exam", ExamType.YKS.name) ?: ExamType.YKS.name
        mutableStateOf(
            runCatching { ExamType.valueOf(savedEnum) }.getOrDefault(ExamType.YKS)
        )
    }
    var dailyQuestionGoalInput by remember {
        mutableStateOf(profilePrefs.getInt("daily_question_goal", 100).toString())
    }
    var dailyFocusGoalInput by remember {
        mutableStateOf(profilePrefs.getInt("daily_focus_goal", 120).toString())
    }

    var savedQuestionGoal by remember {
        mutableIntStateOf(profilePrefs.getInt("daily_question_goal", 100))
    }
    var savedFocusGoal by remember {
        mutableIntStateOf(profilePrefs.getInt("daily_focus_goal", 120))
    }
    var dataVersion by remember { mutableIntStateOf(0) }
    var statusMessage by remember { mutableStateOf("") }

    val initialReminder = remember {
        runCatching { StudyReminderManager.getSettings(context) }.getOrNull()
    }
    var reminderEnabled by remember { mutableStateOf(initialReminder?.enabled ?: false) }
    var reminderHourInput by remember {
        mutableStateOf(String.format(Locale.US, "%02d", initialReminder?.hour ?: 20))
    }
    var reminderMinuteInput by remember {
        mutableStateOf(String.format(Locale.US, "%02d", initialReminder?.minute ?: 0))
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        statusMessage = if (granted) {
            "Bildirim izni verildi."
        } else {
            "Bildirim izni verilmedi; ayarlardan izin verebilirsin."
        }
    }

    fun ensureNotificationPermission(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
        if (!granted) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        return granted
    }

    val allTopicsForExam: List<TopicStatRow> = remember(targetExam, dataVersion) {
        runCatching {
            val storage = curriculumStorage ?: return@runCatching emptyList()
            storage.refreshAll()
            val rows = mutableListOf<TopicStatRow>()
            storage.readableDatabase.rawQuery(
                "SELECT subject, is_completed, total_correct, total_wrong, total_blank FROM topics WHERE exam_type = ?",
                arrayOf(targetExam.name)
            ).use { cursor ->
                while (cursor.moveToNext()) {
                    rows.add(
                        TopicStatRow(
                            subjectName = cursor.getString(0) ?: "Genel",
                            completed = cursor.getInt(1) == 1,
                            correct = cursor.getInt(2),
                            wrong = cursor.getInt(3),
                            blank = cursor.getInt(4)
                        )
                    )
                }
            }
            rows
        }.getOrDefault(emptyList())
    }

    val subjectSummaries: List<SubjectSummary> = remember(allTopicsForExam) {
        allTopicsForExam
            .groupBy { it.subjectName }
            .map { (subject, rows) ->
                val totalCount = rows.size
                val doneCount = rows.count { it.completed }
                val correct = rows.sumOf { it.correct }
                val wrong = rows.sumOf { it.wrong }
                val blank = rows.sumOf { it.blank }
                val solved = correct + wrong + blank
                val accuracy = if (solved == 0) 0 else ((correct.toFloat() / solved.toFloat()) * 100f).toInt()
                SubjectSummary(
                    subjectName = subject,
                    doneTopics = doneCount,
                    totalTopics = totalCount,
                    solvedQuestions = solved,
                    accuracyPercent = accuracy
                )
            }
            .sortedBy { it.accuracyPercent }
    }

    val completedTopicsCount = allTopicsForExam.count { it.completed }
    val totalTopicsCount = allTopicsForExam.size
    val topicCompletionPercent = if (totalTopicsCount == 0) 0
    else ((completedTopicsCount.toFloat() / totalTopicsCount.toFloat()) * 100f).toInt()

    val totalCorrect = allTopicsForExam.sumOf { it.correct }
    val totalWrong = allTopicsForExam.sumOf { it.wrong }
    val totalBlank = allTopicsForExam.sumOf { it.blank }
    val totalQuestionsSolved = totalCorrect + totalWrong + totalBlank
    val overallAccuracy = if (totalQuestionsSolved == 0) 0
    else ((totalCorrect.toFloat() / totalQuestionsSolved.toFloat()) * 100f).toInt()

    val examNets = remember(targetExam, dataVersion) {
        runCatching {
            examStorage?.getExamRecords(targetExam.name)?.map { it.netScore } ?: emptyList()
        }.getOrDefault(emptyList())
    }
    val avgExamNet = if (examNets.isEmpty()) 0.0 else examNets.average()
    val bestExamNet = examNets.maxOrNull() ?: 0.0

    val completedSessions = focusPrefs.getInt("completed_sessions", 0)
    val totalFocusMinutes = focusPrefs.getInt("total_focus_minutes", 0)
    val lastFocusTopic = focusPrefs.getString("last_focus_topic", "") ?: ""

    val gamificationState = remember(
        completedTopicsCount,
        totalQuestionsSolved,
        examNets.size,
        totalFocusMinutes,
        dataVersion
    ) {
        try {
            GamificationTracker.recordActivityAndGetState(
                context = context,
                completedTopics = completedTopicsCount,
                solvedQuestions = totalQuestionsSolved,
                examCount = examNets.size,
                focusMinutes = totalFocusMinutes
            )
        } catch (e: Exception) {
            Log.e("AI_KOC_GAMIFICATION", "Sayaç hatası: ${e.message}", e)
            GamificationState(
                daysRemaining = 0L,
                examDateStr = "15.06.2027",
                streakDays = 1,
                badges = listOf(
                    BadgeItem("İlk Adım", false),
                    BadgeItem("3 Gün Seri", false),
                    BadgeItem("100 Soru", false),
                    BadgeItem("Odak Ustası", false),
                    BadgeItem("Deneme Analisti", false)
                )
            )
        }
    }

    var examDateInput by remember(gamificationState.examDateStr) {
        mutableStateOf(gamificationState.examDateStr)
    }

    val defaultNetValue = remember(targetExam, avgExamNet) {
        if (avgExamNet > 0.0) avgExamNet else ScoreSimulator.getDefaultTargetNet(targetExam) * 0.75
    }

    var simCurrentNetInput by remember(targetExam, avgExamNet) {
        mutableStateOf(String.format(Locale.US, "%.1f", defaultNetValue))
    }
    var simTargetNetInput by remember(targetExam) {
        mutableStateOf(String.format(Locale.US, "%.1f", ScoreSimulator.getDefaultTargetNet(targetExam)))
    }

    val simulationResult = remember(targetExam, simCurrentNetInput, simTargetNetInput) {
        val currentNet = simCurrentNetInput.replace(",", ".").toDoubleOrNull() ?: defaultNetValue
        val targetNet = simTargetNetInput.replace(",", ".").toDoubleOrNull()
            ?: ScoreSimulator.getDefaultTargetNet(targetExam)
        ScoreSimulator.simulate(
            examType = targetExam,
            currentNet = currentNet,
            targetNet = targetNet
        )
    }

    val questionGoalProgress = if (savedQuestionGoal > 0) {
        (totalQuestionsSolved.toFloat() / savedQuestionGoal.toFloat()).coerceIn(0f, 1f)
    } else 0f

    val focusGoalProgress = if (savedFocusGoal > 0) {
        (totalFocusMinutes.toFloat() / savedFocusGoal.toFloat()).coerceIn(0f, 1f)
    } else 0f

    val weakestSubject = subjectSummaries.firstOrNull { it.solvedQuestions > 0 }

    val aiRecommendation = remember(
        targetExam,
        topicCompletionPercent,
        overallAccuracy,
        avgExamNet,
        totalFocusMinutes,
        savedQuestionGoal,
        savedFocusGoal,
        totalQuestionsSolved,
        weakestSubject
    ) {
        buildCoachAnalysis(
            examTitle = targetExam.title,
            completionPercent = topicCompletionPercent,
            accuracyPercent = overallAccuracy,
            avgNet = avgExamNet,
            focusMinutes = totalFocusMinutes,
            focusGoal = savedFocusGoal,
            solvedQuestions = totalQuestionsSolved,
            questionGoal = savedQuestionGoal,
            lastTopic = lastFocusTopic,
            weakestSubject = weakestSubject
        )
    }

    if (showGeminiCoach) {
        BackHandler(enabled = true) {
            showGeminiCoach = false
        }
        Column(modifier = modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(onClick = { showGeminiCoach = false }) {
                    Text("← Profile Dön")
                }
                Text(
                    text = "Gemini AI Koç",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
            HorizontalDivider()
            GeminiCoachScreen(
                modifier = Modifier.weight(1f),
                studentContextSummary = aiRecommendation
            )
        }
        return
    }

    if (showMistakesLibrary) {
        BackHandler(enabled = true) {
            showMistakesLibrary = false
        }
        Column(modifier = modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.Start,
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(onClick = { showMistakesLibrary = false }) {
                    Text("Profile Dön")
                }
            }
            MistakesScreen(modifier = Modifier.weight(1f))
        }
        return
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "Profil & AI Koç Analizi",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Hedefini ve günlük çalışma planını belirle, ders özetini ve deneme kayıtlarını yönet.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        item {
            ExamTrendCard(
                allExams = allExams,
                filteredExams = filteredExams,
                selectedSubject = selectedSubject,
                onSelectSubject = studyCoachViewModel::selectTrendSubject
            )
        }

        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Sınav Sayacı & Çalışma Serisi",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Sınava Kalan",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${gamificationState.daysRemaining} Gün",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Hedef: ${gamificationState.examDateStr}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Çalışma Serisi",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${gamificationState.streakDays} Gün",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Açık Rozet: ${gamificationState.badges.count { it.unlocked }}/${gamificationState.badges.size}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = examDateInput,
                            onValueChange = {
                                examDateInput = it
                                statusMessage = ""
                            },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            label = { Text("Sınav Tarihi (GG.AA.YYYY)") }
                        )
                        OutlinedButton(
                            onClick = {
                                val updated = GamificationTracker.updateExamDate(context, examDateInput)
                                if (updated) {
                                    dataVersion += 1
                                    statusMessage = "Hedef sınav tarihi güncellendi."
                                } else {
                                    statusMessage = "Geçerli bir tarih gir (ör. 15.06.2027)."
                                }
                            }
                        ) {
                            Text("Tarihi Güncelle")
                        }
                    }
                    HorizontalDivider()
                    Text(
                        text = "Başarım Rozetleri",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        gamificationState.badges.forEach { badge ->
                            FilterChip(
                                selected = badge.unlocked,
                                onClick = {},
                                label = {
                                    Text(
                                        text = if (badge.unlocked) "✓ ${badge.title}" else badge.title
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }

        item {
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
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Günlük Çalışma & Tekrar Hatırlatıcısı",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = if (reminderEnabled) {
                                    "Aktif • Her gün ${String.format(Locale.US, "%02d:%02d", reminderHourInput.toIntOrNull() ?: 20, reminderMinuteInput.toIntOrNull() ?: 0)}"
                                } else {
                                    "Kapalı"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = reminderEnabled,
                            onCheckedChange = { checked ->
                                reminderEnabled = checked
                                if (checked) {
                                    ensureNotificationPermission()
                                    val h = (reminderHourInput.toIntOrNull() ?: 20).coerceIn(0, 23)
                                    val m = (reminderMinuteInput.toIntOrNull() ?: 0).coerceIn(0, 59)
                                    reminderHourInput = String.format(Locale.US, "%02d", h)
                                    reminderMinuteInput = String.format(Locale.US, "%02d", m)
                                    runCatching { StudyReminderManager.enableDailyReminder(context, h, m) }
                                    statusMessage = "Günlük hatırlatıcı $h:${String.format(Locale.US, "%02d", m)} için kuruldu."
                                } else {
                                    runCatching { StudyReminderManager.disableDailyReminder(context) }
                                    statusMessage = "Günlük hatırlatıcı kapatıldı."
                                }
                            }
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = reminderHourInput,
                            onValueChange = { reminderHourInput = it.filter(Char::isDigit).take(2) },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            label = { Text("Saat (00-23)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                        )
                        OutlinedTextField(
                            value = reminderMinuteInput,
                            onValueChange = { reminderMinuteInput = it.filter(Char::isDigit).take(2) },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            label = { Text("Dakika (00-59)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                        )
                        OutlinedButton(
                            onClick = {
                                ensureNotificationPermission()
                                val h = (reminderHourInput.toIntOrNull() ?: 20).coerceIn(0, 23)
                                val m = (reminderMinuteInput.toIntOrNull() ?: 0).coerceIn(0, 59)
                                reminderHourInput = String.format(Locale.US, "%02d", h)
                                reminderMinuteInput = String.format(Locale.US, "%02d", m)
                                reminderEnabled = true
                                runCatching { StudyReminderManager.enableDailyReminder(context, h, m) }
                                statusMessage = "Hatırlatıcı saati ${String.format(Locale.US, "%02d:%02d", h, m)} olarak güncellendi."
                            }
                        ) {
                            Text("Kur")
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        OutlinedButton(
                            onClick = {
                                if (ensureNotificationPermission()) {
                                    runCatching { StudyReminderManager.sendTestNotificationNow(context) }
                                    statusMessage = "Test bildirimi gönderildi."
                                }
                            }
                        ) {
                            Text("Test Bildirimi Gönder")
                        }
                    }
                }
            }
        }

        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Puan & Sıralama Simülatörü (${targetExam.title})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Maksimum Net: ${String.format(Locale.US, "%.0f", ScoreSimulator.getMaxNetForExam(targetExam))} • Deneme netine göre tahmini puan ve sıralama hesabı",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = simCurrentNetInput,
                            onValueChange = { simCurrentNetInput = it },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            label = { Text("Mevcut / Ort. Net") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                        )
                        OutlinedTextField(
                            value = simTargetNetInput,
                            onValueChange = { simTargetNetInput = it },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            label = { Text("Hedef Net") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Tahmini Puan",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${String.format(Locale.US, "%.2f", simulationResult.estimatedScore)} / ${String.format(Locale.US, "%.0f", simulationResult.maxScore)}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Tahmini Sıralama",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "~${String.format(Locale.US, "%,d", simulationResult.estimatedRank)}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Hedef Farkı",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${String.format(Locale.US, "%.2f", simulationResult.netGapToTarget)} net",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Text(
                        text = simulationResult.evaluationText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Hatalı Sorular Kütüphanesi",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Yanlış soruları kaydet ve PDF olarak dışa aktar",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Button(onClick = { showMistakesLibrary = true }) {
                        Text("Aç")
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
                        text = "Öğrenci, Hedef Sınav & Günlük Hedefler",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    OutlinedTextField(
                        value = studentName,
                        onValueChange = {
                            studentName = it
                            statusMessage = ""
                        },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        label = { Text("Adın / Takma adın") }
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        ExamType.entries.forEach { exam ->
                            FilterChip(
                                selected = targetExam == exam,
                                onClick = {
                                    targetExam = exam
                                    studyCoachViewModel.selectExamType(exam)
                                    statusMessage = ""
                                },
                                label = { Text(exam.title) }
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = dailyQuestionGoalInput,
                            onValueChange = {
                                dailyQuestionGoalInput = it.filter(Char::isDigit)
                                statusMessage = ""
                            },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            label = { Text("Günlük Soru Hedefi") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                        )
                        OutlinedTextField(
                            value = dailyFocusGoalInput,
                            onValueChange = {
                                dailyFocusGoalInput = it.filter(Char::isDigit)
                                statusMessage = ""
                            },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            label = { Text("Günlük Odak (dk)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                        )
                    }
                    Button(
                        onClick = {
                            val qGoal = dailyQuestionGoalInput.toIntOrNull()?.coerceAtLeast(1) ?: 100
                            val fGoal = dailyFocusGoalInput.toIntOrNull()?.coerceAtLeast(1) ?: 120
                            val cleanName = studentName.trim().ifEmpty { "Öğrenci" }

                            profilePrefs.edit()
                                .putString("student_name", cleanName)
                                .putString("target_exam", targetExam.name)
                                .putInt("daily_question_goal", qGoal)
                                .putInt("daily_focus_goal", fGoal)
                                .apply()

                            studentName = cleanName
                            savedQuestionGoal = qGoal
                            savedFocusGoal = fGoal
                            dailyQuestionGoalInput = qGoal.toString()
                            dailyFocusGoalInput = fGoal.toString()
                            statusMessage = "Profil ve hedefler kaydedildi."
                        }
                    ) {
                        Text("Hedefleri Kaydet")
                    }
                    if (statusMessage.isNotBlank()) {
                        Text(
                            text = statusMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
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
                        text = "$studentName • ${targetExam.title} Performans Özeti",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Konu Tamamlama: %$topicCompletionPercent ($completedTopicsCount/$totalTopicsCount)",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    LinearProgressIndicator(
                        progress = { (topicCompletionPercent / 100f).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = "Çözülen Soru: $totalQuestionsSolved • Başarı: %$overallAccuracy ($totalCorrect D / $totalWrong Y / $totalBlank B)",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = "Günlük Soru Hedefi: $totalQuestionsSolved / $savedQuestionGoal",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    LinearProgressIndicator(
                        progress = { questionGoalProgress },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = "Odak Süresi: $totalFocusMinutes dk ($completedSessions oturum) • Hedef: $savedFocusGoal dk",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    LinearProgressIndicator(
                        progress = { focusGoalProgress },
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (examNets.isNotEmpty()) {
                        Text(
                            text = "Deneme Ortalaması: ${String.format(Locale.US, "%.2f", avgExamNet)} Net • En Yüksek: ${String.format(Locale.US, "%.2f", bestExamNet)} Net (${examNets.size} kayıt)",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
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
                        text = "AI Koç Önerisi",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = aiRecommendation,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    OutlinedButton(onClick = { showGeminiCoach = true }) {
                        Text("Gemini AI Koç Ekranını Aç")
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
                        text = "Ders Bazlı Özet (${targetExam.title})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (subjectSummaries.isEmpty()) {
                        Text(
                            text = "Bu sınav türü için henüz ders verisi bulunmuyor.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        subjectSummaries.forEachIndexed { index, summary ->
                            if (index > 0) {
                                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = summary.subjectName,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Konu: ${summary.doneTopics}/${summary.totalTopics} • Soru: ${summary.solvedQuestions} • Başarı: %${summary.accuracyPercent}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private data class TopicStatRow(
    val subjectName: String,
    val completed: Boolean,
    val correct: Int,
    val wrong: Int,
    val blank: Int
)

private data class SubjectSummary(
    val subjectName: String,
    val doneTopics: Int,
    val totalTopics: Int,
    val solvedQuestions: Int,
    val accuracyPercent: Int
)

private data class BadgeItem(
    val title: String,
    val unlocked: Boolean
)

private data class GamificationState(
    val daysRemaining: Long,
    val examDateStr: String,
    val streakDays: Int,
    val badges: List<BadgeItem>
)

private object GamificationTracker {
    private const val PREFS_NAME = "ai_koc_gamification_prefs"
    private const val KEY_EXAM_DATE = "exam_date"
    private const val KEY_STREAK = "streak_days"
    private const val KEY_LAST_DAY = "last_active_day"
    private const val DEFAULT_EXAM_DATE = "15.06.2027"

    private val dateFormat = SimpleDateFormat("dd.MM.yyyy", Locale.US).apply {
        isLenient = false
    }

    fun updateExamDate(context: Context, rawDate: String): Boolean {
        val parsed = parseDate(rawDate.trim()) ?: return false
        val formatted = dateFormat.format(parsed)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_EXAM_DATE, formatted)
            .apply()
        return true
    }

    fun recordActivityAndGetState(
        context: Context,
        completedTopics: Int,
        solvedQuestions: Int,
        examCount: Int,
        focusMinutes: Int
    ): GamificationState {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val rawSavedDate = runCatching { prefs.getString(KEY_EXAM_DATE, DEFAULT_EXAM_DATE) }
            .getOrNull() ?: DEFAULT_EXAM_DATE
        val examDate = parseDate(rawSavedDate) ?: parseDate(DEFAULT_EXAM_DATE) ?: Date()

        val todayStart = startOfDay(Date())
        val examStart = startOfDay(examDate)

        val diffDays = ((examStart.time - todayStart.time) / 86_400_000L).coerceAtLeast(0L)
        val todayDayNumber = todayStart.time / 86_400_000L

        val lastDayNumber = runCatching { prefs.getLong(KEY_LAST_DAY, -1L) }
            .recoverCatching { (prefs.all[KEY_LAST_DAY] as? Number)?.toLong() ?: -1L }
            .getOrDefault(-1L)

        var streak = runCatching { prefs.getInt(KEY_STREAK, 0) }
            .recoverCatching { (prefs.all[KEY_STREAK] as? Number)?.toInt() ?: 0 }
            .getOrDefault(0)

        when {
            lastDayNumber == -1L -> streak = 1
            lastDayNumber == todayDayNumber -> Unit
            lastDayNumber == todayDayNumber - 1L -> streak += 1
            else -> streak = 1
        }

        runCatching {
            prefs.edit()
                .putLong(KEY_LAST_DAY, todayDayNumber)
                .putInt(KEY_STREAK, streak)
                .apply()
        }

        val badges = listOf(
            BadgeItem("İlk Adım", solvedQuestions > 0 || completedTopics > 0 || focusMinutes > 0),
            BadgeItem("3 Gün Seri", streak >= 3),
            BadgeItem("100 Soru", solvedQuestions >= 100),
            BadgeItem("Odak Ustası", focusMinutes >= 120),
            BadgeItem("Deneme Analisti", examCount >= 1)
        )

        return GamificationState(
            daysRemaining = diffDays,
            examDateStr = dateFormat.format(examDate),
            streakDays = streak.coerceAtLeast(1),
            badges = badges
        )
    }

    private fun parseDate(value: String): Date? = runCatching {
        dateFormat.parse(value)
    }.getOrNull()

    private fun startOfDay(date: Date): Date = Calendar.getInstance().apply {
        time = date
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.time
}

private fun buildCoachAnalysis(
    examTitle: String,
    completionPercent: Int,
    accuracyPercent: Int,
    avgNet: Double,
    focusMinutes: Int,
    focusGoal: Int,
    solvedQuestions: Int,
    questionGoal: Int,
    lastTopic: String,
    weakestSubject: SubjectSummary?
): String {
    val parts = mutableListOf<String>()

    if (weakestSubject != null) {
        parts.add(
            "$examTitle için en düşük başarı oranı %${weakestSubject.accuracyPercent} ile ${weakestSubject.subjectName} dersinde; önceliği bu derse ve hatalı sorularına ver."
        )
    } else if (completionPercent < 30) {
        parts.add(
            "$examTitle müfredatında konu tamamlama %$completionPercent seviyesinde; temel konuları düzenli tamamlamak net artışını hızlandırır."
        )
    } else {
        parts.add(
            "$examTitle genel ilerlemen %$completionPercent tamamlama ve %$accuracyPercent doğruluk oranında seyrediyor."
        )
    }

    if (solvedQuestions < questionGoal) {
        parts.add("Günlük soru hedefinde $solvedQuestions/$questionGoal seviyesindesin; bugün ${(questionGoal - solvedQuestions).coerceAtLeast(1)} soru daha eklemen hedefi yakalar.")
    } else {
        parts.add("Günlük soru hedefini ($solvedQuestions/$questionGoal) tamamladın.")
    }

    if (focusMinutes < focusGoal) {
        parts.add("Odak sürende $focusMinutes/$focusGoal dk görünüyorsun${if (lastTopic.isNotBlank()) " (son konu: $lastTopic)" else ""}.")
    }

    if (avgNet > 0.0) {
        parts.add("Güncel deneme ortalaman ${String.format(Locale.US, "%.2f", avgNet)} net.")
    }

    return parts.joinToString(" ")
}