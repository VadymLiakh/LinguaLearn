package ua.kpi.lingualearn.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** Локальна модель даних (Room). Розділ 4: моделі даних для збереження інформації. */

@Entity(tableName = "courses")
data class CourseEntity(
    @PrimaryKey val code: String,
    val title: String,
    val nativeCode: String,
    val description: String,
    val lessonCount: Int,
)

@Entity(tableName = "lessons", indices = [Index("courseCode")])
data class LessonEntity(
    @PrimaryKey val id: Long,
    val courseCode: String,
    val orderIndex: Int,
    val title: String,
    val topic: String,
    val level: String,
)

@Entity(tableName = "words", indices = [Index("lessonId")])
data class WordEntity(
    @PrimaryKey val id: Long,
    val lessonId: Long,
    val term: String,
    val translation: String,
    val transcription: String,
    val example: String,
    val level: String,
)

/** Наскільки добре користувач знає слово уроку (оновлюється після кожної вправи). */
@Entity(tableName = "word_progress")
data class WordProgressEntity(
    @PrimaryKey val wordId: Long,
    val correctCount: Int = 0,
    val wrongCount: Int = 0,
    val strength: Int = 0,          // 0..5: 3 і більше вважаємо «вивченим»
    val lastSeenAt: Long = 0,
)

/** Результат проходження набору вправ. synced = false — ще не відправлено на сервер. */
@Entity(tableName = "results", indices = [Index("lessonId"), Index("synced")])
data class ResultEntity(
    @PrimaryKey val clientId: String,
    val lessonId: Long?,
    val courseCode: String,
    val exerciseType: String,
    val correct: Int,
    val total: Int,
    val xp: Int,
    val durationSec: Int,
    val timestamp: Long,
    val synced: Boolean = false,
)

/** Слово, збережене користувачем з перекладача (особистий словник, повторення за системою Лейтнера). */
@Entity(tableName = "saved_words", indices = [Index(value = ["term", "sourceLang", "targetLang"], unique = true)])
data class SavedWordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val term: String,
    val translation: String,
    val sourceLang: String,
    val targetLang: String,
    val transcription: String = "",
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val box: Int = 1,               // коробка Лейтнера 1..5
    val nextReviewAt: Long = 0,
)

/** Проєкція: найкращий результат по уроку. */
data class LessonProgress(
    val lessonId: Long,
    val bestPercent: Int,
    val attempts: Int,
)
