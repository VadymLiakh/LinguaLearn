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
)

@Serializable
data class ResultDto(
    val clientId: String,      // UUID, згенерований на пристрої: захист від дублювання при повторній синхронізації
    val lessonId: Long?,
    val exerciseType: String,  // LESSON, PLACEMENT, REVIEW
    val correct: Int,
    val total: Int,
    val xp: Int,
    val durationSec: Int,
    val timestamp: Long,
)

@Serializable
data class SyncRequest(val results: List<ResultDto>)

@Serializable
data class SyncResponse(val accepted: Int, val duplicates: Int)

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
