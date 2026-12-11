package ua.kpi.lingualearn.data.repository

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import ua.kpi.lingualearn.data.prefs.SettingsStore
import ua.kpi.lingualearn.domain.LearningPath
import ua.kpi.lingualearn.domain.PathUnit

/** Розділи курсу з поточним станом: поєднує уроки, граматичні теми, прогрес і зараховані екстерном розділи. */
@OptIn(ExperimentalCoroutinesApi::class)
class PathRepository(
    private val courses: CourseRepository,
    private val grammar: GrammarRepository,
    private val progress: ProgressRepository,
    private val settings: SettingsStore,
) {
    fun observe(courseCode: String): Flow<List<PathUnit>> = combine(
        courses.observeLessons(courseCode),
        grammar.observeTopics(courseCode),
        progress.observeLessonProgress(courseCode),
        progress.observeTopicProgress(courseCode),
        settings.skippedUnits(courseCode),
    ) { lessons, topics, lessonProgress, topicProgress, skipped ->
        LearningPath.build(
            lessons, topics,
            lessonProgress.associate { it.lessonId to it.bestPercent },
            topicProgress.associate { it.topicId to it.bestPercent },
            skipped,
        )
    }

    suspend fun current(courseCode: String): List<PathUnit> = observe(courseCode).first()
}
