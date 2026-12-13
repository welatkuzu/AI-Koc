package com.wlt.ai_koc.pdf

import android.content.ContentValues
import android.content.Context
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.wlt.ai_koc.model.MistakeQuestionItem
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object MistakePdfExporter {

    fun exportToPdf(context: Context, items: List<MistakeQuestionItem>): Result<String> {
        if (items.isEmpty()) {
            return Result.failure(IllegalArgumentException("PDF'e aktarılacak hatalı soru bulunamadı."))
        }

        return try {
            val document = PdfDocument()
            val pageWidth = 595   // A4 ~72dpi
            val pageHeight = 842
            val margin = 40f
            val contentWidth = pageWidth - margin * 2

            val titlePaint = Paint().apply {
                textSize = 18f
                isFakeBoldText = true
            }
            val metaPaint = Paint().apply {
                textSize = 11f
                isFakeBoldText = true
            }
            val bodyPaint = Paint().apply {
                textSize = 11f
            }

            var pageNumber = 1
            var pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
            var page = document.startPage(pageInfo)
            var canvas = page.canvas
            var y = margin + 10f

            val dateStr = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault()).format(Date())
            canvas.drawText("AI-Koç - Hatalı Sorular Kütüphanesi", margin, y, titlePaint)
            y += 22f
            canvas.drawText("Oluşturulma Tarihi: $dateStr  |  Toplam Soru: ${items.size}", margin, y, bodyPaint)
            y += 24f

            fun wrapLines(text: String, paint: Paint, maxWidth: Float): List<String> {
                if (text.isBlank()) return emptyList()
                val words = text.trim().split(Regex("\\s+"))
                val lines = mutableListOf<String>()
                var currentLine = ""

                for (word in words) {
                    val candidate = if (currentLine.isEmpty()) word else "$currentLine $word"
                    if (paint.measureText(candidate) <= maxWidth) {
                        currentLine = candidate
                    } else {
                        if (currentLine.isNotEmpty()) lines.add(currentLine)
                        currentLine = word
                    }
                }
                if (currentLine.isNotEmpty()) lines.add(currentLine)
                return lines
            }

            items.forEachIndexed { index, item ->
                val header = "${index + 1}. [${item.examType}] ${item.subject} - ${item.topic} (${item.sourceName})"
                val qLines = wrapLines("Soru Notu: ${item.questionNote}", bodyPaint, contentWidth)
                val sLines = wrapLines("Çözüm / İpucu: ${item.solutionNote}", bodyPaint, contentWidth)
                val neededHeight = 20f + (qLines.size + sLines.size) * 16f + 18f

                if (y + neededHeight > pageHeight - margin) {
                    document.finishPage(page)
                    pageNumber += 1
                    pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
                    page = document.startPage(pageInfo)
                    canvas = page.canvas
                    y = margin + 10f
                }

                canvas.drawText(header, margin, y, metaPaint)
                y += 16f

                qLines.forEach { line ->
                    canvas.drawText(line, margin, y, bodyPaint)
                    y += 15f
                }
                sLines.forEach { line ->
                    canvas.drawText(line, margin, y, bodyPaint)
                    y += 15f
                }
                y += 14f
            }

            document.finishPage(page)

            val fileName = "AI_Koc_Hatalı_Sorular_${System.currentTimeMillis()}.pdf"
            val savedPath = writePdfFile(context, document, fileName)
            document.close()

            Result.success(savedPath)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun writePdfFile(context: Context, document: PdfDocument, fileName: String): String {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                put(MediaStore.Downloads.MIME_TYPE, "application/pdf")
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: throw IllegalStateException("PDF dosyası için kayıt alanı oluşturulamadı.")

            resolver.openOutputStream(uri)?.use { out ->
                document.writeTo(out)
            } ?: throw IllegalStateException("PDF çıktı akışı açılamadı.")

            values.clear()
            values.put(MediaStore.Downloads.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            return "Downloads/$fileName"
        } else {
            @Suppress("DEPRECATION")
            val downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
            if (!downloadsDir.exists()) downloadsDir.mkdirs()
            val outFile = File(downloadsDir, fileName)
            FileOutputStream(outFile).use { fos ->
                document.writeTo(fos)
            }
            return outFile.absolutePath
        }
    }
}