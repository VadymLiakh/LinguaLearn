package ua.kpi.lingualearn.ui.screens.exercise

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ua.kpi.lingualearn.data.prefs.SettingsStore
import ua.kpi.lingualearn.data.repository.CourseRepository
import ua.kpi.lingualearn.data.repository.GrammarRepository
import ua.kpi.lingualearn.data.repository.PathRepository
import ua.kpi.lingualearn.data.repository.ProgressRepository
import ua.kpi.lingualearn.data.repository.TranslatorRepository
import ua.kpi.lingualearn.data.repository.toStudyWord
import ua.kpi.lingualearn.domain.Exercise
import ua.kpi.lingualearn.domain.ExerciseGenerator
import ua.kpi.lingualearn.domain.LearningPath
import ua.kpi.lingualearn.domain.PathStep
import ua.kpi.lingualearn.domain.StudyWord
import ua.kpi.lingualearn.speech.TtsManager
import ua.kpi.lingualearn.shared.KeyboardLayout
import ua.kpi.lingualearn.shared.SentenceBuilder
import ua.kpi.lingualearn.shared.TextMatch

data class Feedback(val correct: Boolean, val correctAnswer: String, val note: String? = null)

data class ExerciseUiState(
    val loading: Boolean = true,
    val title: String = "",
    val exercises: List<Exercise> = emptyList(),
    val index: Int = 0,
    val selected: Int? = null,
    val typed: String = "",
    /** Індекси плиток, з яких користувач уже склав речення (у порядку натискання). */
    val built: List<Int> = emptyList(),
    val feedback: Feedback? = null,
    val correctCount: Int = 0,
    val skipped: Int = 0,
    val finished: Boolean = false,
    val xpEarned: Int = 0,
    val empty: Boolean = false,
    /** Для заліку екстерном: чи складено (null — інший режим). */
    val examPassed: Boolean? = null,
) {
    val current: Exercise? get() = exercises.getOrNull(index)
    val answeredTotal: Int get() = exercises.size - skipped
    val progress: Float get() = if (exercises.isEmpty()) 0f else (index + if (feedback != null) 1 else 0).toFloat() / exercises.size
}

/**
 * Логіка сесії вправ: генерація, перевірка відповідей, підрахунок результату,
 * збереження прогресу та запуск синхронізації.
 */
