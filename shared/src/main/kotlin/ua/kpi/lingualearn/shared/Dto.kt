package ua.kpi.lingualearn.shared

import kotlinx.serialization.Serializable

/**
 * Об'єкти передачі даних (DTO), спільні для мобільного застосунку і сервера.
 * Обидві сторони серіалізують їх у JSON через kotlinx.serialization,
 * тому формат REST API описаний в одному місці.
 */

@Serializable
data class RegisterRequest(val email: String, val password: String, val displayName: String)

@Serializable
data class LoginRequest(val email: String, val password: String)

@Serializable
data class UserDto(val id: Long, val email: String, val displayName: String, val createdAt: Long)

@Serializable
data class AuthResponse(val token: String, val user: UserDto)

@Serializable
data class ErrorResponse(val error: String)

@Serializable
data class CourseDto(
    val code: String,          // ISO-код мови, що вивчається: "en", "de", "es"
    val title: String,         // "Англійська"
    val nativeCode: String,    // мова користувача: "uk"
    val description: String,
    val lessonCount: Int = 0,
)

@Serializable
data class WordDto(
    val id: Long,
    val term: String,
    val translation: String,
    val transcription: String = "",
    val example: String = "",
    val level: String = "A1",
)

@Serializable
data class LessonDto(
    val id: Long,
    val courseCode: String,
    val orderIndex: Int,
    val title: String,
    val topic: String,
    val level: String,
    val words: List<WordDto> = emptyList(),
)

@Serializable
data class PlacementQuestionDto(
    val id: Long,
    val prompt: String,
    val options: List<String>,
    val correctIndex: Int,
    val level: String,
    val kind: String = "GAP",       // GAP, WORD, MEANING, READING
    val instruction: String = "",   // завдання українською: «Оберіть правильну форму»
    val context: String = "",       // текст для читання (для READING)
)

@Serializable
data class ResultDto(
    val clientId: String,      // UUID, згенерований на пристрої: захист від дублювання при повторній синхронізації
    // null для тесту рівня, повторення і заліку. Значення за замовчуванням потрібне, бо застосунок
    // не надсилає null-поля (explicitNulls = false), і без нього сервер не розбирав такий запит.
    val lessonId: Long? = null,
    val exerciseType: String,  // LESSON, GRAMMAR, REVIEW, EXAM, PLACEMENT
    val correct: Int,
    val total: Int,
    val xp: Int,
    val durationSec: Int,
    val timestamp: Long,
)

@Serializable
data class SyncRequest(val results: List<ResultDto>)

@Serializable
/** [rejected] — записи з некоректними даними: їх не збережено, але й повторно надсилати не треба. */
data class SyncResponse(val accepted: Int, val duplicates: Int, val rejected: Int = 0)

@Serializable
data class DayStatDto(val day: String, val xp: Int, val exercises: Int)

@Serializable
data class StatsDto(
    val totalXp: Int,
    val totalExercises: Int,
    val accuracy: Double,
    val currentStreak: Int,
    val bestStreak: Int,
    val lastDays: List<DayStatDto>,
)

/** Приклад до граматичного правила: речення та його переклад. */
@Serializable
data class GrammarExampleDto(val sentence: String, val translation: String)

/**
 * Речення для вправи «Склади речення»: користувач розставляє слова-плитки в правильному порядку.
 * [distractors] — зайві слова (неправильні форми), [alternatives] — інші допустимі варіанти порядку слів.
 */
@Serializable
data class SentenceDto(
    val id: Long,
    val text: String,
    val translation: String,
    val distractors: List<String> = emptyList(),
    val alternatives: List<String> = emptyList(),
)

/** Вправа «Встав пропущене»: речення з пропуском ___ і варіанти граматичної форми. */
@Serializable
data class GapDto(
    val id: Long,
    val sentence: String,
    val translation: String,
    val options: List<String>,
    val correctIndex: Int,
)

/** Граматична тема курсу: пояснення правила, приклади і вправи на побудову речень. */
@Serializable
data class GrammarTopicDto(
    val id: Long,
    val courseCode: String,
    val orderIndex: Int,
    val title: String,
    val level: String,
    val rule: String,
    val examples: List<GrammarExampleDto> = emptyList(),
    val sentences: List<SentenceDto> = emptyList(),
    val gaps: List<GapDto> = emptyList(),
)
