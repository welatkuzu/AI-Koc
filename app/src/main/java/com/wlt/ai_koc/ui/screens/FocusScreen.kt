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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.wlt.ai_koc.audio.AmbientSoundManager
import com.wlt.ai_koc.audio.AmbientSoundType
import kotlinx.coroutines.delay
import java.util.Locale

private enum class FocusSessionType(val label: String, val defaultMinutes: Int, val countsAsFocus: Boolean) {
    FOCUS("Odak", 25, true),
    DEEP_FOCUS("Derin Odak", 50, true),
    BREAK("Mola", 5, false)
}

private object FocusTimerHolder {
    var selectedType: FocusSessionType = FocusSessionType.FOCUS
    var selectedSound: AmbientSoundType = AmbientSoundType.NONE

    val configuredMinutes = mutableMapOf(
        FocusSessionType.FOCUS to FocusSessionType.FOCUS.defaultMinutes,
        FocusSessionType.DEEP_FOCUS to FocusSessionType.DEEP_FOCUS.defaultMinutes,
        FocusSessionType.BREAK to FocusSessionType.BREAK.defaultMinutes
    )
    val remainingSeconds = mutableMapOf(
        FocusSessionType.FOCUS to FocusSessionType.FOCUS.defaultMinutes * 60,
        FocusSessionType.DEEP_FOCUS to FocusSessionType.DEEP_FOCUS.defaultMinutes * 60,
        FocusSessionType.BREAK to FocusSessionType.BREAK.defaultMinutes * 60
    )
    var runningType: FocusSessionType? = null
    var targetEndMillis: Long = 0L
    var lastTickMillis: Long = 0L
}