class ExerciseViewModel(
    handle: SavedStateHandle,
    private val courses: CourseRepository,
    private val grammar: GrammarRepository,
    private val progress: ProgressRepository,
    private val translator: TranslatorRepository,
    private val settings: SettingsStore,
    private val tts: TtsManager,
    private val path: PathRepository,
    private val generator: ExerciseGenerator = ExerciseGenerator(),
) : ViewModel() {

    private val mode: String = handle["mode"] ?: "lesson"
    private val id: Long = handle["id"] ?: 0L

    private val _state = MutableStateFlow(ExerciseUiState())
    val state: StateFlow<ExerciseUiState> = _state

    private var courseCode = "en"
    private var startedAt = System.currentTimeMillis()
    private val answers = mutableMapOf<Long, Boolean>()

    init { load() }

    fun load() = viewModelScope.launch {
        _state.value = ExerciseUiState()
        answers.clear()
        startedAt = System.currentTimeMillis()
        courseCode = settings.current().courseCode
        if (mode == "exam") {
            val exercises = examExercises(id.toInt())
            _state.value = ExerciseUiState(
                loading = false, title = "Залік екстерном", exercises = exercises, empty = exercises.isEmpty(),
            )
            return@launch
        }
        if (mode == "grammar") {
            val topic = grammar.topic(id)
            courseCode = topic?.courseCode ?: courseCode
            val exercises = topic?.let { generator.grammar(it, it.courseCode) }.orEmpty()
            _state.value = ExerciseUiState(
                loading = false, title = topic?.title ?: "Граматика", exercises = exercises, empty = exercises.isEmpty(),
            )
            return@launch
        }
        val (title, words, pool) = if (mode == "review") {
            val saved = translator.dueForReview(10).map { w ->
                // Термін вправи завжди іноземною мовою, переклад — українською.
                val sw = w.toStudyWord()
                if (w.sourceLang == "uk") sw.copy(term = w.translation, translation = w.term, lang = w.targetLang) else sw
            }
            // Решту сесії доповнюємо словами з розділів, які вже траплялися у вправах.
            val fromUnits = courses.wordsToRepeat(courseCode, 10 - saved.size).map { it.toStudyWord(courseCode) }
            val words = saved + fromUnits
            Triple("Повторення слів", words, words + courses.wordsOfCourse(courseCode).map { it.toStudyWord(courseCode) })
        } else {
            val lesson = courses.lesson(id)
            courseCode = lesson?.courseCode ?: courseCode
            val words = courses.words(id).map { it.toStudyWord(courseCode) }
            // Неправильні варіанти беремо зі слів того самого уроку, щоб вони відповідали темі.
            // Лише якщо слів в уроці замало, добираємо їх з усього курсу.
            val pool = if (words.size >= 4) words else courses.wordsOfCourse(courseCode).map { it.toStudyWord(courseCode) }
            Triple(lesson?.title ?: "Урок", words, pool)
        }
        val wordExercises = generator.generate(words, pool, count = if (mode == "review") minOf(10, words.size * 2) else 10)
        // В уроці після вправ на слова — побудова речень із прикладів (на слух).
        val exercises = if (mode == "lesson") wordExercises + generator.sentencesFromExamples(words, 2) else wordExercises
        _state.value = ExerciseUiState(loading = false, title = title, exercises = exercises, empty = exercises.isEmpty())
        speakIfListening()
    }

    /**
     * Залік екстерном для відкриття розділу [target]: з кожного незарахованого розділу перед ним
     * по три завдання на слова і по три на граматику (без аудіо, щоб скласти можна було будь-де).
     */
    private suspend fun examExercises(target: Int): List<Exercise> {
        val units = LearningPath.unitsToTest(path.current(courseCode), target)
        return units.flatMap { unit ->
            unit.steps.flatMap { step ->
                when (step.kind) {
                    PathStep.Kind.WORDS -> {
                        val words = courses.words(step.id).map { it.toStudyWord(courseCode) }
                        generator.generate(words, words, count = LearningPath.CHECKPOINT_WORDS_PER_UNIT,
                            includeSpeaking = false, includeListening = false)
                    }
                    PathStep.Kind.GRAMMAR -> grammar.topic(step.id)
                        ?.let { generator.grammar(it, courseCode).filterIsInstance<Exercise.FillGap>() }
                        .orEmpty().take(LearningPath.CHECKPOINT_GAPS_PER_UNIT)
                }
            }
        }
    }

    fun speak(word: StudyWord) { tts.speak(word.term, word.lang) }

    /** Озвучує поточну вправу: слово, речення для складання або (після відповіді) повне речення з пропуском. */
    fun speakCurrent() {
        when (val e = _state.value.current) {
            is Exercise.WordExercise -> speak(e.word)
            is Exercise.BuildSentence -> tts.speak(e.target, e.lang)
            is Exercise.FillGap -> tts.speak(e.fullSentence, e.lang)
            null -> Unit
        }
    }

    /** Натискання на плитку внизу: слово переходить у речення. */
    fun tapTile(index: Int) {
        val s = _state.value
        if (s.feedback != null || index in s.built || s.current !is Exercise.BuildSentence) return
        _state.update { it.copy(built = it.built + index) }
    }

    /** Натискання на слово в реченні: воно повертається назад до плиток. */
    fun removeBuilt(position: Int) {
        if (_state.value.feedback != null) return
        _state.update { it.copy(built = it.built.filterIndexed { i, _ -> i != position }) }
    }

    fun checkSentence() {
        val s = _state.value
        val e = s.current as? Exercise.BuildSentence ?: return
        if (s.feedback != null || s.built.isEmpty()) return
        val answer = s.built.map { e.tiles[it] }
        val ok = SentenceBuilder.isCorrect(answer, e.target, e.alternatives)
        finishAnswer(ok, e.target, note = e.translation.ifBlank { null })
        tts.speak(e.target, e.lang)
    }

    fun select(option: Int) {
        val s = _state.value
        if (s.feedback != null) return
        val (correctIndex, answer) = when (val e = s.current) {
            is Exercise.ChooseTranslation -> e.correctIndex to e.options[e.correctIndex]
            is Exercise.ChooseTerm -> e.correctIndex to e.options[e.correctIndex]
            is Exercise.Listening -> e.correctIndex to e.options[e.correctIndex]
            is Exercise.FillGap -> e.correctIndex to e.fullSentence
            else -> return
        }
        _state.update { it.copy(selected = option) }
        val gap = s.current as? Exercise.FillGap
        finishAnswer(option == correctIndex, answer, note = gap?.translation)
    }

    /** Введення відповіді; латиницю з англійської розкладки одразу перетворюємо на українські літери. */
    fun onTyped(text: String) = _state.update {
        val expected = (it.current as? Exercise.TypeTranslation)?.word?.translation.orEmpty()
        it.copy(typed = KeyboardLayout.liveFix(text, expected.any { c -> c in '\u0400'..'\u04FF' }))
    }

    fun submitTyped() {
        val s = _state.value
        val e = s.current as? Exercise.TypeTranslation ?: return
        if (s.feedback != null || s.typed.isBlank()) return
        // Якщо відповідь набрано з англійською розкладкою («ghbdsn»), перекладаємо її в українську («привіт»).
        val answer = KeyboardLayout.fixForExpected(s.typed, e.word.translation)
        if (answer != s.typed) _state.update { it.copy(typed = answer) }
        val ok = TextMatch.isAccepted(answer, e.word.translation)
        finishAnswer(ok, e.word.translation)
    }

    /** Результат розпізнавання мовлення для вправи «Вимова». */
    fun onSpeech(hypotheses: List<String>) {
        val s = _state.value
        val e = s.current as? Exercise.Speaking ?: return
        if (s.feedback != null) return
        val score = TextMatch.pronunciationScore(hypotheses, e.word.term)
        val heard = hypotheses.firstOrNull().orEmpty()
        finishAnswer(score >= 0.8, e.word.term, note = "Розпізнано: «$heard» (${(score * 100).toInt()}%)")
    }

    /** Користувач не може зараз слухати (вправи на слух) або говорити (вимова). */
    private var audioOff = false
    private var micOff = false

    /**
     * Пропуск вправи (немає навушників, мікрофона чи розпізнавання мовлення) — не впливає на результат.
     * Після пропуску такі вправи вимикаються до кінця сесії:
     * аудіювання замінюється вибором слова за перекладом, решта вправ на слух і вимову пропускається.
     */
    fun skip() {
        when (val e = _state.value.current) {
            is Exercise.Listening -> audioOff = true
            is Exercise.BuildSentence -> if (e.byEar) audioOff = true
            is Exercise.Speaking -> micOff = true
            else -> Unit
        }
        _state.update { it.copy(skipped = it.skipped + 1) }
        next()
    }

    /** Чи треба пропустити вправу, бо користувач вимкнув звук або мікрофон у цій сесії. */
    private fun unavailable(e: Exercise): Boolean =
        (audioOff && e is Exercise.BuildSentence && e.byEar) || (micOff && e is Exercise.Speaking)

    private fun finishAnswer(correct: Boolean, correctAnswer: String, note: String? = null) {
        val current = _state.value.current ?: return
        // Сила знання враховується лише для слів (вправи на слово і диктант із прикладу до слова).
        if (current is Exercise.WordExercise || (current is Exercise.BuildSentence && current.byEar)) {
            answers[current.key] = (answers[current.key] ?: true) && correct
        }
        _state.update {
            it.copy(
                feedback = Feedback(correct, correctAnswer, note),
                correctCount = it.correctCount + if (correct) 1 else 0,
            )
        }
    }

    fun next() {
        val s = _state.value
        var index = s.index + 1
        var skipped = s.skipped
        val exercises = s.exercises.toMutableList()
        while (index < exercises.size) {
            val e = exercises[index]
            when {
                // Без звуку аудіювання стає вибором слова за перекладом (ті самі варіанти).
                audioOff && e is Exercise.Listening -> {
                    exercises[index] = Exercise.ChooseTerm(e.word, e.options, e.correctIndex)
                    break
                }
                unavailable(e) -> { skipped++; index++ }
                else -> break
            }
        }
        if (index >= exercises.size) {
            _state.update { it.copy(skipped = skipped) }
            finishSession()
        } else {
            _state.update {
                it.copy(exercises = exercises, index = index, skipped = skipped, selected = null, typed = "",
                    built = emptyList(), feedback = null)
            }
            speakIfListening()
        }
    }

    private fun speakIfListening() {
        when (val e = _state.value.current) {
            is Exercise.Listening -> speak(e.word)
            is Exercise.BuildSentence -> if (e.byEar) tts.speak(e.target, e.lang)
            else -> Unit
        }
    }

    private fun finishSession() = viewModelScope.launch {
        val s = _state.value
        val duration = ((System.currentTimeMillis() - startedAt) / 1000).toInt()
        val xp = progress.saveResult(
            lessonId = if (mode == "review" || mode == "exam") null else id,
            courseCode = courseCode,
            type = when (mode) {
                "lesson" -> "LESSON"
                "grammar" -> "GRAMMAR"
                "exam" -> "EXAM"
                else -> "REVIEW"
            },
            correct = s.correctCount,
            total = s.answeredTotal,
            durationSec = duration,
        )
        when (mode) {
            "lesson" -> progress.updateWordProgress(answers)
            "review" -> {
                // Збережені слова мають від'ємні id, слова розділів — додатні.
                translator.applyReview(answers.filterKeys { it < 0 }.mapKeys { -it.key })
                progress.updateWordProgress(answers.filterKeys { it > 0 })
            }
        }
        val examPassed = if (mode == "exam") {
            val passed = s.answeredTotal > 0 && s.correctCount * 100 / s.answeredTotal >= LearningPath.PASS_PERCENT
            if (passed) settings.raiseSkippedUnits(courseCode, id.toInt() - 1)
            passed
        } else null
        _state.update { it.copy(finished = true, xpEarned = xp, feedback = null, examPassed = examPassed) }
        if (settings.current().session != null) progress.sync(courseCode)
    }
}
