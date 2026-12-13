package com.wlt.ai_koc.data.local

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.wlt.ai_koc.model.MistakeQuestionItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

class MistakeStorage(context: Context) : SQLiteOpenHelper(
    context.applicationContext,
    "ai_koc_mistakes.db",
    null,
    1
) {
    private val _mistakes = MutableStateFlow<List<MistakeQuestionItem>>(emptyList())
    val mistakes: Flow<List<MistakeQuestionItem>> = _mistakes.asStateFlow()

    init {
        refreshMistakes()
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS mistake_questions (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                exam_type TEXT NOT NULL,
                subject TEXT NOT NULL,
                topic TEXT NOT NULL,
                source_name TEXT NOT NULL,
                question_note TEXT NOT NULL,
                solution_note TEXT NOT NULL,
                created_at_millis INTEGER NOT NULL
            )
            """.trimIndent()
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS mistake_questions")
        onCreate(db)
    }

    fun refreshMistakes() {
        val list = mutableListOf<MistakeQuestionItem>()
        readableDatabase.rawQuery(
            """
            SELECT id, exam_type, subject, topic, source_name, question_note, solution_note, created_at_millis
            FROM mistake_questions
            ORDER BY id DESC
            """.trimIndent(),
            null
        ).use { cursor ->
            while (cursor.moveToNext()) {
                list.add(
                    MistakeQuestionItem(
                        id = cursor.getLong(0),
                        examType = cursor.getString(1),
                        subject = cursor.getString(2),
                        topic = cursor.getString(3),
                        sourceName = cursor.getString(4),
                        questionNote = cursor.getString(5),
                        solutionNote = cursor.getString(6),
                        createdAtMillis = cursor.getLong(7)
                    )
                )
            }
        }
        _mistakes.value = list
    }

    fun addMistake(item: MistakeQuestionItem) {
        val values = ContentValues().apply {
            put("exam_type", item.examType)
            put("subject", item.subject)
            put("topic", item.topic)
            put("source_name", item.sourceName)
            put("question_note", item.questionNote)
            put("solution_note", item.solutionNote)
            put("created_at_millis", item.createdAtMillis)
        }
        writableDatabase.insert("mistake_questions", null, values)
        refreshMistakes()
    }

    fun deleteMistake(id: Long) {
        writableDatabase.delete("mistake_questions", "id = ?", arrayOf(id.toString()))
        refreshMistakes()
    }
}
