package ua.kpi.lingualearn.data.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import ua.kpi.lingualearn.data.local.LessonProgress
import ua.kpi.lingualearn.data.local.ProgressDao
import ua.kpi.lingualearn.data.local.ResultEntity
import ua.kpi.lingualearn.data.local.TopicProgress
import ua.kpi.lingualearn.data.local.WordProgressEntity
import ua.kpi.lingualearn.data.remote.NetworkModule
import ua.kpi.lingualearn.domain.Achievements
import ua.kpi.lingualearn.shared.GrammarSeed
import ua.kpi.lingualearn.shared.Stats
import ua.kpi.lingualearn.shared.StatsDto
import ua.kpi.lingualearn.shared.SyncRequest
import java.util.TimeZone
import java.util.UUID

data class SyncReport(val sent: Int, val received: Int)

/**
 * Прогрес користувача: результати вправ, сила знання слів, статистика і синхронізація з сервером.
 */
class ProgressRepository(
    private val dao: ProgressDao,
    private val network: NetworkModule,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    private fun tzOffsetMinutes(): Int = TimeZone.getDefault().getOffset(clock()) / 60_000

    fun observeStats(days: Int = 7): Flow<StatsDto> = dao.observeResults().map { list ->
        Stats.compute(list.map { it.toDto() }, clock(), tzOffsetMinutes(), days)
    }

    fun observeTodayXp(): Flow<Int> = dao.observeResults().map { list ->
        val today = Stats.epochDay(clock(), tzOffsetMinutes())
        list.filter { Stats.epochDay(it.timestamp, tzOffsetMinutes()) == today }.sumOf { it.xp }
    }

    fun observeLessonProgress(courseCode: String): Flow<List<LessonProgress>> = dao.observeLessonProgress(courseCode)

    /** Кількість уроків і тем, пройдених на 80%+, і сесій без помилок — для досягнень. */
    fun observeCompletion(): Flow<Triple<Int, Int, Int>> = dao.observeResults().map { list ->
        fun passed(type: String) = list.filter { it.exerciseType == type && it.total > 0 && it.lessonId != null &&
            it.correct * 100 / it.total >= Achievements.PASS_PERCENT }.map { it.lessonId }.distinct().size
        Triple(passed("LESSON"), passed("GRAMMAR"), list.count { it.total > 0 && it.correct == it.total })
    }

    fun observeTopicProgress(courseCode: String): Flow<List<TopicProgress>> = dao.observeTopicProgress(courseCode)

    fun observeLearnedWords(): Flow<Int> = dao.observeLearnedWordsCount()

    fun observeUnsynced(): Flow<Int> = dao.observeUnsyncedCount()

    /** Зберігає результат сесії вправ локально (synced = false). Повертає нарахований XP. */
    suspend fun saveResult(
        lessonId: Long?, courseCode: String, type: String, correct: Int, total: Int, durationSec: Int,
    ): Int {
        val xp = Stats.xpFor(correct, total)
        dao.insertResults(
            listOf(
                ResultEntity(
                    clientId = UUID.randomUUID().toString(),
                    lessonId = lessonId,
                    courseCode = courseCode,
                    exerciseType = type,
                    correct = correct,
                    total = total,
                    xp = xp,
                    durationSec = durationSec,
                    timestamp = clock(),
                ),
            ),
        )
        return xp
    }

    /** Оновлює «силу» знання слів: +1 за правильну відповідь, -1 за помилку (у межах 0..5). */
    suspend fun updateWordProgress(answers: Map<Long, Boolean>) {
        if (answers.isEmpty()) return
        val existing = dao.wordProgress(answers.keys.toList()).associateBy { it.wordId }
        val updated = answers.map { (wordId, ok) ->
            val p = existing[wordId] ?: WordProgressEntity(wordId)
            p.copy(
                correctCount = p.correctCount + if (ok) 1 else 0,
                wrongCount = p.wrongCount + if (ok) 0 else 1,
                strength = (p.strength + if (ok) 1 else -1).coerceIn(0, 5),
                lastSeenAt = clock(),
            )
        }
        dao.upsertWordProgress(updated)
    }

    /**
     * Двостороння синхронізація: відправляє несинхронізовані результати на сервер,
     * потім завантажує результати з інших пристроїв цього користувача.
     */
    suspend fun sync(currentCourse: String): Result<SyncReport> = runCatching {
        if (network.token.get().isNullOrBlank()) error("Увійдіть в акаунт для синхронізації")
        val pending = dao.unsynced()
        if (pending.isNotEmpty()) {
            network.linguaApi.sync(SyncRequest(pending.map { it.toDto() }))
            dao.markSynced(pending.map { it.clientId })
        }
        val remote = network.linguaApi.results()
        dao.insertResults(remote.map { r -> r.toEntity(courseOf(r.lessonId) ?: currentCourse) })
        SyncReport(sent = pending.size, received = remote.size)
    }.let { r ->
        r.exceptionOrNull()?.let { Result.failure(IllegalStateException(network.describe(it), it)) } ?: r
    }

    private fun courseOf(lessonId: Long?): String? = lessonId?.let { GrammarSeed.courseOf(it) }
}
