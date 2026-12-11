package ua.kpi.lingualearn.ui.screens.placement

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ua.kpi.lingualearn.data.prefs.SettingsStore
import ua.kpi.lingualearn.data.repository.CourseRepository
import ua.kpi.lingualearn.data.repository.PathRepository
import ua.kpi.lingualearn.data.repository.ProgressRepository
import ua.kpi.lingualearn.domain.LearningPath
import ua.kpi.lingualearn.shared.CefrLevel
import ua.kpi.lingualearn.shared.Placement
import ua.kpi.lingualearn.shared.PlacementBank
import ua.kpi.lingualearn.shared.PlacementQuestionDto
import ua.kpi.lingualearn.ui.components.rememberExitGuard
import ua.kpi.lingualearn.ui.components.GradientCard
import ua.kpi.lingualearn.ui.components.LevelBadge
import ua.kpi.lingualearn.ui.components.LoadingBox
import ua.kpi.lingualearn.ui.components.SoftCard
import ua.kpi.lingualearn.ui.components.appViewModel
import ua.kpi.lingualearn.ui.components.languageName
import ua.kpi.lingualearn.ui.components.levelColor
import ua.kpi.lingualearn.ui.theme.Coral
import ua.kpi.lingualearn.ui.theme.Gradients
import ua.kpi.lingualearn.ui.theme.Success

data class PlacementState(
    val loading: Boolean = true,
    val courseCode: String = "en",
    val questions: List<PlacementQuestionDto> = emptyList(),
    val index: Int = 0,
    val selected: Int? = null,
    val answers: List<Int> = emptyList(),
    val result: CefrLevel? = null,
    /** Скільки перших розділів курсу зараховано за результатом тесту. */
    val creditedUnits: Int = 0,
    /** Попередній рівень, якщо він вищий за новий результат: тоді він і залишається в профілі. */
    val keptLevel: CefrLevel? = null,
) {
    val current: PlacementQuestionDto? get() = questions.getOrNull(index)
    val currentLevel: CefrLevel get() = CefrLevel.parse(current?.level ?: questions.lastOrNull()?.level ?: "A1")
    val answered: List<Pair<PlacementQuestionDto, Int>> get() = questions.zip(answers)

    /** Номер питання в межах поточного рівня і кількість питань рівня. */
    val positionInLevel: Pair<Int, Int>
        get() {
            val level = current?.level ?: return 0 to 0
            val ofLevel = questions.filter { it.level == level }
            return (ofLevel.indexOfFirst { it.id == current?.id } + 1) to ofLevel.size
        }
}

/**
 * Адаптивний тест: рівні йдуть від A1 до B2. Після останнього питання рівня
 * перевіряється, чи пройдено рівень; якщо ні, тест закінчується.
 */
