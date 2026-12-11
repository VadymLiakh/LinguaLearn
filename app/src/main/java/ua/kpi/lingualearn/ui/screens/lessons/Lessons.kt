package ua.kpi.lingualearn.ui.screens.lessons

import androidx.compose.ui.platform.LocalContext
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import ua.kpi.lingualearn.data.prefs.SettingsStore
import ua.kpi.lingualearn.data.repository.CourseRepository
import ua.kpi.lingualearn.data.repository.PathRepository
import ua.kpi.lingualearn.domain.LearningPath
import ua.kpi.lingualearn.domain.PathStep
import ua.kpi.lingualearn.domain.PathUnit
import ua.kpi.lingualearn.ui.components.IconBubble
import ua.kpi.lingualearn.ui.components.LevelBadge
import ua.kpi.lingualearn.ui.components.LoadingBox
import ua.kpi.lingualearn.ui.components.ProgressRing
import ua.kpi.lingualearn.ui.components.appViewModel
import ua.kpi.lingualearn.ui.components.flagOf
import ua.kpi.lingualearn.ui.components.languageName
import ua.kpi.lingualearn.ui.components.lessonEmoji
import ua.kpi.lingualearn.ui.theme.CardAccents
import ua.kpi.lingualearn.ui.theme.Success

/** [loaded] = false, поки дані ще не прийшли: тоді список не малюється, щоб не скидалась позиція прокрутки. */
data class UnitsState(val courseCode: String = "en", val units: List<PathUnit> = emptyList(), val loaded: Boolean = false)

