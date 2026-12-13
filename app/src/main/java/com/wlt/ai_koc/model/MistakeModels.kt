package com.wlt.ai_koc.model

data class MistakeQuestionItem(
    val id: Long = 0L,
    val examType: String,
    val subject: String,
    val topic: String,
    val sourceName: String,
    val questionNote: String,
    val solutionNote: String,
    val createdAtMillis: Long = System.currentTimeMillis()
)