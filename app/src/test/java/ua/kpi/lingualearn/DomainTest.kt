package ua.kpi.lingualearn

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import ua.kpi.lingualearn.data.prefs.SettingsStore
import ua.kpi.lingualearn.domain.Exercise
import ua.kpi.lingualearn.domain.ExerciseGenerator
import ua.kpi.lingualearn.domain.AchievementInput
import ua.kpi.lingualearn.domain.Achievements
import ua.kpi.lingualearn.domain.Leitner
import ua.kpi.lingualearn.reminder.ReminderTime
import java.util.TimeZone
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
    fun achievementsUnlockByThresholds() {
        val none = Achievements.compute(AchievementInput())
        assertTrue(none.none { it.unlocked })
        val some = Achievements.compute(AchievementInput(lessonsCompleted = 1, bestStreak = 7, learnedWords = 30, totalXp = 500))
            .associateBy { it.id }
        assertTrue(some.getValue("first_lesson").unlocked)
        assertTrue(!some.getValue("lessons_5").unlocked)
        assertEquals(0.2f, some.getValue("lessons_5").progress, 0.001f)
        assertTrue(some.getValue("streak_3").unlocked && some.getValue("streak_7").unlocked)
        assertTrue(some.getValue("words_25").unlocked && !some.getValue("words_100").unlocked)
        assertEquals(0.5f, some.getValue("xp_1000").progress, 0.001f)
    }

    @Test
    fun reminderDelayIsComputedForTodayOrTomorrow() {
        val utc = TimeZone.getTimeZone("UTC")
        val base = 1_765_324_800_000L          // 2025-12-10 00:00 UTC
        val hour = 3_600_000L
        // Зараз 10:00, нагадування о 19:00 → через 9 годин.
        assertEquals(9 * hour, ReminderTime.millisUntil(base + 10 * hour, 19, 0, utc))
        // Зараз 20:00 → наступного дня о 19:00, через 23 години.
        assertEquals(23 * hour, ReminderTime.millisUntil(base + 20 * hour, 19, 0, utc))
        // Рівно 19:00 → наступна доба.
        assertEquals(24 * hour, ReminderTime.millisUntil(base + 19 * hour, 19, 0, utc))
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