/** Розділи курсу: кожен розділ поєднує тему слів і граматику, розділи відкриваються по черзі. */
@OptIn(ExperimentalCoroutinesApi::class)
class LessonsViewModel(
    settings: SettingsStore,
    private val courses: CourseRepository,
    path: PathRepository,
) : ViewModel() {

    val refreshing = MutableStateFlow(false)

    val state: StateFlow<UnitsState> = settings.settings.map { it.courseCode }.flatMapLatest { code ->
        path.observe(code).map { UnitsState(code, it, loaded = true) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UnitsState())

    fun refresh() = viewModelScope.launch {
        refreshing.value = true
        courses.refresh()
        refreshing.value = false
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LessonsScreen(onOpenLesson: (Long) -> Unit, onOpenGrammar: (Long) -> Unit, onExam: (Int) -> Unit) {
    val vm = appViewModel { c, _ -> LessonsViewModel(c.settings, c.courses, c.path) }
    val state by vm.state.collectAsStateWithLifecycle()
    val refreshing by vm.refreshing.collectAsStateWithLifecycle()
    var examFor by remember { mutableStateOf<PathUnit?>(null) }
    val context = LocalContext.current

    Column(Modifier.fillMaxSize()) {
        TopAppBar(title = { Text("${flagOf(state.courseCode)} ${languageName(state.courseCode)}: розділи") })
        if (!state.loaded) {
            LoadingBox()
            return@Column
        }
        PullToRefreshBox(isRefreshing = refreshing, onRefresh = { vm.refresh() }, modifier = Modifier.fillMaxSize()) {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                item { CourseSummary(state.units) }
                items(state.units, key = { it.number }) { unit ->
                    UnitCard(
                        unit,
                        onStep = { step ->
                            when (step.kind) {
                                PathStep.Kind.WORDS -> onOpenLesson(step.id)
                                PathStep.Kind.GRAMMAR -> onOpenGrammar(step.id)
                            }
                        },
                        onExam = { examFor = unit },
                        onLocked = {
                            Toast.makeText(
                                context,
                                "Розділ відкриється після розділу ${unit.number - 1}. Або складіть його екстерном.",
                                Toast.LENGTH_SHORT,
                            ).show()
                        },
                    )
                }
            }
        }
    }

    examFor?.let { target ->
        val toTest = LearningPath.unitsToTest(state.units, target.number)
        val tasks = toTest.sumOf { u ->
            u.steps.sumOf { if (it.kind == PathStep.Kind.WORDS) LearningPath.CHECKPOINT_WORDS_PER_UNIT else LearningPath.CHECKPOINT_GAPS_PER_UNIT }
        }
        AlertDialog(
            onDismissRequest = { examFor = null },
            title = { Text("Скласти екстерном") },
            text = {
                Text(
                    "Щоб відкрити розділ ${target.number} «${target.title}», складіть залік " +
                        LearningPath.unitsLabel(toTest.map { it.number }) +
                        ": ${LearningPath.tasksLabel(tasks)} на слова і граматику. " +
                        "Потрібно щонайменше ${LearningPath.PASS_PERCENT}% правильних відповідей.",
                )
            },
            confirmButton = {
                TextButton(onClick = { examFor = null; onExam(target.number) }) { Text("Почати залік") }
            },
            dismissButton = { TextButton(onClick = { examFor = null }) { Text("Скасувати") } },
        )
    }
}

@Composable
private fun CourseSummary(units: List<PathUnit>) {
    if (units.isEmpty()) return
    val done = units.count { it.status == PathUnit.Status.DONE }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Кожен розділ: слова теми і граматика. Наступний розділ відкривається, коли обидві частини пройдено " +
            "на ${LearningPath.PASS_PERCENT}%+. Якщо матеріал уже знайомий, розділ можна скласти екстерном.",
            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(verticalAlignment = Alignment.CenterVertically) {
            LinearProgressIndicator(
                progress = { done.toFloat() / units.size },
                strokeCap = StrokeCap.Round,
                modifier = Modifier.weight(1f).height(8.dp),
            )
            Spacer(Modifier.size(12.dp))
            Text("$done / ${units.size}", style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun UnitCard(unit: PathUnit, onStep: (PathStep) -> Unit, onExam: () -> Unit, onLocked: () -> Unit) {
    val accent = CardAccents[(unit.number - 1).mod(CardAccents.size)]
    val locked = unit.status == PathUnit.Status.LOCKED
    val current = unit.status == PathUnit.Status.CURRENT
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        border = BorderStroke(
            if (current) 2.dp else 1.dp,
            if (current) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
        ),
        modifier = Modifier.fillMaxWidth().then(if (locked) Modifier.clickable(onClick = onLocked) else Modifier),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.alpha(if (locked) 0.55f else 1f), verticalAlignment = Alignment.CenterVertically) {
                IconBubble(accent, size = 52.dp, emoji = lessonEmoji(unit.title))
                Spacer(Modifier.size(14.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        when {
                            current -> "РОЗДІЛ ${unit.number} · ЗАРАЗ ВИВЧАЄТЕ"
                            unit.skipped -> "РОЗДІЛ ${unit.number} · СКЛАДЕНО ЕКСТЕРНОМ"
                            else -> "РОЗДІЛ ${unit.number}"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = if (current) MaterialTheme.colorScheme.primary else accent,
                    )
                    Text(unit.title, style = MaterialTheme.typography.titleMedium)
                    LevelBadge(unit.level)
                }
                when (unit.status) {
                    PathUnit.Status.DONE -> Icon(Icons.Filled.CheckCircle, contentDescription = "Зараховано", tint = Success,
                        modifier = Modifier.size(30.dp))
                    PathUnit.Status.LOCKED -> Icon(Icons.Filled.Lock, contentDescription = "Закрито",
                        tint = MaterialTheme.colorScheme.outline)
                    PathUnit.Status.CURRENT -> {}
                }
            }
            unit.steps.forEach { step -> StepRow(step, enabled = !locked, accent = accent, onClick = { if (locked) onLocked() else onStep(step) }) }
            if (locked) {
                OutlinedButton(onClick = onExam, modifier = Modifier.fillMaxWidth()) { Text("Скласти екстерном") }
            }
        }
    }
}

@Composable
private fun StepRow(step: PathStep, enabled: Boolean, accent: androidx.compose.ui.graphics.Color, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth()
            .clickable(onClick = onClick)
            .alpha(if (enabled) 1f else 0.55f)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconBubble(accent, size = 36.dp, emoji = if (step.kind == PathStep.Kind.WORDS) "📖" else "🧩")
        Spacer(Modifier.size(12.dp))
        Column(Modifier.weight(1f)) {
            Text(if (step.kind == PathStep.Kind.WORDS) "Слова" else "Граматика",
                style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(step.title, style = MaterialTheme.typography.bodyLarge)
        }
        val best = step.bestPercent
        when {
            step.done -> Icon(Icons.Filled.CheckCircle, contentDescription = "Пройдено", tint = Success)
            best != null -> ProgressRing(best / 100f, size = 36.dp, stroke = 4.dp, color = accent) {
                Text("$best", style = MaterialTheme.typography.labelSmall)
            }
            enabled -> Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null,
                tint = MaterialTheme.colorScheme.outline)
        }
    }
}
