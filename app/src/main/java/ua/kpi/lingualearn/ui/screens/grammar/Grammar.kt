package ua.kpi.lingualearn.ui.screens.grammar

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.SavedStateHandle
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
import ua.kpi.lingualearn.data.local.GrammarTopicEntity
import ua.kpi.lingualearn.data.prefs.SettingsStore
import ua.kpi.lingualearn.data.repository.GrammarRepository
import ua.kpi.lingualearn.data.repository.ProgressRepository
import ua.kpi.lingualearn.shared.GrammarTopicDto
import ua.kpi.lingualearn.speech.TtsManager
import ua.kpi.lingualearn.ui.components.LevelBadge
import ua.kpi.lingualearn.ui.components.LoadingBox
import ua.kpi.lingualearn.ui.components.SectionTitle
import ua.kpi.lingualearn.ui.components.SpeakButton
import ua.kpi.lingualearn.ui.components.appViewModel
import ua.kpi.lingualearn.ui.components.flagOf
import ua.kpi.lingualearn.ui.theme.Success

// ---------------- Список граматичних тем ----------------

data class TopicItem(val topic: GrammarTopicEntity, val bestPercent: Int?, val attempts: Int)

data class GrammarListState(val courseCode: String = "en", val items: List<TopicItem> = emptyList())

@OptIn(ExperimentalCoroutinesApi::class)
class GrammarListViewModel(
    settings: SettingsStore,
    grammar: GrammarRepository,
    progress: ProgressRepository,
) : ViewModel() {
    val state: StateFlow<GrammarListState> = settings.settings.flatMapLatest { s ->
        combine(grammar.observeTopics(s.courseCode), progress.observeTopicProgress(s.courseCode)) { topics, prog ->
            val byId = prog.associateBy { it.topicId }
            GrammarListState(s.courseCode, topics.map { TopicItem(it, byId[it.id]?.bestPercent, byId[it.id]?.attempts ?: 0) })
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), GrammarListState())
}

/** Список тем граматики поточного курсу (вкладка на екрані «Уроки» та окремий екран з головної). */
@Composable
fun GrammarTopicsList(onOpenTopic: (Long) -> Unit, modifier: Modifier = Modifier) {
    val vm = appViewModel { c, _ -> GrammarListViewModel(c.settings, c.grammar, c.progress) }
    val state by vm.state.collectAsStateWithLifecycle()
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier.fillMaxSize(),
    ) {
        item {
            Text(
                "Правила з прикладами та вправи: вибір правильної форми і побудова речень зі слів.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        items(state.items, key = { it.topic.id }) { item -> TopicRow(item, onClick = { onOpenTopic(item.topic.id) }) }
    }
}

@Composable
private fun TopicRow(item: TopicItem, onClick: () -> Unit) {
    Card(Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.secondaryContainer, modifier = Modifier.size(44.dp)) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
                }
            }
            Spacer(Modifier.size(14.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(item.topic.title, style = MaterialTheme.typography.titleMedium)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    LevelBadge(item.topic.level)
                    if (item.attempts > 0) Text(
                        "  спроб: ${item.attempts}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            val best = item.bestPercent
            when {
                best == null -> {}
                best >= 80 -> Icon(Icons.Filled.CheckCircle, contentDescription = "Пройдено", tint = Success)
                else -> Box(contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(progress = { best / 100f }, modifier = Modifier.size(36.dp))
                    Text("$best", style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

/** Окремий екран зі списком тем (відкривається з головного екрана). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GrammarScreen(onBack: () -> Unit, onOpenTopic: (Long) -> Unit) {
    // Той самий екземпляр ViewModel, що й у GrammarTopicsList (спільний власник — запис навігації).
    val vm = appViewModel { c, _ -> GrammarListViewModel(c.settings, c.grammar, c.progress) }
    val state by vm.state.collectAsStateWithLifecycle()
    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("${flagOf(state.courseCode)} Граматика") },
            navigationIcon = {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад") }
            },
        )
        GrammarTopicsList(onOpenTopic)
    }
}

// ---------------- Тема: правило і приклади ----------------

data class GrammarTopicState(val topic: GrammarTopicDto? = null, val loading: Boolean = true)

class GrammarTopicViewModel(
    handle: SavedStateHandle,
    private val grammar: GrammarRepository,
    private val tts: TtsManager,
) : ViewModel() {
    private val topicId: Long = checkNotNull(handle["topicId"])
    private val _state = MutableStateFlow(GrammarTopicState())
    val state: StateFlow<GrammarTopicState> = _state

    init {
        viewModelScope.launch { _state.value = GrammarTopicState(grammar.topic(topicId), loading = false) }
    }

    fun speak(sentence: String) {
        _state.value.topic?.let { tts.speak(sentence, it.courseCode) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GrammarTopicScreen(onBack: () -> Unit, onStart: (Long) -> Unit) {
    val vm = appViewModel { c, h -> GrammarTopicViewModel(h, c.grammar, c.tts) }
    val state by vm.state.collectAsStateWithLifecycle()

    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(state.topic?.title ?: "Граматика") },
            navigationIcon = {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад") }
            },
        )
        if (state.loading) { LoadingBox(); return@Column }
        val topic = state.topic ?: return@Column

        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                LevelBadge(topic.level)
                Text(
                    "  ${topic.gaps.size + topic.sentences.size} вправ у темі",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                Text(
                    topic.rule,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(16.dp),
                )
            }
            SectionTitle("Приклади")
            topic.examples.forEach { ex ->
                Card(Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(start = 14.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(ex.sentence, style = MaterialTheme.typography.titleMedium)
                            Text(ex.translation, style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        SpeakButton(onClick = { vm.speak(ex.sentence) })
                    }
                }
            }
        }
        Button(
            onClick = { onStart(topic.id) },
            modifier = Modifier.fillMaxWidth().padding(16.dp),
        ) {
            Icon(Icons.Filled.PlayArrow, contentDescription = null)
            Text("  Практикувати: форми і речення")
        }
    }
}
