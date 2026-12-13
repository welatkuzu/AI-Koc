package com.wlt.ai_koc.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.wlt.ai_koc.data.local.AppDatabase
import com.wlt.ai_koc.data.local.ExamResultEntity
import com.wlt.ai_koc.model.ExamType
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class StudyCoachViewModel(application: Application) : AndroidViewModel(application) {

    private val examDao = AppDatabase.getInstance(application).examDao()

    private val _selectedExamType = MutableStateFlow(ExamType.YKS)
    val selectedExamType: StateFlow<ExamType> = _selectedExamType.asStateFlow()

    private val _selectedTrendSubject = MutableStateFlow<String?>(null)
    val selectedTrendSubject: StateFlow<String?> = _selectedTrendSubject.asStateFlow()

    val examResults: StateFlow<List<ExamResultEntity>> = _selectedExamType
        .flatMapLatest { examType ->
            examDao.observeExamsByExamType(examType.name)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    val filteredTrendExams: StateFlow<List<ExamResultEntity>> = combine(
        examResults,
        _selectedTrendSubject
    ) { exams, subject ->
        if (subject.isNullOrBlank() || subject.equals("Tümü", ignoreCase = true)) {
            exams
        } else {
            exams.filter { it.subject.equals(subject, ignoreCase = true) }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    fun selectExamType(examType: ExamType) {
        if (_selectedExamType.value != examType) {
            _selectedExamType.value = examType
            _selectedTrendSubject.value = null
        }
    }

    fun selectTrendSubject(subject: String?) {
        _selectedTrendSubject.value = subject
    }

    fun addExamResult(
        examType: ExamType,
        title: String,
        subject: String,
        correct: Int,
        wrong: Int,
        blank: Int,
        dateMillis: Long = System.currentTimeMillis()
    ) {
        val netScore = (correct - (wrong / 4.0)).coerceAtLeast(0.0)
        viewModelScope.launch {
            examDao.insertExam(
                ExamResultEntity(
                    examType = examType.name,
                    title = title.trim().ifEmpty { "Deneme" },
                    dateMillis = dateMillis,
                    subject = subject.trim().ifEmpty { "Genel" },
                    correct = correct.coerceAtLeast(0),
                    wrong = wrong.coerceAtLeast(0),
                    blank = blank.coerceAtLeast(0),
                    netScore = netScore
                )
            )
        }
    }

    fun deleteExamResult(exam: ExamResultEntity) {
        viewModelScope.launch {
            examDao.deleteExam(exam)
        }
    }
}