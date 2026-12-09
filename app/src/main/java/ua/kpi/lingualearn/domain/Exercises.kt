package ua.kpi.lingualearn.domain

import ua.kpi.lingualearn.shared.GrammarTopicDto
import ua.kpi.lingualearn.shared.SentenceBuilder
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

/** Типи вправ. [key] — ідентифікатор слова або граматичного елемента, до якого належить вправа. */
sealed interface Exercise {
    val key: Long

    /** Мова, якою озвучується вправа (синтез і розпізнавання мовлення). */
    val lang: String

    /** Вправа на окреме слово. */
    sealed interface WordExercise : Exercise {
        val word: StudyWord
        override val key: Long get() = word.id
        override val lang: String get() = word.lang
    }

    /** Обрати переклад іноземного слова. */
    data class ChooseTranslation(override val word: StudyWord, val options: List<String>, val correctIndex: Int) : WordExercise

    /** Обрати іноземне слово за перекладом. */
    data class ChooseTerm(override val word: StudyWord, val options: List<String>, val correctIndex: Int) : WordExercise

    /** Ввести переклад з клавіатури. */
    data class TypeTranslation(override val word: StudyWord) : WordExercise

    /** Аудіювання: слово озвучується синтезатором мовлення, треба обрати написання. */
    data class Listening(override val word: StudyWord, val options: List<String>, val correctIndex: Int) : WordExercise

    /** Вимова: користувач промовляє слово, система розпізнає мовлення і порівнює. */
    data class Speaking(override val word: StudyWord) : WordExercise

    /**
     * Побудова речення: користувач торкається слів-плиток і складає з них речення.
     * Якщо [translation] порожній, речення треба скласти на слух (диктант із прикладу до слова уроку).
     */
    data class BuildSentence(
        override val key: Long,
        override val lang: String,
        val target: String,
        val alternatives: List<String>,
        val translation: String,
        val tiles: List<String>,
        val hint: String? = null,
    ) : Exercise {
        val byEar: Boolean get() = translation.isBlank()
    }

    /** Граматика: обрати правильну форму для пропуску в реченні. */
    data class FillGap(
        override val key: Long,
        override val lang: String,
        val sentence: String,
        val translation: String,
        val options: List<String>,
        val correctIndex: Int,
    ) : Exercise {
        val answer: String get() = options[correctIndex]
        val fullSentence: String get() = SentenceBuilder.fillGap(sentence, answer)
    }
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

    /**
     * Вправи на побудову речень із прикладів до слів уроку (складання на слух).
     * Беруться речення з 3–8 слів, щоб вправа була посильною.
     */
    fun sentencesFromExamples(words: List<StudyWord>, count: Int = 2): List<Exercise.BuildSentence> =
        words.filter { SentenceBuilder.tokenize(it.example).size in 3..8 }
            .shuffled(random)
            .take(count)
            .map { w ->
                Exercise.BuildSentence(
                    key = w.id, lang = w.lang, target = w.example, alternatives = emptyList(), translation = "",
                    tiles = SentenceBuilder.tiles(w.example, random = random),
                    hint = "Слово уроку: ${w.term} — ${w.translation}",
                )
            }

    /**
     * Сесія граматичної теми: вправи «встав пропущене» чергуються з побудовою речень.
     * Варіанти відповіді щоразу перемішуються.
     */
    fun grammar(topic: GrammarTopicDto, lang: String): List<Exercise> {
        val gaps = topic.gaps.shuffled(random).map { g ->
            val shuffled = g.options.shuffled(random)
            Exercise.FillGap(g.id, lang, g.sentence, g.translation, shuffled, shuffled.indexOf(g.options[g.correctIndex]))
        }
        val sentences = topic.sentences.shuffled(random).map { s ->
            Exercise.BuildSentence(
                key = s.id, lang = lang, target = s.text, alternatives = s.alternatives, translation = s.translation,
                tiles = SentenceBuilder.tiles(s.text, s.distractors, random),
            )
        }
        val result = mutableListOf<Exercise>()
        for (i in 0 until maxOf(gaps.size, sentences.size)) {
            gaps.getOrNull(i)?.let(result::add)
            sentences.getOrNull(i)?.let(result::add)
        }
        return result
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
