package ua.kpi.lingualearn.data.repository

import kotlinx.coroutines.flow.Flow
import retrofit2.HttpException
import ua.kpi.lingualearn.data.local.SavedWordDao
import ua.kpi.lingualearn.data.local.SavedWordEntity
import ua.kpi.lingualearn.data.remote.DictionaryEntry
import ua.kpi.lingualearn.data.remote.NetworkModule
import ua.kpi.lingualearn.domain.Leitner

data class DictionaryInfo(
    val word: String,
    val phonetic: String,
    val meanings: List<Pair<String, String>>, // частина мови -> визначення
    val example: String?,
)

/**
 * Інтеграція сторонніх сервісів (розділ 7): переклад через MyMemory API,
 * словникові статті через Free Dictionary API, особистий словник користувача.
 */
class TranslatorRepository(
    private val network: NetworkModule,
    private val savedWords: SavedWordDao,
) {
    suspend fun translate(text: String, from: String, to: String): Result<String> = runCatching {
        require(text.isNotBlank()) { "Введіть текст" }
        require(text.length <= 500) { "Текст задовгий (максимум 500 символів)" }
        val response = network.myMemoryApi.translate(text.trim(), "$from|$to")
        if (response.responseStatus != 200) error("Сервіс перекладу тимчасово недоступний")
        decodeEntities(response.responseData.translatedText)
    }.let { r -> r.exceptionOrNull()?.let { Result.failure(IllegalStateException(describe(it), it)) } ?: r }

    /** Словникова стаття доступна лише для англійських слів (обмеження Free Dictionary API). */
    suspend fun lookup(word: String): Result<DictionaryInfo?> = runCatching {
        val w = word.trim().lowercase()
        if (w.isEmpty() || w.contains(' ')) return@runCatching null
        try {
            network.dictionaryApi.lookup(w).firstOrNull()?.toInfo()
        } catch (e: HttpException) {
            if (e.code() == 404) null else throw e
        }
    }

    fun observeSaved(): Flow<List<SavedWordEntity>> = savedWords.observeAll()

    fun observeDueCount(now: Long = System.currentTimeMillis()): Flow<Int> = savedWords.observeDueCount(now)

    suspend fun save(term: String, translation: String, from: String, to: String, transcription: String = "") {
        savedWords.insert(
            SavedWordEntity(
                term = term.trim(), translation = translation.trim(),
                sourceLang = from, targetLang = to, transcription = transcription,
            ),
        )
    }

    suspend fun delete(word: SavedWordEntity) = savedWords.delete(word)

    suspend fun dueForReview(limit: Int = 10): List<SavedWordEntity> =
        savedWords.due(System.currentTimeMillis(), limit)

    /** Переміщує слова між коробками Лейтнера за результатами повторення. */
    suspend fun applyReview(answers: Map<Long, Boolean>) {
        val words = savedWords.byIds(answers.keys.toList())
        val now = System.currentTimeMillis()
        savedWords.upsert(words.map { w ->
            val box = Leitner.nextBox(w.box, answers[w.id] == true)
            w.copy(box = box, nextReviewAt = now + Leitner.intervalMs(box))
        })
    }

    private fun DictionaryEntry.toInfo() = DictionaryInfo(
        word = word,
        phonetic = phonetic ?: phonetics.firstOrNull { !it.text.isNullOrBlank() }?.text.orEmpty(),
        meanings = meanings.take(3).mapNotNull { m ->
            m.definitions.firstOrNull()?.let { m.partOfSpeech to it.definition }
        },
        example = meanings.flatMap { it.definitions }.firstNotNullOfOrNull { it.example },
    )

    private fun describe(e: Throwable): String =
        if (e is IllegalArgumentException) e.message.orEmpty() else network.describe(e)

    private fun decodeEntities(s: String) = s
        .replace("&#39;", "'").replace("&quot;", "\"").replace("&amp;", "&")
        .replace("&lt;", "<").replace("&gt;", ">")
}
