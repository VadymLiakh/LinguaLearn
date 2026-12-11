package ua.kpi.lingualearn.ui.screens.grammar

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import ua.kpi.lingualearn.data.repository.GrammarRepository
import ua.kpi.lingualearn.shared.GrammarTopicDto
import ua.kpi.lingualearn.speech.TtsManager
import ua.kpi.lingualearn.domain.LearningPath
import ua.kpi.lingualearn.ui.components.GradientCard
import ua.kpi.lingualearn.ui.components.LevelBadge
import ua.kpi.lingualearn.ui.components.LoadingBox
import ua.kpi.lingualearn.ui.components.SectionTitle
import ua.kpi.lingualearn.ui.components.SoftCard
import ua.kpi.lingualearn.ui.components.SpeakButton
import ua.kpi.lingualearn.ui.components.appViewModel
import ua.kpi.lingualearn.ui.theme.Gradients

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
                    "  ${(topic.gaps.size + topic.sentences.size).let { "$it ${LearningPath.pluralUk(it, "вправа", "вправи", "вправ")}" }} у темі",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            GradientCard(Gradients.ocean, Modifier.fillMaxWidth()) {
                Text("💡 Правило", color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.size(6.dp))
                Text(topic.rule, style = MaterialTheme.typography.bodyLarge, color = Color.White)
            }
            SectionTitle("Приклади")
            topic.examples.forEach { ex ->
                SoftCard(Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(start = 14.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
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