private fun readSafeInt(prefs: android.content.SharedPreferences, key: String, default: Int = 0): Int {
    return runCatching { prefs.getInt(key, default) }
        .recoverCatching { (prefs.all[key] as? Number)?.toInt() ?: default }
        .getOrDefault(default)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FocusScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val prefs = remember {
        context.getSharedPreferences("ai_koc_focus_prefs", Context.MODE_PRIVATE)
    }
    val ambientSoundManager = remember { AmbientSoundManager() }

    var selectedType by remember { mutableStateOf(FocusTimerHolder.selectedType) }
    var selectedSound by remember { mutableStateOf(FocusTimerHolder.selectedSound) }
    var focusTopicNote by remember {
        mutableStateOf(
            runCatching { prefs.getString("last_focus_topic", "") }.getOrNull() ?: ""
        )
    }

    var customMinutesInput by remember {
        mutableStateOf(
            (FocusTimerHolder.configuredMinutes[selectedType] ?: selectedType.defaultMinutes).toString()
        )
    }

    var completedSessions by remember {
        mutableIntStateOf(readSafeInt(prefs, "completed_sessions", 0))
    }
    var totalFocusMinutes by remember {
        mutableIntStateOf(readSafeInt(prefs, "total_focus_minutes", 0))
    }

    var uiTick by remember { mutableLongStateOf(0L) }

    fun syncRemainingWithClock(nowMillis: Long = System.currentTimeMillis()): Int {
        val active = FocusTimerHolder.runningType
        if (active != null && FocusTimerHolder.targetEndMillis > 0L) {
            val leftSec = ((FocusTimerHolder.targetEndMillis - nowMillis) / 1000L).toInt()
            if (leftSec > 0) {
                FocusTimerHolder.remainingSeconds[active] = leftSec
                return leftSec
            } else {
                FocusTimerHolder.remainingSeconds[active] = 0
                FocusTimerHolder.runningType = null
                FocusTimerHolder.targetEndMillis = 0L
                if (active.countsAsFocus) {
                    val finishedMinutes = FocusTimerHolder.configuredMinutes[active] ?: active.defaultMinutes
                    completedSessions += 1
                    totalFocusMinutes += finishedMinutes
                    runCatching {
                        prefs.edit()
                            .putInt("completed_sessions", completedSessions)
                            .putInt("total_focus_minutes", totalFocusMinutes)
                            .putString("last_focus_topic", focusTopicNote.trim())
                            .apply()
                    }
                }
                return 0
            }
        }
        return FocusTimerHolder.remainingSeconds[selectedType] ?: (selectedType.defaultMinutes * 60)
    }

    @Suppress("UNUSED_EXPRESSION")
    uiTick
    val currentRemaining = syncRemainingWithClock()
    val isCurrentRunning = FocusTimerHolder.runningType == selectedType

    fun selectTab(targetType: FocusSessionType) {
        syncRemainingWithClock()
        selectedType = targetType
        FocusTimerHolder.selectedType = targetType
        customMinutesInput = (FocusTimerHolder.configuredMinutes[targetType] ?: targetType.defaultMinutes).toString()
        uiTick += 1L
    }

    fun applyCustomMinutesForCurrentTab(minutes: Int) {
        val safeMinutes = minutes.coerceIn(1, 240)
        if (FocusTimerHolder.runningType == selectedType) {
            FocusTimerHolder.runningType = null
            FocusTimerHolder.targetEndMillis = 0L
        }
        FocusTimerHolder.configuredMinutes[selectedType] = safeMinutes
        FocusTimerHolder.remainingSeconds[selectedType] = safeMinutes * 60
        customMinutesInput = safeMinutes.toString()
        uiTick += 1L
    }

    fun resetCurrentTab() {
        val defaultMin = FocusTimerHolder.configuredMinutes[selectedType] ?: selectedType.defaultMinutes
        if (FocusTimerHolder.runningType == selectedType) {
            FocusTimerHolder.runningType = null
            FocusTimerHolder.targetEndMillis = 0L
        }
        FocusTimerHolder.remainingSeconds[selectedType] = defaultMin * 60
        customMinutesInput = defaultMin.toString()
        uiTick += 1L
    }

    fun toggleStartPause() {
        val now = System.currentTimeMillis()
        if (FocusTimerHolder.runningType == selectedType) {
            val leftSec = ((FocusTimerHolder.targetEndMillis - now) / 1000L).coerceAtLeast(0L).toInt()
            FocusTimerHolder.remainingSeconds[selectedType] = leftSec
            FocusTimerHolder.runningType = null
            FocusTimerHolder.targetEndMillis = 0L
        } else {
            val currentSec = FocusTimerHolder.remainingSeconds[selectedType]
                ?: ((FocusTimerHolder.configuredMinutes[selectedType] ?: selectedType.defaultMinutes) * 60)
            val secToRun = if (currentSec > 0) {
                currentSec
            } else {
                (FocusTimerHolder.configuredMinutes[selectedType] ?: selectedType.defaultMinutes) * 60
            }
            FocusTimerHolder.remainingSeconds[selectedType] = secToRun
            FocusTimerHolder.runningType = selectedType
            FocusTimerHolder.targetEndMillis = now + secToRun * 1000L
        }
        uiTick += 1L
    }

    LaunchedEffect(isCurrentRunning, selectedSound) {
        FocusTimerHolder.selectedSound = selectedSound
        if (isCurrentRunning && selectedSound != AmbientSoundType.NONE) {
            ambientSoundManager.play(selectedSound)
        } else {
            ambientSoundManager.stop()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            ambientSoundManager.stop()
        }
    }

    LaunchedEffect(FocusTimerHolder.runningType) {
        while (FocusTimerHolder.runningType != null) {
            syncRemainingWithClock()
            uiTick += 1L
            delay(500L)
        }
    }

    val displayMinutes = currentRemaining / 60
    val displaySeconds = currentRemaining % 60
    val formattedClock = String.format(Locale.US, "%02d:%02d", displayMinutes, displaySeconds)

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "Odak Modu",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Odak noktanı belirle, her sekmenin kendi süresini bağımsız yönet ve kesintisiz çalış.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Card(modifier = Modifier.weight(1f)) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("Tamamlanan Odak", style = MaterialTheme.typography.labelMedium)
                        Text(
                            text = "$completedSessions seans",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Card(modifier = Modifier.weight(1f)) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("Toplam Süre", style = MaterialTheme.typography.labelMedium)
                        Text(
                            text = "$totalFocusMinutes dk",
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
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        FocusSessionType.entries.forEach { type ->
                            FilterChip(
                                selected = selectedType == type,
                                onClick = { selectTab(type) },
                                label = { Text(type.label) }
                            )
                        }
                    }

                    Text(
                        text = formattedClock,
                        style = MaterialTheme.typography.displayLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.Start,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Arka Plan Çalışma Sesi",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            AmbientSoundType.entries.forEach { sound ->
                                FilterChip(
                                    selected = selectedSound == sound,
                                    onClick = { selectedSound = sound },
                                    label = { Text(sound.label) }
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = focusTopicNote,
                        onValueChange = {
                            focusTopicNote = it
                            runCatching {
                                prefs.edit().putString("last_focus_topic", it).apply()
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        label = { Text("Odak noktası (örn. Türev soru çözümü)") }
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = customMinutesInput,
                            onValueChange = { customMinutesInput = it.filter(Char::isDigit) },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            label = { Text("Serbest süre (dk)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                        )
                        OutlinedButton(
                            onClick = {
                                val parsed = customMinutesInput.toIntOrNull()
                                if (parsed != null && parsed > 0) {
                                    applyCustomMinutesForCurrentTab(parsed)
                                }
                            }
                        ) {
                            Text("Uygula")
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val actionLabel = when {
                            isCurrentRunning -> "Duraklat"
                            currentRemaining < (FocusTimerHolder.configuredMinutes[selectedType] ?: selectedType.defaultMinutes) * 60 && currentRemaining > 0 -> "Devam Et"
                            else -> "Başlat"
                        }
                        Button(onClick = { toggleStartPause() }) {
                            Text(actionLabel)
                        }
                        OutlinedButton(onClick = { resetCurrentTab() }) {
                            Text("Sıfırla")
                        }
                    }
                }
            }
        }
    }
}