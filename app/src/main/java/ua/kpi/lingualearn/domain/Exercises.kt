package ua.kpi.lingualearn.domain

import kotlin.random.Random

/** Слово для тренування: з уроку курсу або з особистого словника. */
data class StudyWord(
    val id: Long,
    val term: String,          // іноземною мовою
    val translation: String,   // українською
    val transcription: String,
    val example: String,
    val lang: String,          // мова терміна (en/de/es) — для синтезу та розпізнавання мовлення
)

/** Типи вправ. */
sealed interface Exercise {
    val word: StudyWord

    /** Обрати переклад іноземного слова. */
    data class ChooseTranslation(override val word: StudyWord, val options: List<String>, val correctIndex: Int) : Exercise

    /** Обрати іноземне слово за перекладом. */
    data class ChooseTerm(override val word: StudyWord, val options: List<String>, val correctIndex: Int) : Exercise

    /** Ввести переклад з клавіатури. */
    data class TypeTranslation(override val word: StudyWord) : Exercise

    /** Аудіювання: слово озвучується синтезатором мовлення, треба обрати написання. */
    data class Listening(override val word: StudyWord, val options: List<String>, val correctIndex: Int) : Exercise

    /** Вимова: користувач промовляє слово, система розпізнає мовлення і порівнює. */
    data class Speaking(override val word: StudyWord) : Exercise
}

/**
 * Генератор набору вправ для уроку.
 * Кожне слово потрапляє у вправи різних типів; варіанти-«дистрактори» беруться з [pool].
 */
class ExerciseGenerator(private val random: Random = Random.Default) {

    fun generate(
        words: List<StudyWord>,
        pool: List<StudyWord> = words,
        count: Int = 10,
        includeSpeaking: Boolean = true,
        includeListening: Boolean = true,
    ): List<Exercise> {
        if (words.isEmpty()) return emptyList()
        val types = buildList {
            add(Type.CHOOSE_TRANSLATION); add(Type.CHOOSE_TERM); add(Type.TYPE)
            if (includeListening) add(Type.LISTENING)
            if (includeSpeaking) add(Type.SPEAKING)
        }
        val ordered = generateSequence { words.shuffled(random) }.flatten().take(count).toList()
        val fullPool = (pool + words).distinctBy { it.id }
        return ordered.mapIndexed { i, word ->
            // Перші вправи — простіші (вибір), далі чергуємо всі типи.
            val type = if (i < 2) Type.CHOOSE_TRANSLATION else types[(i + random.nextInt(types.size)) % types.size]
            build(type, word, fullPool)
        }
    }

    private enum class Type { CHOOSE_TRANSLATION, CHOOSE_TERM, TYPE, LISTENING, SPEAKING }

    private fun build(type: Type, word: StudyWord, pool: List<StudyWord>): Exercise = when (type) {
        Type.CHOOSE_TRANSLATION -> options(word.translation, pool.map { it.translation }).let { (o, c) ->
            Exercise.ChooseTranslation(word, o, c)
        }
        Type.CHOOSE_TERM -> options(word.term, pool.map { it.term }).let { (o, c) -> Exercise.ChooseTerm(word, o, c) }
        Type.LISTENING -> options(word.term, pool.map { it.term }).let { (o, c) -> Exercise.Listening(word, o, c) }
        Type.TYPE -> Exercise.TypeTranslation(word)
        Type.SPEAKING -> Exercise.Speaking(word)
    }

    /** 4 варіанти (або менше, якщо в пулі мало слів), один з яких правильний. */
    private fun options(correct: String, candidates: List<String>): Pair<List<String>, Int> {
        val distractors = candidates.filter { !it.equals(correct, ignoreCase = true) }.distinct().shuffled(random).take(3)
        val all = (distractors + correct).shuffled(random)
        return all to all.indexOf(correct)
    }
}

/**
 * Система інтервального повторення Лейтнера: правильна відповідь переносить слово
 * в наступну коробку (довший інтервал), помилка повертає в першу.
 */
object Leitner {
    private const val HOUR = 3_600_000L
    private val intervals = mapOf(1 to 0L, 2 to 24 * HOUR, 3 to 3 * 24 * HOUR, 4 to 7 * 24 * HOUR, 5 to 14 * 24 * HOUR)

    fun nextBox(box: Int, correct: Boolean): Int = if (correct) (box + 1).coerceAtMost(5) else 1

    fun intervalMs(box: Int): Long = intervals[box.coerceIn(1, 5)] ?: 0L
}
