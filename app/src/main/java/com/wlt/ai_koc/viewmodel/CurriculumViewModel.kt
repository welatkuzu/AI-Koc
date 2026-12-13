package com.wlt.ai_koc.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.wlt.ai_koc.data.local.CurriculumStorage
import com.wlt.ai_koc.model.ExamType
import com.wlt.ai_koc.model.TopicItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class CurriculumViewModel(application: Application) : AndroidViewModel(application) {
    private val storage = CurriculumStorage(application)

    private val _selectedExam = MutableStateFlow(ExamType.YKS)
    val selectedExam: StateFlow<ExamType> = _selectedExam.asStateFlow()

    val topics: StateFlow<List<TopicItem>> = combine(
        _selectedExam,
        storage.allTopics
    ) { exam, all ->
        all.filter { it.examType == exam.name }.map { it.toTopicItem() }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val sources: StateFlow<List<String>> = storage.sources.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    fun selectExam(exam: ExamType) {
        _selectedExam.value = exam
    }

    fun toggleTopicCompleted(topicId: String, completed: Boolean) {
        val idLong = topicId.toLongOrNull() ?: return
        viewModelScope.launch {
            storage.setTopicCompleted(idLong, completed)
        }
    }

    fun addTestResult(topicId: String, correct: Int, wrong: Int, blank: Int) {
        val idLong = topicId.toLongOrNull() ?: return
        viewModelScope.launch {
            storage.addTestResult(idLong, correct, wrong, blank)
        }
    }

    fun addSource(name: String) {
        viewModelScope.launch {
            storage.addSource(name)
        }
    }
}