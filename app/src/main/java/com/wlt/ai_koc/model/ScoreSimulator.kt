package com.wlt.ai_koc.model

import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

data class SimulationResult(
    val examTitle: String,
    val estimatedScore: Double,
    val maxScore: Double,
    val estimatedRank: Int,
    val netGapToTarget: Double,
    val evaluationText: String
)

object ScoreSimulator {

    fun getMaxNetForExam(examType: ExamType): Double {
        return when (examType) {
            ExamType.YKS -> 120.0
            ExamType.LGS -> 90.0
            ExamType.KPSS -> 120.0
            ExamType.YDS -> 80.0
            ExamType.DGS -> 100.0
        }
    }

    fun getDefaultTargetNet(examType: ExamType): Double {
        return when (examType) {
            ExamType.YKS -> 95.0
            ExamType.LGS -> 75.0
            ExamType.KPSS -> 90.0
            ExamType.YDS -> 64.0
            ExamType.DGS -> 75.0
        }
    }

    fun simulate(
        examType: ExamType,
        currentNet: Double,
        targetNet: Double
    ): SimulationResult {
        val maxNet = getMaxNetForExam(examType)
        val safeNet = currentNet.coerceIn(0.0, maxNet)
        val safeTarget = targetNet.coerceIn(0.0, maxNet)
        val ratio = safeNet / maxNet

        val (baseScore, maxScore, candidatePool) = when (examType) {
            ExamType.YKS -> Triple(140.0, 500.0, 2_500_000)
            ExamType.LGS -> Triple(190.0, 500.0, 1_000_000)
            ExamType.KPSS -> Triple(45.0, 100.0, 1_400_000)
            ExamType.YDS -> Triple(0.0, 100.0, 150_000)
            ExamType.DGS -> Triple(140.0, 360.0, 280_000)
        }

        val estimatedScore = (baseScore + (maxScore - baseScore) * ratio)
            .coerceIn(baseScore, maxScore)

        val rankFraction = (1.0 - ratio).coerceIn(0.0005, 1.0)
        val curvedFraction = rankFraction * rankFraction
        val estimatedRank = max(1, (candidatePool * curvedFraction).roundToInt())

        val netGap = max(0.0, safeTarget - safeNet)

        val evaluation = when {
            netGap == 0.0 -> "Tebrikler! ${examType.title} için belirlediğin hedef net seviyesine ulaştın veya üzerine çıktın."
            netGap <= 5.0 -> "Hedefine yalnızca ${String.format(Locale.US, "%.2f", netGap)} net kaldı. Hatalı sorular kütüphanesindeki tekrarlarla bu farkı hızla kapatabilirsin."
            netGap <= 15.0 -> "Hedefin için ${String.format(Locale.US, "%.2f", netGap)} netlik bir artış gerekiyor. En düşük doğruluk oranına sahip derse odaklanmak en hızlı puan artışını sağlar."
            else -> "Hedefine ${String.format(Locale.US, "%.2f", netGap)} net mesafe var. Düzenli konu tamamlama ve haftalık deneme analizi ile kademeli net artışı planla."
        }

        return SimulationResult(
            examTitle = examType.title,
            estimatedScore = estimatedScore,
            maxScore = maxScore,
            estimatedRank = estimatedRank,
            netGapToTarget = netGap,
            evaluationText = evaluation
        )
    }
}