class PlacementViewModel(
    private val courses: CourseRepository,
    private val progress: ProgressRepository,
    private val settings: SettingsStore,
    private val path: PathRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(PlacementState())
    val state: StateFlow<PlacementState> = _state
    private val startedAt = System.currentTimeMillis()

    init {
        viewModelScope.launch {
            val code = settings.current().courseCode
            _state.value = PlacementState(loading = false, courseCode = code, questions = courses.placementQuestions(code))
        }
    }

    fun select(option: Int) = _state.update { it.copy(selected = option) }

    fun confirm() {
        val s = _state.value
        val option = s.selected ?: return
        val question = s.current ?: return
        val answers = s.answers + option
        val answered = s.questions.zip(answers)
        val next = s.questions.getOrNull(s.index + 1)
        val levelEnds = next == null || next.level != question.level
        val stop = levelEnds && !Placement.shouldContinue(CefrLevel.parse(question.level), answered)
        if (next != null && !stop) {
            _state.update { it.copy(answers = answers, index = it.index + 1, selected = null) }
            return
        }
        val level = Placement.evaluate(answered)
        _state.update { it.copy(answers = answers, selected = null, result = level) }
        viewModelScope.launch {
            // Рівень у профілі не знижується: зберігаємо найвищий досягнутий.
            val previous = CefrLevel.parse(settings.current().level)
            if (level.ordinal >= previous.ordinal) settings.setLevel(level.name)
            else _state.update { it.copy(keptLevel = previous) }
            val credited = LearningPath.unitsBelowLevel(path.current(s.courseCode), level)
            if (credited > 0) settings.raiseSkippedUnits(s.courseCode, credited)
            _state.update { it.copy(creditedUnits = credited) }
            val correct = answered.count { (q, a) -> q.correctIndex == a }
            progress.saveResult(null, s.courseCode, "PLACEMENT", correct, answered.size,
                ((System.currentTimeMillis() - startedAt) / 1000).toInt())
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlacementScreen(onDone: () -> Unit) {
    val vm = appViewModel { c, _ -> PlacementViewModel(c.courses, c.progress, c.settings, c.path) }
    val state by vm.state.collectAsStateWithLifecycle()

    val close = rememberExitGuard(active = state.result == null && state.answers.isNotEmpty(), onExit = onDone)

    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("Тест рівня: ${languageName(state.courseCode)}") },
            navigationIcon = { IconButton(onClick = close) { Icon(Icons.Filled.Close, contentDescription = "Закрити") } },
        )
        when {
            state.loading -> LoadingBox()
            state.result != null -> PlacementResult(state, onDone)
            else -> {
                val q = state.current ?: return@Column
                LevelStepper(state.currentLevel)
                Column(
                    Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    val (pos, total) = state.positionInLevel
                    Text("Рівень ${q.level} · питання $pos з $total", style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(q.instruction.ifBlank { PlacementBank.instructionFor(q.kind) }.uppercase(),
                        style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    if (q.context.isNotBlank()) {
                        Surface(color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                            shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth()) {
                            Text(q.context, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(16.dp))
                        }
                    }
                    Text(
                        q.prompt,
                        style = if (q.kind == PlacementBank.READING) MaterialTheme.typography.titleLarge
                        else MaterialTheme.typography.headlineSmall,
                    )
                    q.options.forEachIndexed { i, option ->
                        val selected = state.selected == i
                        Surface(
                            onClick = { vm.select(i) },
                            shape = MaterialTheme.shapes.medium,
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceContainerLowest,
                            border = BorderStroke(2.dp, if (selected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                        ) {
                            Text(option, style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp))
                        }
                    }
                }
                Button(
                    onClick = { vm.confirm() },
                    enabled = state.selected != null,
                    modifier = Modifier.fillMaxWidth().padding(16.dp).height(52.dp),
                ) { Text("Далі", style = MaterialTheme.typography.titleMedium) }
            }
        }
    }
}

/** Чотири кроки A1–B2: пройдені, поточний і ще не відкриті. */
@Composable
private fun LevelStepper(current: CefrLevel) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        CefrLevel.entries.forEach { level ->
            val color = when {
                level < current -> Success
                level == current -> levelColor(level.name)
                else -> MaterialTheme.colorScheme.outlineVariant
            }
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.fillMaxWidth().height(8.dp).clip(CircleShape).background(color))
                Text(level.name, style = MaterialTheme.typography.labelMedium,
                    color = if (level <= current) color else MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun PlacementResult(state: PlacementState, onDone: () -> Unit) {
    val level = state.result ?: return
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("Ваш рівень", style = MaterialTheme.typography.titleLarge)
        GradientCard(Gradients.hero, Modifier.size(150.dp)) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(level.name, style = MaterialTheme.typography.displaySmall, color = Color.White)
            }
        }
        Text(
            when (level) {
                CefrLevel.A1 -> "Початковий рівень. Почніть з першого розділу: базові слова і перші граматичні теми."
                CefrLevel.A2 -> "Ви впевнено знаєте основи, тож можна починати з розділів A2."
                CefrLevel.B1 -> "Середній рівень: можна починати з розділів B1."
                CefrLevel.B2 -> "Вищий за середній! Розділи B1 допоможуть повторити граматику і розширити словник."
            },
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodyLarge,
        )
        state.keptLevel?.let { kept ->
            Text(
                "У профілі залишається ваш попередній вищий рівень $kept.",
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (state.creditedUnits > 0) {
            Text(
                (if (state.creditedUnits == 1) "Розділ 1 зараховано" else "Розділи 1–${state.creditedUnits} зараховано") +
                    " автоматично, можна починати з розділу ${state.creditedUnits + 1}.",
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.bodyMedium,
                color = Success,
            )
        }
        // Результат по кожному рівню, до якого дійшов тест.
        SoftCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Результати за рівнями", style = MaterialTheme.typography.titleMedium)
                CefrLevel.entries.forEach { l ->
                    val forLevel = state.answered.filter { it.first.level == l.name }
                    val correct = forLevel.count { (q, a) -> q.correctIndex == a }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        LevelBadge(l.name)
                        Spacer(Modifier.size(12.dp))
                        if (forLevel.isEmpty()) {
                            Text("не перевірявся", color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                        } else {
                            LinearProgressIndicator(
                                progress = { correct.toFloat() / forLevel.size },
                                color = if (Placement.passed(forLevel)) Success else Coral,
                                strokeCap = StrokeCap.Round,
                                modifier = Modifier.weight(1f).height(8.dp),
                            )
                            Spacer(Modifier.size(12.dp))
                            Text("$correct/${forLevel.size}", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }
        Text("Тест перевіряє граматику, лексику в контексті, розуміння речень і читання.",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center)
        Button(onClick = onDone, modifier = Modifier.fillMaxWidth().height(52.dp)) { Text("До навчання") }
    }
}
