package ua.kpi.lingualearn.ui.screens.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import ua.kpi.lingualearn.data.local.CourseEntity
import ua.kpi.lingualearn.data.local.LessonEntity
import ua.kpi.lingualearn.data.prefs.SettingsStore
import ua.kpi.lingualearn.data.repository.CourseRepository
import ua.kpi.lingualearn.data.repository.DataSource
import ua.kpi.lingualearn.data.repository.ProgressRepository
import ua.kpi.lingualearn.data.repository.TranslatorRepository
import ua.kpi.lingualearn.ui.components.LevelBadge
import ua.kpi.lingualearn.ui.components.StatCard
import ua.kpi.lingualearn.ui.components.appViewModel
import ua.kpi.lingualearn.ui.components.flagOf
import ua.kpi.lingualearn.ui.theme.Amber
import ua.kpi.lingualearn.ui.theme.Teal

data class HomeState(
    val userName: String? = null,
    val courses: List<CourseEntity> = emptyList(),
    val courseCode: String = "en",
    val level: String = "A1",
    val todayXp: Int = 0,
    val dailyGoal: Int = 50,
    val streak: Int = 0,
    val totalXp: Int = 0,
    val nextLesson: LessonEntity? = null,
    val completedLessons: Int = 0,
    val totalLessons: Int = 0,
    val dueWords: Int = 0,
)

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModel(
    private val settings: SettingsStore,
    private val courses: CourseRepository,
    progress: ProgressRepository,
    translator: TranslatorRepository,
) : ViewModel() {

    val offline = MutableStateFlow(false)

    private val lessonsInfo = settings.settings.flatMapLatest { s ->
        combine(courses.observeLessons(s.courseCode), progress.observeLessonProgress(s.courseCode)) { lessons, prog ->
            val done = prog.filter { it.bestPercent >= 80 }.map { it.lessonId }.toSet()
            Triple(lessons.firstOrNull { it.id !in done } ?: lessons.firstOrNull(), done.size, lessons.size)
        }
    }

    val state: StateFlow<HomeState> = combine(
        settings.settings,
        courses.observeCourses(),
        progress.observeStats(),
        progress.observeTodayXp(),
        combine(lessonsInfo, translator.observeDueCount()) { a, b -> a to b },
    ) { s, courseList, stats, today, (info, due) ->
        HomeState(
            userName = s.session?.name,
            courses = courseList,
            courseCode = s.courseCode,
            level = s.level,
            todayXp = today,
            dailyGoal = s.dailyGoalXp,
            streak = stats.currentStreak,
            totalXp = stats.totalXp,
            nextLesson = info.first,
            completedLessons = info.second,
            totalLessons = info.third,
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
    onGrammar: () -> Unit,
    onReview: () -> Unit,
    onTranslator: () -> Unit,
    onProfile: () -> Unit,
) {
    val vm = appViewModel { c, _ -> HomeViewModel(c.settings, c.courses, c.progress, c.translator) }
    val state by vm.state.collectAsStateWithLifecycle()
    val offline by vm.offline.collectAsStateWithLifecycle()

    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = {
                Column {
                    Text("LinguaLearn", fontWeight = FontWeight.Bold)
                    Text(
                        "Привіт, ${state.userName ?: "гість"}!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
            actions = {
                IconButton(onClick = onProfile) { Icon(Icons.Filled.AccountCircle, contentDescription = "Профіль") }
            },
        )
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (offline) {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.CloudOff, contentDescription = null)
                        Spacer(Modifier.size(8.dp))
                        Text("Сервер недоступний — працюємо офлайн, прогрес синхронізується пізніше.",
                            style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            // Вибір мови курсу
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                state.courses.forEach { c ->
                    // Три чипи ділять ширину порівну, текст не переноситься на другий рядок.
                    FilterChip(
                        selected = c.code == state.courseCode,
                        onClick = { vm.selectCourse(c.code) },
                        label = {
                            Text(
                                "${flagOf(c.code)} ${c.title}",
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // Щоденна ціль
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Щоденна ціль", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        LevelBadge(state.level)
                    }
                    LinearProgressIndicator(
                        progress = { (state.todayXp.toFloat() / state.dailyGoal).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(10.dp),
                    )
                    Text(
                        if (state.todayXp >= state.dailyGoal) "Ціль виконано! ${state.todayXp} XP сьогодні 🎉"
                        else "${state.todayXp} / ${state.dailyGoal} XP сьогодні",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatCard("днів поспіль", state.streak.toString(), Icons.Filled.LocalFireDepartment, Amber, Modifier.weight(1f))
                StatCard("всього XP", state.totalXp.toString(), Icons.Filled.EmojiEvents, Teal, Modifier.weight(1f))
            }

            // Продовжити навчання
            state.nextLesson?.let { lesson ->
                Card(Modifier.fillMaxWidth().clickable { onOpenLesson(lesson.id) }) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Продовжити навчання", style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("Урок ${lesson.orderIndex}. ${lesson.title}", style = MaterialTheme.typography.titleMedium)
                                Text("Пройдено ${state.completedLessons} з ${state.totalLessons} уроків",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Button(onClick = { onOpenLesson(lesson.id) }) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = null)
                                Text("Почати")
                            }
                        }
                    }
                }
            }

            Text("Швидкі дії", style = MaterialTheme.typography.titleMedium)
            QuickAction(Icons.Filled.School, "Усі уроки курсу", "Слова за темами від A1 до B1", onOpenLessons)
            QuickAction(Icons.AutoMirrored.Filled.MenuBook, "Граматика і речення",
                "Правила, вибір форми та побудова речень", onGrammar)
            QuickAction(Icons.Filled.Replay, "Повторення слів",
                if (state.dueWords > 0) "${state.dueWords} слів чекають на повторення" else "Особистий словник", onReview)
            QuickAction(Icons.Filled.Quiz, "Тест на визначення рівня", "12 питань, рівні A1–B1", onPlacement)
            QuickAction(Icons.Filled.Translate, "Перекладач", "Переклад, озвучення і голосовий ввід", onTranslator)
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun QuickAction(icon: ImageVector, title: String, subtitle: String, onClick: () -> Unit) {
    Card(Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(28.dp))
            Spacer(Modifier.size(14.dp))
            Column {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
