package ua.kpi.lingualearn.domain

import ua.kpi.lingualearn.data.local.GrammarTopicEntity
import ua.kpi.lingualearn.data.local.LessonEntity
import ua.kpi.lingualearn.shared.CefrLevel

/** Крок розділу: урок зі словами або граматична тема. */
data class PathStep(
    val kind: Kind,
    val id: Long,
    val title: String,
    val bestPercent: Int?,
) {
    enum class Kind { WORDS, GRAMMAR }
    val done: Boolean get() = (bestPercent ?: 0) >= LearningPath.PASS_PERCENT
}

/**
 * Розділ шляху навчання: слова теми + граматика того ж рівня.
 * [skipped] означає, що розділ складено екстерном (заліком або тестом рівня).
 */
data class PathUnit(
    val number: Int,
    val title: String,
    val level: String,
    val steps: List<PathStep>,
    val status: Status,
    val skipped: Boolean,
) {
    enum class Status { DONE, CURRENT, LOCKED }
    val nextStep: PathStep? get() = steps.firstOrNull { !it.done } ?: steps.firstOrNull()
}

/**
 * Структура курсу як у підручнику: розділи відкриваються по черзі.
 * Розділ зараховано, коли всі його кроки пройдено на 80%+ або його складено екстерном.
 * Щоб перейти вперед, треба скласти залік екстерном з усіх незарахованих розділів перед цільовим.
 */
object LearningPath {

    const val PASS_PERCENT = 80

    /** Скільки завдань на кожен розділ у заліку екстерном (3 + 3, щоб одна помилка не провалювала залік). */
    const val CHECKPOINT_WORDS_PER_UNIT = 3
    const val CHECKPOINT_GAPS_PER_UNIT = 3

    /** «з розділу 1», «з розділів 1–4» (якщо поспіль) або «з розділів 2, 5». */
    fun unitsLabel(numbers: List<Int>): String = when {
        numbers.size == 1 -> "з розділу ${numbers[0]}"
        numbers.last() - numbers.first() == numbers.size - 1 -> "з розділів ${numbers.first()}–${numbers.last()}"
        else -> "з розділів ${numbers.joinToString()}"
    }

    /** «1 завдання», «3 завдання», «5 завдань», «21 завдання». */
    fun tasksLabel(n: Int): String = "$n ${pluralUk(n, "завдання", "завдання", "завдань")}"

    /** Українська форма слова після числа: 1 слово, 2 слова, 5 слів, 11 слів, 21 слово. */
    fun pluralUk(n: Int, one: String, few: String, many: String): String {
        val mod10 = n % 10
        val mod100 = n % 100
        return when {
            mod100 in 11..14 -> many
            mod10 == 1 -> one
            mod10 in 2..4 -> few
            else -> many
        }
    }

    fun build(
        lessons: List<LessonEntity>,
        topics: List<GrammarTopicEntity>,
        lessonBest: Map<Long, Int>,
        topicBest: Map<Long, Int>,
        skippedUnits: Int,
    ): List<PathUnit> {
        val sortedTopics = topics.sortedBy { it.orderIndex }
        var currentAssigned = false
        return lessons.sortedBy { it.orderIndex }.mapIndexed { i, lesson ->
            val number = i + 1
            val steps = buildList {
                add(PathStep(PathStep.Kind.WORDS, lesson.id, lesson.title, lessonBest[lesson.id]))
                sortedTopics.getOrNull(i)?.let { add(PathStep(PathStep.Kind.GRAMMAR, it.id, it.title, topicBest[it.id])) }
            }
            val ownDone = steps.all { it.done }
            val skipped = !ownDone && number <= skippedUnits
            val status = when {
                ownDone || skipped -> PathUnit.Status.DONE
                !currentAssigned -> { currentAssigned = true; PathUnit.Status.CURRENT }
                else -> PathUnit.Status.LOCKED
            }
            PathUnit(number, lesson.title, lesson.level, steps, status, skipped)
        }
    }

    /** Розділи, які входять до заліку для відкриття розділу [target]: усі незараховані перед ним. */
    fun unitsToTest(units: List<PathUnit>, target: Int): List<PathUnit> =
        units.filter { it.number < target && it.status != PathUnit.Status.DONE }

    /**
     * Скільки перших розділів зарахувати за результатом тесту рівня:
     * усі розділи, рівень яких нижчий за визначений. Для B2 зараховуються розділи A1–A2,
     * а розділи B1 лишаються для повторення лексики.
     */
    fun unitsBelowLevel(units: List<PathUnit>, level: CefrLevel): Int {
        val cap = minOf(level.ordinal, CefrLevel.B1.ordinal)
        return units.takeWhile { CefrLevel.parse(it.level).ordinal < cap }.size
    }
}
