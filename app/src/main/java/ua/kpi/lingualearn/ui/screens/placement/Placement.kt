package ua.kpi.lingualearn.ui.screens.placement

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import ua.kpi.lingualearn.data.repository.ProgressRepository
import ua.kpi.lingualearn.shared.CefrLevel
import ua.kpi.lingualearn.shared.Placement
import ua.kpi.lingualearn.shared.PlacementQuestionDto
import ua.kpi.lingualearn.ui.components.LevelBadge
import ua.kpi.lingualearn.ui.components.LoadingBox
import ua.kpi.lingualearn.ui.components.appViewModel
import ua.kpi.lingualearn.ui.components.languageName

data class PlacementState(
    val loading: Boolean = true,
    val courseCode: String = "en",
    val questions: List<PlacementQuestionDto> = emptyList(),
    val index: Int = 0,
    val answers: List<Int> = emptyList(),
    val result: CefrLevel? = null,
)

class PlacementViewModel(
    private val courses: CourseRepository,
    private val progress: ProgressRepository,
    private val settings: SettingsStore,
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

    fun answer(option: Int) {
        val s = _state.value
        val answers = s.answers + option
        if (answers.size < s.questions.size) {
            _state.update { it.copy(answers = answers, index = it.index + 1) }
            return
        }
        val level = Placement.evaluate(s.questions.zip(answers))
        _state.update { it.copy(answers = answers, result = level) }
        viewModelScope.launch {
            settings.setLevel(level.name)
            val correct = s.questions.zip(answers).count { (q, a) -> q.correctIndex == a }
            progress.saveResult(null, s.courseCode, "PLACEMENT", correct, s.questions.size,
                ((System.currentTimeMillis() - startedAt) / 1000).toInt())
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlacementScreen(onDone: () -> Unit) {
    val vm = appViewModel { c, _ -> PlacementViewModel(c.courses, c.progress, c.settings) }
    val state by vm.state.collectAsStateWithLifecycle()

    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("Тест рівня: ${languageName(state.courseCode)}") },
            navigationIcon = { IconButton(onClick = onDone) { Icon(Icons.Filled.Close, contentDescription = "Закрити") } },
        )
        when {
            state.loading -> LoadingBox()
            state.result != null -> Column(
                Modifier.fillMaxSize().padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
            ) {
                Icon(Icons.Filled.WorkspacePremium, contentDescription = null, modifier = Modifier.size(80.dp),
                    tint = MaterialTheme.colorScheme.tertiary)
                Text("Ваш рівень", style = MaterialTheme.typography.titleLarge)
                LevelBadge(state.result!!.name)
                val correct = state.questions.zip(state.answers).count { (q, a) -> q.correctIndex == a }
                Text("Правильних відповідей: $correct з ${state.questions.size}")
                Text(
                    when (state.result) {
                        CefrLevel.A1 -> "Почніть з уроків рівня A1 — базові слова і фрази."
                        CefrLevel.A2 -> "Ви знаєте основи. Рекомендуємо уроки рівня A2."
                        else -> "Чудовий результат! Переходьте до уроків B1."
                    },
                )
                Button(onClick = onDone, modifier = Modifier.fillMaxWidth()) { Text("До навчання") }
            }
            else -> {
                val q = state.questions.getOrNull(state.index) ?: return@Column
                LinearProgressIndicator(
                    progress = { state.index.toFloat() / state.questions.size },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).height(8.dp),
                )
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Питання ${state.index + 1} з ${state.questions.size}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("Оберіть переклад слова", style = MaterialTheme.typography.titleMedium)
                    Text(q.prompt, style = MaterialTheme.typography.headlineMedium)
                    q.options.forEachIndexed { i, option ->
                        OutlinedButton(onClick = { vm.answer(i) }, modifier = Modifier.fillMaxWidth().height(54.dp)) { Text(option) }
                    }
                }
            }
        }
    }
}
