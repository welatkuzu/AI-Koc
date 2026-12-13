package com.wlt.ai_koc.data.local

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

data class ExamRecord(
    val id: Long = 0,
    val examType: String,
    val title: String,
    val netScore: Double,
    val dateLabel: String
)

class ExamStorage(context: Context) : SQLiteOpenHelper(
    context.applicationContext,
    "ai_koc_exams.db",
    null,
    1
) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS exam_results (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                exam_type TEXT NOT NULL,
                title TEXT NOT NULL,
                net_score REAL NOT NULL,
                date_label TEXT NOT NULL
            )
            """.trimIndent()
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS exam_results")
        onCreate(db)
    }

    fun insertExamRecord(
        examType: String,
        title: String,
        netScore: Double,
        dateLabel: String
    ): Long {
        val values = ContentValues().apply {
            put("exam_type", examType)
            put("title", title)
            put("net_score", netScore)
            put("date_label", dateLabel)
        }
        return writableDatabase.insert("exam_results", null, values)
    }

    fun updateExamRecord(
        id: Long,
        title: String,
        netScore: Double,
        dateLabel: String
    ): Int {
        val values = ContentValues().apply {
            put("title", title)
            put("net_score", netScore)
            put("date_label", dateLabel)
        }
        return writableDatabase.update(
            "exam_results",
            values,
            "id = ?",
            arrayOf(id.toString())
        )
    }

    fun deleteExamRecord(id: Long): Int {
        return writableDatabase.delete(
            "exam_results",
            "id = ?",
            arrayOf(id.toString())
        )
    }

    fun getExamRecords(examType: String): List<ExamRecord> {
        val list = mutableListOf<ExamRecord>()
        readableDatabase.rawQuery(
            "SELECT id, exam_type, title, net_score, date_label FROM exam_results WHERE exam_type = ? ORDER BY id ASC",
            arrayOf(examType)
        ).use { cursor ->
            while (cursor.moveToNext()) {
                list.add(
                    ExamRecord(
                        id = cursor.getLong(0),
                        examType = cursor.getString(1),
                        title = cursor.getString(2),
                        netScore = cursor.getDouble(3),
                        dateLabel = cursor.getString(4)
                    )
                )
            }
        }
        return list
    }
}