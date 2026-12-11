package ua.kpi.lingualearn.ui.screens.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import ua.kpi.lingualearn.data.local.CourseEntity
import ua.kpi.lingualearn.data.local.LessonEntity
import ua.kpi.lingualearn.data.prefs.SettingsStore
import ua.kpi.lingualearn.data.repository.CourseRepository
import ua.kpi.lingualearn.data.repository.DataSource
import ua.kpi.lingualearn.data.repository.PathRepository
import ua.kpi.lingualearn.data.repository.ProgressRepository
import ua.kpi.lingualearn.data.repository.TranslatorRepository
import ua.kpi.lingualearn.domain.PathStep
import ua.kpi.lingualearn.domain.PathUnit
import ua.kpi.lingualearn.ui.components.GradientCard
import ua.kpi.lingualearn.ui.components.IconBubble
import ua.kpi.lingualearn.ui.components.LevelBadge
import ua.kpi.lingualearn.ui.components.ProgressRing
import ua.kpi.lingualearn.ui.components.SoftCard
import ua.kpi.lingualearn.ui.components.StatCard
import ua.kpi.lingualearn.ui.components.appViewModel
import ua.kpi.lingualearn.ui.components.flagOf
import ua.kpi.lingualearn.ui.components.lessonEmoji
import ua.kpi.lingualearn.ui.theme.Amber
import ua.kpi.lingualearn.ui.theme.Coral
import ua.kpi.lingualearn.ui.theme.Gradients
import ua.kpi.lingualearn.ui.theme.Pink
import ua.kpi.lingualearn.ui.theme.Sky
import ua.kpi.lingualearn.ui.theme.Teal
import ua.kpi.lingualearn.ui.theme.Violet

