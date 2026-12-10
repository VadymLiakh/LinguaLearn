package ua.kpi.lingualearn.shared

/**
 * Порівняння відповіді користувача з еталоном.
 * Використовується для вправ "введіть переклад" і "вимова" (результат розпізнавання мовлення).
 */
object TextMatch {

    fun normalize(s: String): String = s.lowercase()
        .replace('ё', 'е')
        .replace(Regex("[\\p{Punct}¿¡«»“”’'`]"), " ")
        .replace(Regex("\\s+"), " ")
        .trim()

    private val articles = setOf("the", "a", "an", "der", "die", "das", "ein", "eine", "el", "la", "los", "las", "un", "una")

    /** Прибирає артикль на початку: "die Mutter" -> "mutter". Артикль не обов'язковий у відповіді. */
    fun withoutArticle(s: String): String {
        val n = normalize(s)
        val first = n.substringBefore(' ')
        return if (' ' in n && first in articles) n.substringAfter(' ') else n
    }

    fun levenshtein(a: String, b: String): Int {
        if (a == b) return 0
        if (a.isEmpty()) return b.length
        if (b.isEmpty()) return a.length
        var prev = IntArray(b.length + 1) { it }
        var cur = IntArray(b.length + 1)
        for (i in 1..a.length) {
            cur[0] = i
            for (j in 1..b.length) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                cur[j] = minOf(cur[j - 1] + 1, prev[j] + 1, prev[j - 1] + cost)
            }
            val t = prev; prev = cur; cur = t
        }
        return prev[b.length]
    }

    /** Схожість від 0.0 до 1.0. */
    fun similarity(a: String, b: String): Double {
        val x = normalize(a)
        val y = normalize(b)
        val maxLen = maxOf(x.length, y.length)
        if (maxLen == 0) return 1.0
        return 1.0 - levenshtein(x, y).toDouble() / maxLen
    }

    /**
     * Відповідь зараховується, якщо вона збігається з одним із варіантів
     * (еталон може містити кілька перекладів через кому або "/"),
     * допускаючи одну помилку на кожні 6 символів.
     */
    fun isAccepted(answer: String, expected: String): Boolean {
        val a = normalize(answer)
        if (a.isEmpty()) return false
        val bare = withoutArticle(answer)
        return expected.split(',', '/', ';').map { normalize(it) }.filter { it.isNotEmpty() }.any { variant ->
            val allowed = variant.length / 6
            levenshtein(a, variant) <= allowed || levenshtein(bare, withoutArticle(variant)) <= withoutArticle(variant).length / 6
        }
    }

    /** Для вимови: розпізнаний текст може містити кілька гіпотез; приймаємо, якщо схожість >= 0.8. */
    fun pronunciationScore(recognized: List<String>, expected: String): Double =
        recognized.maxOfOrNull { maxOf(similarity(it, expected), similarity(withoutArticle(it), withoutArticle(expected))) } ?: 0.0
}
