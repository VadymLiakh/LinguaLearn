package ua.kpi.lingualearn.shared

/**
 * Виправлення тексту, набраного не в тій розкладці клавіатури.
 * Наприклад, «ghbdsn» (набрано з англійською розкладкою) → «привіт».
 * Корисно, коли клавіатура пристрою (або емулятора) не перемкнулась на українську.
 */
object KeyboardLayout {

    private const val LATIN = "qwertyuiop[]asdfghjkl;'zxcvbnm,.`\\"
    private const val UKRAINIAN = "йцукенгшщзхїфівапролджєячсмитьбю'ґ"

    private val map: Map<Char, Char> = buildMap {
        LATIN.forEachIndexed { i, c ->
            put(c, UKRAINIAN[i])
            if (c.isLetter()) put(c.uppercaseChar(), UKRAINIAN[i].uppercaseChar())
        }
        // Великі літери для клавіш з розділовими знаками (з Shift).
        put('{', 'Х'); put('}', 'Ї'); put(':', 'Ж'); put('"', 'Є'); put('<', 'Б'); put('>', 'Ю'); put('|', 'Ґ')
    }

    private fun hasCyrillic(s: String) = s.any { it in 'Ѐ'..'ӿ' }
    private fun hasLatin(s: String) = s.any { it in 'a'..'z' || it in 'A'..'Z' }

    /** Перекладає символи з англійської розкладки в українську. */
    fun toUkrainian(text: String): String = text.map { map[it] ?: it }.joinToString("")

    /**
     * Якщо очікується українська відповідь, а введено лише латиницю, — це, ймовірно, неправильна розкладка:
     * повертаємо перекладений текст. Інакше повертаємо введення без змін.
     */
    /**
     * Перетворення «на льоту» під час набору: якщо очікується українська, кожна латинська клавіша
     * одразу замінюється відповідною українською літерою. Апостроф не змінюється,
     * бо в українських словах він трапляється частіше за «є» (сім'я, п'ять).
     */
    fun liveFix(text: String, expectUkrainian: Boolean): String =
        if (expectUkrainian && hasLatin(text)) text.map { if (it != '\'') map[it] ?: it else it }.joinToString("") else text

    fun fixForExpected(answer: String, expected: String): String =
        if (hasCyrillic(expected) && !hasCyrillic(answer) && hasLatin(answer)) toUkrainian(answer) else answer
}
