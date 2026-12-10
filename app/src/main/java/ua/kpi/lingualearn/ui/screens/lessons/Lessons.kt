package ua.kpi.lingualearn.ui.screens.lessons

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import ua.kpi.lingualearn.data.local.LessonEntity
import ua.kpi.lingualearn.data.prefs.SettingsStore
import ua.kpi.lingualearn.data.repository.CourseRepository
import ua.kpi.lingualearn.data.repository.ProgressRepository
import ua.kpi.lingualearn.ui.components.IconBubble
import ua.kpi.lingualearn.ui.components.LevelBadge
import ua.kpi.lingualearn.ui.components.ProgressRing
import ua.kpi.lingualearn.ui.components.SoftCard
import ua.kpi.lingualearn.ui.components.appViewModel
import ua.kpi.lingualearn.ui.components.flagOf
import ua.kpi.lingualearn.ui.components.languageName
import ua.kpi.lingualearn.ui.components.lessonEmoji
import ua.kpi.lingualearn.ui.screens.grammar.GrammarTopicsList
import ua.kpi.lingualearn.ui.theme.CardAccents
import ua.kpi.lingualearn.ui.theme.Success

data class LessonItem(val lesson: LessonEntity, val bestPercent: Int?, val attempts: Int)

data class LessonsState(val courseCode: String = "en", val items: List<LessonItem> = emptyList())

@OptIn(ExperimentalCoroutinesApi::class)
class LessonsViewModel(
    settings: SettingsStore,
    private val courses: CourseRepository,
    progress: ProgressRepository,
) : ViewModel() {

    val refreshing = MutableStateFlow(false)

    val state: StateFlow<LessonsState> = settings.settings.flatMapLatest { s ->
        combine(courses.observeLessons(s.courseCode), progress.observeLessonProgress(s.courseCode)) { lessons, prog ->
            val byId = prog.associateBy { it.lessonId }
            LessonsState(s.courseCode, lessons.map { LessonItem(it, byId[it.id]?.bestPercent, byId[it.id]?.attempts ?: 0) })
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LessonsState())

    fun refresh() = viewModelScope.launch {
        refreshing.value = true
        courses.refresh()
        refreshing.value = false
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LessonsScreen(onOpenLesson: (Long) -> Unit, onOpenGrammar: (Long) -> Unit) {
    val vm = appViewModel { c, _ -> LessonsViewModel(c.settings, c.courses, c.progress) }
    val state by vm.state.collectAsStateWithLifecycle()
    val refreshing by vm.refreshing.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableIntStateOf(0) }

    Column(Modifier.fillMaxSize()) {
        TopAppBar(title = { Text("${flagOf(state.courseCode)} ${languageName(state.courseCode)}: навчання") })
        TabRow(selectedTabIndex = tab) {
            Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Слова") })
            Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Граматика") })
        }
        if (tab == 1) {
            GrammarTopicsList(onOpenTopic = onOpenGrammar)
            return@Column
        }
        PullToRefreshBox(isRefreshing = refreshing, onRefresh = { vm.refresh() }, modifier = Modifier.fillMaxSize()) {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                items(state.items, key = { it.lesson.id }) { item ->
                    LessonRow(item, onClick = { onOpenLesson(item.lesson.id) })
                }
            }
        }
    }
}

@Composable
private fun LessonRow(item: LessonItem, onClick: () -> Unit) {
    val accent = CardAccents[(item.lesson.orderIndex - 1).mod(CardAccents.size)]
    SoftCard(Modifier.fillMaxWidth(), onClick = onClick) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            IconBubble(accent, size = 54.dp, emoji = lessonEmoji(item.lesson.title))
            Spacer(Modifier.size(14.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("УРОК ${item.lesson.orderIndex}", style = MaterialTheme.typography.labelMedium, color = accent)
                Text(item.lesson.title, style = MaterialTheme.typography.titleMedium)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    LevelBadge(item.lesson.level)
                    Spacer(Modifier.size(8.dp))
                    Text(
                        item.lesson.topic + if (item.attempts > 0) " · спроб: ${item.attempts}" else "",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }
            val best = item.bestPercent
            when {
                best == null -> Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null,
                    tint = MaterialTheme.colorScheme.outline)
                best >= 80 -> IconBubble(Success, size = 40.dp, icon = Icons.Filled.CheckCircle)
                else -> ProgressRing(best / 100f, size = 42.dp, stroke = 5.dp, color = accent) {
                    Text("$best", style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}
