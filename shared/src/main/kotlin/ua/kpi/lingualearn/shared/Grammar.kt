package ua.kpi.lingualearn.shared

import kotlin.random.Random

/**
 * Логіка граматичних вправ, спільна для сервера і застосунку:
 * розбиття речення на слова-плитки, перевірка порядку слів і заповнення пропусків.
 */
object SentenceBuilder {

    /** Позначка пропуску у вправі «Встав пропущене». */
    const val GAP = "___"

    private val edgePunctuation = Regex("^[¿¡\"«(]+|[.,!?;:\"»)]+$")

    /** Розбиває речення на слова без розділових знаків на краях: "Did you see it?" → [Did, you, see, it]. */
    fun tokenize(sentence: String): List<String> =
        sentence.trim().split(Regex("\\s+")).map { it.replace(edgePunctuation, "") }.filter { it.isNotEmpty() }

    /**
     * Плитки для вправи: слова речення плюс зайві слова, перемішані так,
     * щоб початковий порядок не збігався з правильною відповіддю.
     */
    fun tiles(sentence: String, distractors: List<String> = emptyList(), random: Random = Random.Default): List<String> {
        val tokens = tokenize(sentence)
        val all = tokens + distractors
        if (all.size < 2) return all
        var shuffled = all.shuffled(random)
        var attempts = 0
        while (shuffled.take(tokens.size) == tokens && attempts++ < 20) shuffled = all.shuffled(random)
        return shuffled
    }

    /** Чи складено речення правильно (без урахування регістру і розділових знаків). */
    fun isCorrect(answer: List<String>, expected: String, alternatives: List<String> = emptyList()): Boolean {
        val given = TextMatch.normalize(answer.joinToString(" "))
        if (given.isEmpty()) return false
        return (listOf(expected) + alternatives).any { TextMatch.normalize(it) == given }
    }

    /** Підставляє відповідь у пропуск: "I ___ happy." + "am" → "I am happy." */
    fun fillGap(sentence: String, answer: String): String = sentence.replace(GAP, answer)
}
