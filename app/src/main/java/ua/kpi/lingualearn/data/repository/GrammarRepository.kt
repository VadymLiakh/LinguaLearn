package ua.kpi.lingualearn.data.repository

import kotlinx.coroutines.flow.Flow
import ua.kpi.lingualearn.data.local.GrammarDao
import ua.kpi.lingualearn.data.local.GrammarTopicEntity
import ua.kpi.lingualearn.data.remote.NetworkModule
import ua.kpi.lingualearn.shared.GrammarSeed
import ua.kpi.lingualearn.shared.GrammarTopicDto

/**
 * Граматичні теми (offline-first, як і уроки лексики): екрани читають Room,
 * сервер лише оновлює кеш, а вбудований контент гарантує роботу без мережі.
 */
class GrammarRepository(
    private val dao: GrammarDao,
    private val network: NetworkModule,
) {
    fun observeTopics(courseCode: String): Flow<List<GrammarTopicEntity>> = dao.observeTopics(courseCode)

    /** Тема з усіма прикладами і вправами. */
    suspend fun topic(id: Long): GrammarTopicDto? = dao.topic(id)?.let { it.toDto(dao.items(id)) }

    suspend fun ensureSeeded() {
        // Нові теми з'являються і після оновлення застосунку, а не лише при першому запуску.
        if (dao.topicCount() < GrammarSeed.topics.size) save(GrammarSeed.topics)
    }

    /** Завантажує граматику всіх курсів із сервера; у разі помилки лишається локальна копія. */
    suspend fun refresh(courseCodes: List<String>): Result<DataSource> = runCatching {
        val topics = courseCodes.flatMap { network.linguaApi.grammar(it) }
        save(topics)
        DataSource.SERVER
    }.recoverCatching {
        ensureSeeded()
        DataSource.CACHE
    }

    private suspend fun save(topics: List<GrammarTopicDto>) {
        if (topics.isEmpty()) return
        dao.replace(topics.map { it.toEntity() }, topics.flatMap { it.toItemEntities() })
    }
}