data class HomeState(
    val userName: String? = null,
    val courses: List<CourseEntity> = emptyList(),
    val courseCode: String = "en",
    val level: String = "A1",
    val todayXp: Int = 0,
    val dailyGoal: Int = 50,
    val streak: Int = 0,
    val totalXp: Int = 0,
    val currentUnit: PathUnit? = null,
    val completedUnits: Int = 0,
    val totalUnits: Int = 0,
    val dueWords: Int = 0,
)

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModel(
    private val settings: SettingsStore,
    private val courses: CourseRepository,
    progress: ProgressRepository,
    translator: TranslatorRepository,
    path: PathRepository,
) : ViewModel() {

    val offline = MutableStateFlow(false)

    private val unitsInfo = settings.settings.map { it.courseCode }.flatMapLatest { code -> path.observe(code) }

    val state: StateFlow<HomeState> = combine(
        settings.settings,
        courses.observeCourses(),
        progress.observeStats(),
        progress.observeTodayXp(),
        combine(unitsInfo, translator.observeDueCount()) { a, b -> a to b },
    ) { s, courseList, stats, today, (units, due) ->
        HomeState(
            userName = s.session?.name,
            courses = courseList,
            courseCode = s.courseCode,
            level = s.level,
            todayXp = today,
            dailyGoal = s.dailyGoalXp,
            streak = stats.currentStreak,
            totalXp = stats.totalXp,
            currentUnit = units.firstOrNull { it.status == PathUnit.Status.CURRENT },
            completedUnits = units.count { it.status == PathUnit.Status.DONE },
            totalUnits = units.size,
            dueWords = due,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeState())

    init {
        viewModelScope.launch {
            offline.value = courses.refresh().getOrNull() != DataSource.SERVER
        }
    }

    fun selectCourse(code: String) = viewModelScope.launch { settings.setCourse(code) }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onOpenLesson: (Long) -> Unit,
    onOpenLessons: () -> Unit,
    onPlacement: () -> Unit,
    onOpenTopic: (Long) -> Unit,
    onReview: () -> Unit,
    onTranslator: () -> Unit,
    onProfile: () -> Unit,
) {
    val vm = appViewModel { c, _ -> HomeViewModel(c.settings, c.courses, c.progress, c.translator, c.path) }
    val state by vm.state.collectAsStateWithLifecycle()
    val offline by vm.offline.collectAsStateWithLifecycle()

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Привітання і профіль
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Привіт, ${state.userName ?: "друже"}! 👋", style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold)
                Text("Сьогодні чудовий день для ${languageGenitive(state.courseCode)}",
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            FilledTonalIconButton(onClick = onProfile, modifier = Modifier.size(48.dp)) {
                Icon(Icons.Filled.Person, contentDescription = "Профіль")
            }
        }

        // Вибір мови курсу: три «таблетки» однакової ширини
        Row(
            Modifier.fillMaxWidth().clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant).padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            state.courses.forEach { c ->
                val selected = c.code == state.courseCode
                Box(
                    Modifier.weight(1f).clip(CircleShape)
                        .background(if (selected) MaterialTheme.colorScheme.surfaceContainerLowest else Color.Transparent)
                        .clickable { vm.selectCourse(c.code) }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        "${flagOf(c.code)} ${c.title}",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        if (offline) {
            SoftCard {
                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconBubble(Coral, size = 36.dp, icon = Icons.Filled.CloudOff)
                    Spacer(Modifier.size(10.dp))
                    Text("Сервер недоступний: працюємо офлайн, прогрес синхронізується пізніше.",
                        style = MaterialTheme.typography.bodyMedium)
                }
            }
        }

        // Головна картка: щоденна ціль, серія і рівень
        val goalProgress = (state.todayXp.toFloat() / state.dailyGoal.coerceAtLeast(1)).coerceIn(0f, 1f)
        GradientCard(Gradients.hero, Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Щоденна ціль", color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.labelLarge)
                    Text(
                        if (state.todayXp >= state.dailyGoal) "Виконано! 🎉" else "${state.todayXp} / ${state.dailyGoal} XP",
                        color = Color.White, style = MaterialTheme.typography.headlineMedium,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        HeroPill("🔥 ${state.streak} ${daysWord(state.streak)}")
                        HeroPill("Рівень ${state.level}")
                    }
                }
                ProgressRing(goalProgress, size = 92.dp, stroke = 10.dp, color = Color.White,
                    trackColor = Color.White.copy(alpha = 0.25f)) {
                    Text("${(goalProgress * 100).toInt()}%", color = Color.White, style = MaterialTheme.typography.titleLarge)
                }
            }
        }

        // Продовжити навчання: наступний крок поточного розділу
        state.currentUnit?.let { unit ->
            val step = unit.nextStep
            val open = {
                step?.let { if (it.kind == PathStep.Kind.WORDS) onOpenLesson(it.id) else onOpenTopic(it.id) }
                Unit
            }
            SoftCard(Modifier.fillMaxWidth(), onClick = open) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconBubble(Teal, size = 56.dp, emoji = lessonEmoji(unit.title))
                    Spacer(Modifier.size(14.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("РОЗДІЛ ${unit.number} · ${unit.title.uppercase()}", style = MaterialTheme.typography.labelMedium,
                            color = Teal, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            step?.let { (if (it.kind == PathStep.Kind.WORDS) "Слова: " else "Граматика: ") + it.title }.orEmpty(),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        LinearProgressIndicator(
                            progress = { if (state.totalUnits == 0) 0f else state.completedUnits.toFloat() / state.totalUnits },
                            color = Teal,
                            trackColor = Teal.copy(alpha = 0.18f),
                            strokeCap = StrokeCap.Round,
                            modifier = Modifier.fillMaxWidth().height(6.dp),
                        )
                        Text("Зараховано ${state.completedUnits} з ${state.totalUnits} розділів",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Spacer(Modifier.size(10.dp))
                    FilledIconButton(
                        onClick = open,
                        colors = IconButtonDefaults.filledIconButtonColors(containerColor = Teal),
                        modifier = Modifier.size(48.dp),
                    ) { Icon(Icons.Filled.PlayArrow, contentDescription = "Почати") }
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatCard("днів поспіль", state.streak.toString(), Icons.Filled.LocalFireDepartment, Coral, Modifier.weight(1f))
            StatCard("всього XP", state.totalXp.toString(), Icons.Filled.EmojiEvents, Amber, Modifier.weight(1f))
        }

        Text("Тренування", style = MaterialTheme.typography.titleLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ActionTile("📚", Violet, "Розділи курсу", "Слова і граматика A1–B1", onOpenLessons, Modifier.weight(1f))
            ActionTile("🔁", Teal, "Повторення",
                if (state.dueWords > 0) "${state.dueWords} слів чекають" else "Ваш словник", onReview, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ActionTile("🎯", Coral, "Тест рівня", "Адаптивний, A1–B2", onPlacement, Modifier.weight(1f))
            ActionTile("🌍", Pink, "Перекладач", "Переклад і озвучення", onTranslator, Modifier.weight(1f))
        }
        Spacer(Modifier.height(4.dp))
    }
}

@Composable
private fun HeroPill(text: String) {
    Surface(color = Color.White.copy(alpha = 0.2f), shape = CircleShape) {
        Text(text, color = Color.White, style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
    }
}

@Composable
private fun ActionTile(emoji: String, color: Color, title: String, subtitle: String, onClick: () -> Unit, modifier: Modifier) {
    SoftCard(modifier, onClick = onClick) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            IconBubble(color, size = 44.dp, emoji = emoji)
            Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2, minLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}

private fun daysWord(n: Int): String {
    val m10 = n % 10
    val m100 = n % 100
    return when {
        m10 == 1 && m100 != 11 -> "день"
        m10 in 2..4 && m100 !in 12..14 -> "дні"
        else -> "днів"
    }
}

private fun languageGenitive(code: String) = when (code) {
    "en" -> "англійської 🇬🇧"
    "de" -> "німецької 🇩🇪"
    "es" -> "іспанської 🇪🇸"
    else -> "навчання"
}
