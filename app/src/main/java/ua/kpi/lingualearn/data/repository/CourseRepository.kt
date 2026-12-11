package ua.kpi.lingualearn.data.repository

import kotlinx.coroutines.flow.Flow
import ua.kpi.lingualearn.data.local.ContentDao
import ua.kpi.lingualearn.data.local.CourseEntity
import ua.kpi.lingualearn.data.local.LessonEntity
import ua.kpi.lingualearn.data.local.WordEntity
import ua.kpi.lingualearn.data.remote.NetworkModule
import ua.kpi.lingualearn.shared.CourseDto
import ua.kpi.lingualearn.shared.LessonDto
import ua.kpi.lingualearn.shared.Placement
import ua.kpi.lingualearn.shared.PlacementQuestionDto
import ua.kpi.lingualearn.shared.SeedData

/** Джерело, з якого отримано дані під час останнього оновлення. */
enum class DataSource { SERVER, CACHE }

/**
 * Репозиторій навчального контенту за принципом offline-first:
 * інтерфейс завжди читає дані з Room (Flow), а мережа лише оновлює кеш.
 * Розділ 5: механізми отримання та оновлення даних.
 */
class CourseRepository(
    private val dao: ContentDao,
    private val network: NetworkModule,
) {
    fun observeCourses(): Flow<List<CourseEntity>> = dao.observeCourses()

    fun observeLessons(courseCode: String): Flow<List<LessonEntity>> = dao.observeLessons(courseCode)

    suspend fun lesson(id: Long): LessonEntity? = dao.lesson(id)

    suspend fun words(lessonId: Long): List<WordEntity> = dao.words(lessonId)

    suspend fun wordsOfCourse(courseCode: String): List<WordEntity> = dao.wordsOfCourse(courseCode)

    /** Слова з пройдених розділів для повторення (найслабші першими). */
    suspend fun wordsToRepeat(courseCode: String, limit: Int): List<WordEntity> =
        if (limit <= 0) emptyList() else dao.weakestSeenWords(courseCode, limit)

    /**
     * Заповнює БД вбудованим контентом, щоб застосунок працював без сервера.
     * Виконується при кожному запуску (upsert), тому після оновлення застосунку з'являються нові уроки.
     */
    suspend fun ensureSeeded() {
        save(SeedData.courses, SeedData.lessons)
    }

    /** Завантажує свіжий контент із сервера. У разі помилки залишається локальний кеш. */
    suspend fun refresh(): Result<DataSource> = runCatching {
        val courses = network.linguaApi.courses()
        val lessons = courses.flatMap { network.linguaApi.lessons(it.code, words = true) }
        save(courses, lessons)
        DataSource.SERVER
    }.recoverCatching {
        ensureSeeded()
        DataSource.CACHE
    }

    suspend fun placementQuestions(courseCode: String): List<PlacementQuestionDto> =
        runCatching { network.linguaApi.placement(courseCode) }
            .getOrElse { Placement.generate(courseCode) }

    private suspend fun save(courses: List<CourseDto>, lessons: List<LessonDto>) {
        dao.replaceContent(
            courses = courses.map { it.toEntity() },
            lessons = lessons.map { it.toEntity() },
            words = lessons.flatMap { l -> l.words.map { it.toEntity(l.id) } },
        )
    }
}
