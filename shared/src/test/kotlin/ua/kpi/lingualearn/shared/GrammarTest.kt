package ua.kpi.lingualearn.shared

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class GrammarTest {

    @Test
    fun `sentence is split into words without punctuation`() {
        assertEquals(listOf("Did", "you", "see", "it"), SentenceBuilder.tokenize("Did you see it?"))
        assertEquals(listOf("Dónde", "está", "la", "estación"), SentenceBuilder.tokenize("¿Dónde está la estación?"))
        assertEquals(listOf("She", "doesn't", "like", "coffee"), SentenceBuilder.tokenize("She doesn't like coffee."))
    }

    @Test
    fun `word order is checked ignoring case and punctuation`() {
        val expected = "She doesn't like coffee."
        assertTrue(SentenceBuilder.isCorrect(listOf("She", "doesn't", "like", "coffee"), expected))
        assertFalse(SentenceBuilder.isCorrect(listOf("doesn't", "She", "like", "coffee"), expected))
        assertFalse(SentenceBuilder.isCorrect(listOf("She", "don't", "like", "coffee"), expected))
        assertFalse(SentenceBuilder.isCorrect(emptyList(), expected))
        // Інший допустимий порядок слів (інверсія в німецькій).
        val alt = listOf("Mein Vater kocht heute.")
        assertTrue(SentenceBuilder.isCorrect(listOf("Mein", "Vater", "kocht", "heute"), "Heute kocht mein Vater.", alt))
        assertFalse(SentenceBuilder.isCorrect(listOf("Heute", "mein", "Vater", "kocht"), "Heute kocht mein Vater.", alt))
    }

    @Test
    fun `tiles contain all words plus distractors in shuffled order`() {
        val sentence = "We are from Ukraine."
        repeat(20) { seed ->
            val tiles = SentenceBuilder.tiles(sentence, listOf("is"), Random(seed))
            assertEquals(listOf("We", "are", "from", "Ukraine", "is").sorted(), tiles.sorted())
            assertNotEquals(listOf("We", "are", "from", "Ukraine"), tiles.take(4))
        }
        assertEquals("I am happy today.", SentenceBuilder.fillGap("I ___ happy today.", "am"))
    }

    @Test
    fun `grammar seed is consistent`() {
        val topics = GrammarSeed.topics
        assertEquals(16, topics.size)
        assertTrue(SeedData.courses.all { c -> GrammarSeed.topicsFor(c.code).isNotEmpty() })
        val itemIds = topics.flatMap { t -> t.sentences.map { it.id } + t.gaps.map { it.id } }
        assertEquals(itemIds.size, itemIds.toSet().size)
        // Ідентифікатори тем не перетинаються з уроками.
        assertTrue(topics.none { t -> SeedData.lessons.any { it.id == t.id } })
        topics.forEach { t ->
            assertTrue(t.rule.isNotBlank() && t.examples.isNotEmpty() && t.sentences.size >= 3)
            t.gaps.forEach { g ->
                assertTrue(g.sentence.contains(SentenceBuilder.GAP), g.sentence)
                assertEquals(g.options.size, g.options.toSet().size)
                assertTrue(g.correctIndex in g.options.indices)
            }
            // Зайві слова не повинні збігатися зі словами самого речення.
            t.sentences.forEach { s ->
                val words = SentenceBuilder.tokenize(s.text).map { it.lowercase() }
                assertTrue(s.distractors.none { it.lowercase() in words }, s.text)
            }
        }
        assertEquals("en", GrammarSeed.courseOf(151))
        assertEquals("de", GrammarSeed.courseOf(201))
    }
}
