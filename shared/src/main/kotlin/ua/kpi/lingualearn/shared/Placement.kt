package ua.kpi.lingualearn.shared

import kotlin.random.Random

/** Рівні володіння мовою за шкалою CEFR, які підтримує застосунок. */
enum class CefrLevel { A1, A2, B1;
    companion object {
        fun parse(s: String): CefrLevel = entries.firstOrNull { it.name == s } ?: A1
    }
}

/**
 * Генерація та оцінювання тесту для визначення рівня.
 * Для кожного рівня береться кілька слів, а варіанти відповідей —
 * переклади інших слів того самого курсу.
 */
object Placement {

    const val QUESTIONS_PER_LEVEL = 4
    const val PASS_RATIO = 0.75

    fun generate(lessons: List<LessonDto>, seed: Long = System.currentTimeMillis()): List<PlacementQuestionDto> {
        val random = Random(seed)
        val allWords = lessons.flatMap { it.words }
        if (allWords.size < 4) return emptyList()
        val result = mutableListOf<PlacementQuestionDto>()
        for (level in CefrLevel.entries) {
            val pool = allWords.filter { it.level == level.name }.shuffled(random).take(QUESTIONS_PER_LEVEL)
            for (word in pool) {
                val distractors = allWords.asSequence()
                    .filter { it.translation != word.translation }
                    .map { it.translation }
                    .distinct()
                    .toList()
                    .shuffled(random)
                    .take(3)
                val options = (distractors + word.translation).shuffled(random)
                result += PlacementQuestionDto(
                    id = word.id,
                    prompt = word.term,
                    options = options,
                    correctIndex = options.indexOf(word.translation),
                    level = level.name,
                )
            }
        }
        return result
    }

    /**
     * Визначає рівень: найвищий рівень, для якого цей і всі нижчі рівні
     * пройдено з часткою правильних відповідей не менше [PASS_RATIO].
     * Якщо не пройдено навіть A1, повертається A1 (стартовий рівень).
     */
    fun evaluate(answers: List<Pair<PlacementQuestionDto, Int>>): CefrLevel {
        var reached = CefrLevel.A1
        for (level in CefrLevel.entries) {
            val forLevel = answers.filter { it.first.level == level.name }
            if (forLevel.isEmpty()) break
            val correct = forLevel.count { (q, a) -> q.correctIndex == a }
            if (correct.toDouble() / forLevel.size >= PASS_RATIO) reached = level else break
        }
        return reached
    }
}
