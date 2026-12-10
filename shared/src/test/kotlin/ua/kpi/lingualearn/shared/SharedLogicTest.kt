package ua.kpi.lingualearn.shared

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SharedLogicTest {

    private val day = 86_400_000L
    private val base = 1_764_633_600_000L // 2025-12-02 00:00 UTC

    private fun result(ts: Long, correct: Int = 5, total: Int = 5) =
        ResultDto("id-$ts", 101, "LESSON", correct, total, Stats.xpFor(correct, total), 60, ts)

    @Test
    fun `seed ids are unique and every lesson has words`() {
        val ids = SeedData.lessons.flatMap { it.words }.map { it.id }
        assertEquals(ids.size, ids.toSet().size)
        assertTrue(SeedData.lessons.all { it.words.size == 8 })
        assertEquals(3, SeedData.courses.size)
    }

    @Test
    fun `format day converts epoch day to calendar date`() {
        assertEquals("1970-01-01", Stats.formatDay(0))
        assertEquals("2025-12-02", Stats.formatDay(Stats.epochDay(base, 0)))
        assertEquals("2024-02-29", Stats.formatDay(19_782))
    }

    @Test
    fun `streak counts consecutive days ending today or yesterday`() {
        val results = listOf(result(base - 3 * day), result(base - day), result(base + 1000))
        val stats = Stats.compute(results, now = base + 5000, utcOffsetMinutes = 0)
        assertEquals(2, stats.currentStreak)
        assertEquals(2, stats.bestStreak)
        assertEquals(7, stats.lastDays.size)
        assertEquals(1.0, stats.accuracy)

        val noToday = Stats.compute(listOf(result(base - day), result(base - 2 * day)), base + 5000, 0)
        assertEquals(2, noToday.currentStreak)

        val broken = Stats.compute(listOf(result(base - 3 * day)), base, 0)
        assertEquals(0, broken.currentStreak)
    }

    @Test
    fun `xp includes perfect bonus`() {
        assertEquals(70, Stats.xpFor(5, 5))
        assertEquals(40, Stats.xpFor(4, 5))
        assertEquals(0, Stats.xpFor(0, 0))
    }

    @Test
    fun `answer check tolerates small typos and alternatives`() {
        assertTrue(TextMatch.isAccepted("Привіт!", "привіт"))
        assertTrue(TextMatch.isAccepted("бібліотека", "бібліотека"))
        assertTrue(TextMatch.isAccepted("библіотека", "бібліотека"))
        assertTrue(TextMatch.isAccepted("досвід", "досвід, експеримент"))
        assertFalse(TextMatch.isAccepted("кіт", "пес"))
        assertFalse(TextMatch.isAccepted("", "так"))
    }

    @Test
    fun `pronunciation score picks the best hypothesis`() {
        assertEquals(1.0, TextMatch.pronunciationScore(listOf("hallo", "hello"), "Hello"))
        assertTrue(TextMatch.pronunciationScore(listOf("libary"), "library") > 0.8)
        assertEquals(0.0, TextMatch.pronunciationScore(emptyList(), "hello"))
    }

    @Test
    fun `placement generates valid questions and evaluates level`() {
        for (code in listOf("en", "de", "es")) {
            val questions = Placement.generate(code, seed = 42)
            assertEquals(Placement.QUESTIONS_PER_LEVEL * CefrLevel.entries.size, questions.size)
            assertTrue(questions.all { it.options.size == 4 && it.options.distinct().size == 4 })
            assertTrue(questions.all { it.instruction.isNotBlank() })
            CefrLevel.entries.forEach { level ->
                assertEquals(1, questions.count { it.level == level.name && it.kind == PlacementBank.READING })
            }
        }
        val questions = Placement.generate("en", seed = 7)
        val allRight = questions.map { it to it.correctIndex }
        assertEquals(CefrLevel.B2, Placement.evaluate(allRight))

        val onlyA1 = questions.map { it to if (it.level == "A1") it.correctIndex else (it.correctIndex + 1) % 4 }
        assertEquals(CefrLevel.A1, Placement.evaluate(onlyA1))
        assertTrue(Placement.shouldContinue(CefrLevel.A1, onlyA1))
        assertTrue(!Placement.shouldContinue(CefrLevel.A2, onlyA1))
    }

    @Test
    fun `placement bank keeps the correct answer after shuffling`() {
        val bank = PlacementBank.questionsFor("de").associateBy { it.id }
        assertEquals(32, bank.size)
        for (q in Placement.generate("de", seed = 3)) {
            assertEquals(bank.getValue(q.id).options[0], q.options[q.correctIndex])
        }
    }

    @Test
    fun `article is optional in answers`() {
        assertTrue(TextMatch.isAccepted("Mutter", "die Mutter"))
        assertTrue(TextMatch.isAccepted("la madre", "la madre"))
        assertEquals(1.0, TextMatch.pronunciationScore(listOf("Mutter"), "die Mutter"))
        assertTrue(!TextMatch.isAccepted("Vater", "die Mutter"))
    }

    @Test
    fun `wrong keyboard layout is fixed`() {
        assertEquals("привіт", KeyboardLayout.toUkrainian("ghbdsn"))
        assertEquals("до побачення", KeyboardLayout.fixForExpected("lj gj,fxtyyz", "до побачення"))
        // Українська відповідь і англійський еталон не змінюються.
        assertEquals("дякую", KeyboardLayout.fixForExpected("дякую", "дякую"))
        assertEquals("hello", KeyboardLayout.fixForExpected("hello", "hello"))
        assertTrue(TextMatch.isAccepted(KeyboardLayout.fixForExpected("ldf", "два"), "два"))
        // Під час набору: латиниця одразу стає кирилицею, але лише коли очікується українська.
        assertEquals("бабуся", KeyboardLayout.liveFix(",f,ecz", expectUkrainian = true))
        assertEquals("сім'я", KeyboardLayout.liveFix("csv'z", expectUkrainian = true))
        assertEquals("hello", KeyboardLayout.liveFix("hello", expectUkrainian = false))
    }
}
