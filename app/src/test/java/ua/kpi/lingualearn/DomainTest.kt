package ua.kpi.lingualearn

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import ua.kpi.lingualearn.data.prefs.SettingsStore
import ua.kpi.lingualearn.domain.Exercise
import ua.kpi.lingualearn.domain.ExerciseGenerator
import ua.kpi.lingualearn.domain.Leitner
import ua.kpi.lingualearn.domain.StudyWord
import ua.kpi.lingualearn.shared.GrammarSeed
import ua.kpi.lingualearn.shared.SentenceBuilder
import ua.kpi.lingualearn.ui.screens.profile.AuthValidator
import kotlin.random.Random

class DomainTest {

    private val words = (1..8).map { StudyWord(it.toLong(), "term$it", "переклад$it", "", "", "en") }

    @Test
    fun generatorCreatesRequestedNumberOfExercises() {
        val list = ExerciseGenerator(Random(1)).generate(words, count = 10)
        assertEquals(10, list.size)
        assertTrue(list.take(2).all { it is Exercise.ChooseTranslation })
    }

    @Test
    fun choiceExercisesContainCorrectAnswer() {
        val list = ExerciseGenerator(Random(7)).generate(words, count = 30)
        list.forEach { e ->
            when (e) {
                is Exercise.ChooseTranslation -> assertEquals(e.word.translation, e.options[e.correctIndex])
                is Exercise.ChooseTerm -> assertEquals(e.word.term, e.options[e.correctIndex])
                is Exercise.Listening -> assertEquals(e.word.term, e.options[e.correctIndex])
                else -> Unit
            }
            if (e is Exercise.ChooseTranslation) {
                assertEquals(4, e.options.size)
                assertEquals(e.options.size, e.options.toSet().size)
            }
        }
    }

    @Test
    fun generatorWithoutSpeakingNeverCreatesSpeaking() {
        val list = ExerciseGenerator(Random(3)).generate(words, count = 40, includeSpeaking = false)
        assertTrue(list.none { it is Exercise.Speaking })
    }

    @Test
    fun emptyWordsGiveEmptySession() {
        assertTrue(ExerciseGenerator().generate(emptyList()).isEmpty())
    }

    @Test
    fun grammarSessionMixesGapsAndSentences() {
        val topic = GrammarSeed.topicsFor("en").first()
        val list = ExerciseGenerator(Random(5)).grammar(topic, "en")
        assertEquals(topic.gaps.size + topic.sentences.size, list.size)
        assertTrue(list.first() is Exercise.FillGap)
        assertTrue(list[1] is Exercise.BuildSentence)
        list.filterIsInstance<Exercise.FillGap>().forEach { g ->
            val original = topic.gaps.first { it.id == g.key }
            // Після перемішування правильний індекс вказує на ту саму відповідь.
            assertEquals(original.options[original.correctIndex], g.answer)
            assertTrue(!g.fullSentence.contains(SentenceBuilder.GAP))
        }
        list.filterIsInstance<Exercise.BuildSentence>().forEach { b ->
            val original = topic.sentences.first { it.id == b.key }
            assertEquals(SentenceBuilder.tokenize(b.target).size + original.distractors.size, b.tiles.size)
            assertTrue(!b.byEar)
        }
    }

    @Test
    fun lessonSentencesAreBuiltFromExamples() {
        val lessonWords = listOf(
            StudyWord(1, "hello", "привіт", "", "Hello, how are you?", "en"),
            StudyWord(2, "yes", "так", "", "Yes.", "en"),            // занадто коротке речення
            StudyWord(3, "milk", "молоко", "", "", "en"),             // немає прикладу
        )
        val list = ExerciseGenerator(Random(2)).sentencesFromExamples(lessonWords, count = 2)
        assertEquals(1, list.size)
        val e = list.single()
        assertTrue(e.byEar)
        assertEquals(1L, e.key)
        // Складене з плиток у правильному порядку речення приймається.
        assertTrue(SentenceBuilder.isCorrect(SentenceBuilder.tokenize(e.target), e.target))
        assertEquals(e.tiles.sorted(), listOf("Hello", "how", "are", "you").sorted())
    }

    @Test
    fun leitnerMovesWordsBetweenBoxes() {
        assertEquals(2, Leitner.nextBox(1, true))
        assertEquals(5, Leitner.nextBox(5, true))
        assertEquals(1, Leitner.nextBox(4, false))
        assertTrue(Leitner.intervalMs(3) > Leitner.intervalMs(2))
        assertEquals(0L, Leitner.intervalMs(1))
    }

    @Test
    fun authValidation() {
        assertNull(AuthValidator.validate("Вадим", "vadym@kpi.ua", "secret1"))
        assertEquals("Вкажіть ім'я", AuthValidator.validate(" ", "a@b.cc", "secret1"))
        assertEquals("Некоректний email", AuthValidator.validate(null, "wrong", "secret1"))
        assertEquals("Пароль має містити щонайменше 6 символів", AuthValidator.validate(null, "a@b.cc", "123"))
    }

    @Test
    fun serverUrlIsNormalized() {
        assertEquals("http://192.168.0.5:8080/", SettingsStore.normalizeUrl("192.168.0.5:8080"))
        assertEquals("https://api.example.com/", SettingsStore.normalizeUrl(" https://api.example.com "))
    }
}
