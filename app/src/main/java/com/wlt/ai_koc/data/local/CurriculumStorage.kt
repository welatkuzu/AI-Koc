package com.wlt.ai_koc.data.local

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.wlt.ai_koc.model.ExamType
import com.wlt.ai_koc.model.TopicItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

data class StoredTopicEntity(
    val id: Long,
    val examType: String,
    val subject: String,
    val name: String,
    val isCompleted: Boolean,
    val totalCorrect: Int,
    val totalWrong: Int,
    val totalBlank: Int
) {
    val totalSolved: Int
        get() = totalCorrect + totalWrong + totalBlank

    val needsReview: Boolean
        get() = !isCompleted || totalWrong > 0 || totalBlank > 0

    fun toTopicItem(): TopicItem {
        return TopicItem(
            id = id.toString(),
            subject = subject,
            name = name,
            isCompleted = isCompleted,
            totalCorrect = totalCorrect,
            totalWrong = totalWrong,
            totalBlank = totalBlank
        )
    }
}

class CurriculumStorage(context: Context) : SQLiteOpenHelper(
    context.applicationContext,
    "ai_koc_curriculum.db",
    null,
    4
) {
    private val _allTopics = MutableStateFlow<List<StoredTopicEntity>>(emptyList())
    val allTopics: Flow<List<StoredTopicEntity>> = _allTopics.asStateFlow()

    private val _sources = MutableStateFlow<List<String>>(emptyList())
    val sources: Flow<List<String>> = _sources.asStateFlow()

    init {
        seedInitialDataIfNeeded()
        refreshAll()
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS topics (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                exam_type TEXT NOT NULL,
                subject TEXT NOT NULL,
                name TEXT NOT NULL,
                is_completed INTEGER NOT NULL DEFAULT 0,
                total_correct INTEGER NOT NULL DEFAULT 0,
                total_wrong INTEGER NOT NULL DEFAULT 0,
                total_blank INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS sources (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                name TEXT NOT NULL UNIQUE
            )
            """.trimIndent()
        )
        createOrReplaceTopicPerformanceView(db)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP VIEW IF EXISTS $VIEW_TOPIC_PERFORMANCE")
        db.execSQL("DROP TABLE IF EXISTS topics")
        db.execSQL("DROP TABLE IF EXISTS sources")
        onCreate(db)
        seedInitialDataInDb(db)
    }

    fun createOrReplaceTopicPerformanceView(db: SQLiteDatabase = writableDatabase) {
        db.execSQL("DROP VIEW IF EXISTS $VIEW_TOPIC_PERFORMANCE")
        db.execSQL(
            """
            CREATE VIEW IF NOT EXISTS $VIEW_TOPIC_PERFORMANCE AS
            SELECT
                id,
                exam_type,
                subject,
                name,
                is_completed,
                total_correct,
                total_wrong,
                total_blank,
                (total_correct + total_wrong + total_blank) AS total_solved,
                CASE
                    WHEN is_completed = 0 OR total_wrong > 0 OR total_blank > 0 THEN 1
                    ELSE 0
                END AS needs_review
            FROM topics
            """.trimIndent()
        )
    }

    private fun seedInitialDataIfNeeded() {
        createOrReplaceTopicPerformanceView(writableDatabase)

        val countCursor = readableDatabase.rawQuery("SELECT COUNT(*) FROM topics", null)
        var topicCount = 0
        countCursor.use {
            if (it.moveToFirst()) topicCount = it.getInt(0)
        }
        if (topicCount == 0) {
            seedInitialDataInDb(writableDatabase)
        }

        val sourceCursor = readableDatabase.rawQuery("SELECT COUNT(*) FROM sources", null)
        var sourceCount = 0
        sourceCursor.use {
            if (it.moveToFirst()) sourceCount = it.getInt(0)
        }

        if (sourceCount == 0) {
            listOf("3D Yayınları", "Bilgi Sarmal", "Orijinal Yayınları").forEach { src ->
                val values = ContentValues().apply { put("name", src) }
                writableDatabase.insertWithOnConflict("sources", null, values, SQLiteDatabase.CONFLICT_IGNORE)
            }
        }
    }

    private fun seedInitialDataInDb(db: SQLiteDatabase) {
        val defaultTopics = listOf(
            // YKS - Matematik (9 konu)
            Triple(ExamType.YKS.name, "Matematik", "Temel Kavramlar"),
            Triple(ExamType.YKS.name, "Matematik", "Sayı Basamakları ve Bölünebilme"),
            Triple(ExamType.YKS.name, "Matematik", "Üslü ve Köklü Sayılar"),
            Triple(ExamType.YKS.name, "Matematik", "Oran-Orantı ve Problemler"),
            Triple(ExamType.YKS.name, "Matematik", "Fonksiyonlar ve Polinomlar"),
            Triple(ExamType.YKS.name, "Matematik", "Trigonometri"),
            Triple(ExamType.YKS.name, "Matematik", "Logaritma ve Diziler"),
            Triple(ExamType.YKS.name, "Matematik", "Limit ve Türev"),
            Triple(ExamType.YKS.name, "Matematik", "İntegral"),

            // YKS - Türkçe (6 konu)
            Triple(ExamType.YKS.name, "Türkçe", "Sözcükte ve Cümlede Anlam"),
            Triple(ExamType.YKS.name, "Türkçe", "Paragraf Teknikleri"),
            Triple(ExamType.YKS.name, "Türkçe", "Ses Bilgisi ve Yazım Kuralları"),
            Triple(ExamType.YKS.name, "Türkçe", "Noktalama İşaretleri"),
            Triple(ExamType.YKS.name, "Türkçe", "Sözcük Türleri"),
            Triple(ExamType.YKS.name, "Türkçe", "Cümle Ögeleri ve Çatısı"),

            // YKS - Fizik (6 konu)
            Triple(ExamType.YKS.name, "Fizik", "Fizik Bilimine Giriş ve Madde"),
            Triple(ExamType.YKS.name, "Fizik", "Hareket ve Kuvvet"),
            Triple(ExamType.YKS.name, "Fizik", "İş, Güç ve Enerji"),
            Triple(ExamType.YKS.name, "Fizik", "Optik ve Dalgalar"),
            Triple(ExamType.YKS.name, "Fizik", "Elektrik ve Manyetizma"),
            Triple(ExamType.YKS.name, "Fizik", "Çembersel Hareket ve Harmonik"),

            // YKS - Kimya (6 konu)
            Triple(ExamType.YKS.name, "Kimya", "Kimya Bilimi ve Atom"),
            Triple(ExamType.YKS.name, "Kimya", "Periyodik Sistem ve Etkileşimler"),
            Triple(ExamType.YKS.name, "Kimya", "Kimyasal Hesaplamalar ve Mol"),
            Triple(ExamType.YKS.name, "Kimya", "Asit, Baz ve Tuzlar"),
            Triple(ExamType.YKS.name, "Kimya", "Kimyasal Tepkimelerde Hız ve Denge"),
            Triple(ExamType.YKS.name, "Kimya", "Kimya ve Elektrik"),

            // YKS - Biyoloji (6 konu)
            Triple(ExamType.YKS.name, "Biyoloji", "Canlıların Temel Bileşenleri"),
            Triple(ExamType.YKS.name, "Biyoloji", "Hücre ve Bölünmeler"),
            Triple(ExamType.YKS.name, "Biyoloji", "Kalıtım ve Ekoloji"),
            Triple(ExamType.YKS.name, "Biyoloji", "İnsan Fizyolojisi - Sistemler"),
            Triple(ExamType.YKS.name, "Biyoloji", "Genden Proteine"),
            Triple(ExamType.YKS.name, "Biyoloji", "Bitki Biyolojisi ve Canlılar ve Çevre"),

            // LGS - Matematik (6 konu)
            Triple(ExamType.LGS.name, "Matematik", "Çarpanlar ve Katlar"),
            Triple(ExamType.LGS.name, "Matematik", "Üslü İfadeler"),
            Triple(ExamType.LGS.name, "Matematik", "Kareköklü İfadeler"),
            Triple(ExamType.LGS.name, "Matematik", "Veri Analizi"),
            Triple(ExamType.LGS.name, "Matematik", "Basit Olayların Olma Olasılığı"),
            Triple(ExamType.LGS.name, "Matematik", "Cebirsel İfadeler ve Doğrusal Denklemler"),

            // LGS - Fen Bilimleri (6 konu)
            Triple(ExamType.LGS.name, "Fen Bilimleri", "Mevsimler ve İklim"),
            Triple(ExamType.LGS.name, "Fen Bilimleri", "DNA ve Genetik Kod"),
            Triple(ExamType.LGS.name, "Fen Bilimleri", "Basınç"),
            Triple(ExamType.LGS.name, "Fen Bilimleri", "Madde ve Endüstri"),
            Triple(ExamType.LGS.name, "Fen Bilimleri", "Basit Makineler"),
            Triple(ExamType.LGS.name, "Fen Bilimleri", "Enerji Dönüşümleri ve Elektrik Yükleri"),

            // LGS - Türkçe (5 konu)
            Triple(ExamType.LGS.name, "Türkçe", "Sözcükte ve Cümlede Anlam"),
            Triple(ExamType.LGS.name, "Türkçe", "Paragraf ve Metin Türleri"),
            Triple(ExamType.LGS.name, "Türkçe", "Fiilimsiler"),
            Triple(ExamType.LGS.name, "Türkçe", "Cümle Ögeleri"),
            Triple(ExamType.LGS.name, "Türkçe", "Sözel Mantık ve Görsel Okuma"),

            // LGS - İnkılap Tarihi (5 konu)
            Triple(ExamType.LGS.name, "İnkılap Tarihi", "Bir Kahraman Doğuyor"),
            Triple(ExamType.LGS.name, "İnkılap Tarihi", "Milli Uyanış"),
            Triple(ExamType.LGS.name, "İnkılap Tarihi", "Ya İstiklal Ya Ölüm"),
            Triple(ExamType.LGS.name, "İnkılap Tarihi", "Atatürkçülük ve Çağdaşlaşan Türkiye"),
            Triple(ExamType.LGS.name, "İnkılap Tarihi", "Demokratikleşme ve Atatürk Sonrası"),

            // KPSS - Türkçe (5 konu)
            Triple(ExamType.KPSS.name, "Türkçe", "Sözcük ve Cümlede Anlam"),
            Triple(ExamType.KPSS.name, "Türkçe", "Paragraf"),
            Triple(ExamType.KPSS.name, "Türkçe", "Ses, Yazım ve Noktalama"),
            Triple(ExamType.KPSS.name, "Türkçe", "Sözcük Türleri ve Cümle Bilgisi"),
            Triple(ExamType.KPSS.name, "Türkçe", "Sözel Mantık"),

            // KPSS - Matematik (5 konu)
            Triple(ExamType.KPSS.name, "Matematik", "Temel Kavramlar ve Sayılar"),
            Triple(ExamType.KPSS.name, "Matematik", "Rasyonel Sayılar ve Denklemler"),
            Triple(ExamType.KPSS.name, "Matematik", "Problemler"),
            Triple(ExamType.KPSS.name, "Matematik", "Sayısal Mantık ve Tablo-Grafik"),
            Triple(ExamType.KPSS.name, "Matematik", "Temel Geometri"),

            // KPSS - Tarih (5 konu)
            Triple(ExamType.KPSS.name, "Tarih", "İslamiyet Öncesi Türk Tarihi"),
            Triple(ExamType.KPSS.name, "Tarih", "İlk Türk-İslam Devletleri"),
            Triple(ExamType.KPSS.name, "Tarih", "Osmanlı Kültür ve Medeniyeti"),
            Triple(ExamType.KPSS.name, "Tarih", "Osmanlı Siyasi ve Kurtuluş Savaşı"),
            Triple(ExamType.KPSS.name, "Tarih", "Atatürk İlkeleri ve Çağdaş Tarih"),

            // KPSS - Coğrafya (5 konu)
            Triple(ExamType.KPSS.name, "Coğrafya", "Türkiye'nin Coğrafi Konumu ve Yeryüzü Şekilleri"),
            Triple(ExamType.KPSS.name, "Coğrafya", "Türkiye'de İklim, Bitki Örtüsü ve Toprak"),
            Triple(ExamType.KPSS.name, "Coğrafya", "Nüfus ve Yerleşme"),
            Triple(ExamType.KPSS.name, "Coğrafya", "Tarım, Hayvancılık ve Madenler"),
            Triple(ExamType.KPSS.name, "Coğrafya", "Ulaşım, Ticaret ve Bölgesel Kalkınma"),

            // YDS - İngilizce (6 konu)
            Triple(ExamType.YDS.name, "İngilizce", "Vocabulary & Phrasal Verbs"),
            Triple(ExamType.YDS.name, "İngilizce", "Tenses, Modals & Passive"),
            Triple(ExamType.YDS.name, "İngilizce", "Relative Clauses & Conjunctions"),
            Triple(ExamType.YDS.name, "İngilizce", "Cloze Test"),
            Triple(ExamType.YDS.name, "İngilizce", "Sentence Completion & Translation"),
            Triple(ExamType.YDS.name, "İngilizce", "Paragraph Comprehension & Restatement"),

            // DGS - Sayısal (5 konu)
            Triple(ExamType.DGS.name, "Sayısal", "Temel İşlemler ve Rasyonel Sayılar"),
            Triple(ExamType.DGS.name, "Sayısal", "Denklem Çözme ve Üslü-Köklü İfadeler"),
            Triple(ExamType.DGS.name, "Sayısal", "Oran-Orantı ve Problemler"),
            Triple(ExamType.DGS.name, "Sayısal", "Sayısal Mantık"),
            Triple(ExamType.DGS.name, "Sayısal", "Temel Geometri"),

            // DGS - Sözel (4 konu)
            Triple(ExamType.DGS.name, "Sözel", "Sözcük ve Cümlede Anlam"),
            Triple(ExamType.DGS.name, "Sözel", "Paragraf Analizi"),
            Triple(ExamType.DGS.name, "Sözel", "Sözel Mantık"),
            Triple(ExamType.DGS.name, "Sözel", "Akıl Yürütme ve İlişki Kurma")
        )

        defaultTopics.forEach { (exam, subject, name) ->
            val values = ContentValues().apply {
                put("exam_type", exam)
                put("subject", subject)
                put("name", name)
                put("is_completed", 0)
                put("total_correct", 0)
                put("total_wrong", 0)
                put("total_blank", 0)
            }
            db.insert("topics", null, values)
        }
    }

    fun getFilteredTopics(
        examType: String,
        subject: String? = null,
        onlyIncomplete: Boolean = false,
        onlyWithMistakesOrBlanks: Boolean = false
    ): List<StoredTopicEntity> {
        createOrReplaceTopicPerformanceView(readableDatabase)

        val whereClauses = mutableListOf("exam_type = ?")
        val args = mutableListOf(examType)

        if (!subject.isNullOrBlank() && subject != "Tümü") {
            whereClauses.add("subject = ?")
            args.add(subject)
        }
        if (onlyIncomplete) {
            whereClauses.add("is_completed = 0")
        }
        if (onlyWithMistakesOrBlanks) {
            whereClauses.add("(total_wrong > 0 OR total_blank > 0)")
        }

        val sql = """
            SELECT id, exam_type, subject, name, is_completed, total_correct, total_wrong, total_blank
            FROM $VIEW_TOPIC_PERFORMANCE
            WHERE ${whereClauses.joinToString(" AND ")}
            ORDER BY needs_review DESC, total_wrong DESC, id ASC
        """.trimIndent()

        val result = mutableListOf<StoredTopicEntity>()
        readableDatabase.rawQuery(sql, args.toTypedArray()).use { cursor ->
            while (cursor.moveToNext()) {
                result.add(
                    StoredTopicEntity(
                        id = cursor.getLong(0),
                        examType = cursor.getString(1),
                        subject = cursor.getString(2),
                        name = cursor.getString(3),
                        isCompleted = cursor.getInt(4) == 1,
                        totalCorrect = cursor.getInt(5),
                        totalWrong = cursor.getInt(6),
                        totalBlank = cursor.getInt(7)
                    )
                )
            }
        }
        return result
    }

    fun refreshAll() {
        createOrReplaceTopicPerformanceView(readableDatabase)

        val topicsList = mutableListOf<StoredTopicEntity>()
        readableDatabase.rawQuery(
            """
            SELECT id, exam_type, subject, name, is_completed, total_correct, total_wrong, total_blank
            FROM topics
            ORDER BY id ASC
            """.trimIndent(),
            null
        ).use { cursor ->
            while (cursor.moveToNext()) {
                topicsList.add(
                    StoredTopicEntity(
                        id = cursor.getLong(0),
                        examType = cursor.getString(1),
                        subject = cursor.getString(2),
                        name = cursor.getString(3),
                        isCompleted = cursor.getInt(4) == 1,
                        totalCorrect = cursor.getInt(5),
                        totalWrong = cursor.getInt(6),
                        totalBlank = cursor.getInt(7)
                    )
                )
            }
        }
        _allTopics.value = topicsList

        val sourceList = mutableListOf<String>()
        readableDatabase.rawQuery("SELECT name FROM sources ORDER BY id ASC", null).use { cursor ->
            while (cursor.moveToNext()) {
                sourceList.add(cursor.getString(0))
            }
        }
        _sources.value = sourceList
    }

    fun setTopicCompleted(topicId: Long, completed: Boolean) {
        val values = ContentValues().apply {
            put("is_completed", if (completed) 1 else 0)
        }
        writableDatabase.update("topics", values, "id = ?", arrayOf(topicId.toString()))
        refreshAll()
    }

    fun addTestResult(topicId: Long, correct: Int, wrong: Int, blank: Int) {
        writableDatabase.execSQL(
            """
            UPDATE topics
            SET total_correct = total_correct + ?,
                total_wrong = total_wrong + ?,
                total_blank = total_blank + ?
            WHERE id = ?
            """.trimIndent(),
            arrayOf(correct, wrong, blank, topicId)
        )
        refreshAll()
    }

    fun resetTopicStats(topicId: Long): Int {
        val values = ContentValues().apply {
            put("total_correct", 0)
            put("total_wrong", 0)
            put("total_blank", 0)
        }
        val updated = writableDatabase.update("topics", values, "id = ?", arrayOf(topicId.toString()))
        refreshAll()
        return updated
    }

    fun deleteTopic(topicId: Long): Int {
        val deleted = writableDatabase.delete("topics", "id = ?", arrayOf(topicId.toString()))
        refreshAll()
        return deleted
    }

    fun addSource(name: String) {
        val values = ContentValues().apply { put("name", name) }
        writableDatabase.insertWithOnConflict("sources", null, values, SQLiteDatabase.CONFLICT_IGNORE)
        refreshAll()
    }

    companion object {
        const val VIEW_TOPIC_PERFORMANCE = "v_topic_performance_summary"
    }
}