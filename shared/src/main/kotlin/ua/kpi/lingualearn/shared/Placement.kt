package ua.kpi.lingualearn.shared

import kotlin.random.Random

/** Рівні володіння мовою за шкалою CEFR, які розрізняє тест. */
enum class CefrLevel { A1, A2, B1, B2;
    companion object {
        fun parse(s: String): CefrLevel = entries.firstOrNull { it.name == s } ?: A1
    }
}

/**
 * Адаптивний тест для визначення рівня A1–B2.
 *
 * Для кожного рівня з банку [PlacementBank] береться [QUESTIONS_PER_LEVEL] завдань
 * різних типів: граматика (вибір форми), лексика в контексті, розуміння речення
 * і коротке читання. Рівні проходять від простого до складного; якщо рівень
 * не пройдено ([passed]), тест завершується, бо складніші питання вже не потрібні.
 */
object Placement {

    const val QUESTIONS_PER_LEVEL = 6
    const val PASS_RATIO = 0.65

    fun generate(courseCode: String, seed: Long = System.currentTimeMillis()): List<PlacementQuestionDto> {
        val random = Random(seed)
        val bank = PlacementBank.questionsFor(courseCode)
        val result = mutableListOf<PlacementQuestionDto>()
        for (level in CefrLevel.entries) {
            val forLevel = bank.filter { it.level == level.name }
            val reading = forLevel.filter { it.kind == PlacementBank.READING }.shuffled(random).take(1)
            val others = forLevel.filter { it.kind != PlacementBank.READING }.shuffled(random)
                .take(QUESTIONS_PER_LEVEL - reading.size)
            result += (others + reading).map { q ->
                val correct = q.options[q.correctIndex]
                val options = q.options.shuffled(random)
                q.copy(options = options, correctIndex = options.indexOf(correct))
            }
        }
        return result
    }

    /** Чи пройдено рівень: частка правильних відповідей не менша за [PASS_RATIO]. */
    fun passed(answers: List<Pair<PlacementQuestionDto, Int>>): Boolean {
        if (answers.isEmpty()) return false
        val correct = answers.count { (q, a) -> q.correctIndex == a }
        return correct.toDouble() / answers.size >= PASS_RATIO
    }

    /**
     * Визначає рівень: найвищий рівень, для якого цей і всі нижчі рівні пройдено.
     * Якщо не пройдено навіть A1, повертається A1 (стартовий рівень).
     */
    fun evaluate(answers: List<Pair<PlacementQuestionDto, Int>>): CefrLevel {
        var reached = CefrLevel.A1
        for (level in CefrLevel.entries) {
            val forLevel = answers.filter { it.first.level == level.name }
            if (forLevel.isEmpty()) break
            if (passed(forLevel)) reached = level else break
        }
        return reached
    }

    /** Чи треба продовжувати тест після того, як відповіли на всі питання рівня [level]. */
    fun shouldContinue(level: CefrLevel, answers: List<Pair<PlacementQuestionDto, Int>>): Boolean =
        level != CefrLevel.entries.last() && passed(answers.filter { it.first.level == level.name })
}
