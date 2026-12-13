package com.wlt.ai_koc.model

enum class ExamType(val title: String) {
    YKS("YKS"),
    LGS("LGS"),
    KPSS("KPSS"),
    YDS("YDS"),
    DGS("DGS")
}

data class TopicItem(
    val id: String,
    val subject: String,
    val name: String,
    val isCompleted: Boolean = false,
    val totalCorrect: Int = 0,
    val totalWrong: Int = 0,
    val totalBlank: Int = 0
) {
    val totalQuestions: Int
        get() = totalCorrect + totalWrong + totalBlank

    val accuracyPercent: Int
        get() = if (totalQuestions == 0) 0
        else ((totalCorrect.toFloat() / totalQuestions.toFloat()) * 100f).toInt()
}

