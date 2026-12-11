package ua.kpi.lingualearn.ui.screens.lesson

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import ua.kpi.lingualearn.data.local.LessonEntity
import ua.kpi.lingualearn.data.local.WordEntity
import ua.kpi.lingualearn.data.repository.CourseRepository
import ua.kpi.lingualearn.speech.TtsManager
import ua.kpi.lingualearn.domain.LearningPath
import ua.kpi.lingualearn.ui.components.LevelBadge
import ua.kpi.lingualearn.ui.components.LoadingBox
import ua.kpi.lingualearn.ui.components.SpeakButton
import ua.kpi.lingualearn.ui.components.appViewModel

data class LessonDetailState(val lesson: LessonEntity? = null, val words: List<WordEntity> = emptyList(), val loading: Boolean = true)

class LessonDetailViewModel(
    handle: SavedStateHandle,
    private val courses: CourseRepository,
    private val tts: TtsManager,
) : ViewModel() {
    private val lessonId: Long = checkNotNull(handle["lessonId"])
    private val _state = MutableStateFlow(LessonDetailState())
    val state: StateFlow<LessonDetailState> = _state

    init {
        viewModelScope.launch {
            _state.value = LessonDetailState(courses.lesson(lessonId), courses.words(lessonId), loading = false)
        }
    }

    fun speak(word: WordEntity) {
        _state.value.lesson?.let { tts.speak(word.term, it.courseCode) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LessonDetailScreen(onBack: () -> Unit, onStart: (Long) -> Unit) {
    val vm = appViewModel { c, h -> LessonDetailViewModel(h, c.courses, c.tts) }
    val state by vm.state.collectAsStateWithLifecycle()
    var cardsMode by rememberSaveable { mutableStateOf(true) }

    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(state.lesson?.let { "Розділ ${it.orderIndex}. ${it.title}" } ?: "Слова") },
            navigationIcon = {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад") }
            },
        )
        if (state.loading) { LoadingBox(); return@Column }
        val lesson = state.lesson ?: return@Column

        Row(Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            LevelBadge(lesson.level)
            Text("  ${state.words.size} ${LearningPath.pluralUk(state.words.size, "слово", "слова", "слів")}", style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        // Спершу вивчити слова на картках або в списку, потім — вправи.
        Row(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = cardsMode, onClick = { cardsMode = true }, label = { Text("Картки") },
                leadingIcon = { Icon(Icons.Filled.Style, contentDescription = null) })
            FilterChip(selected = !cardsMode, onClick = { cardsMode = false }, label = { Text("Список") },
                leadingIcon = { Icon(Icons.Filled.ViewAgenda, contentDescription = null) })
        }

        Box(Modifier.weight(1f)) {
            if (cardsMode) FlashCards(state.words, onSpeak = { vm.speak(it) })
            else LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(state.words, key = { it.id }) { w -> WordRow(w, onSpeak = { vm.speak(w) }) }
            }
        }
        Button(
            onClick = { onStart(lesson.id) },
            modifier = Modifier.fillMaxWidth().padding(16.dp).height(52.dp),
        ) {
            Icon(Icons.Filled.PlayArrow, contentDescription = null)
            Text("Почати вправи")
        }
    }
}

@Composable
private fun WordRow(w: WordEntity, onSpeak: () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Row(Modifier.padding(start = 14.dp, top = 10.dp, bottom = 10.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(w.term, style = MaterialTheme.typography.titleMedium)
                    if (w.transcription.isNotBlank()) Text("  ${w.transcription}", style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(w.translation, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.primary)
                if (w.example.isNotBlank()) Text(w.example, style = MaterialTheme.typography.bodyMedium, fontStyle = FontStyle.Italic,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            SpeakButton(onSpeak)
        }
    }
}

/** Картки, які перевертаються натисканням: спереду іноземне слово, ззаду переклад. */
@Composable
private fun FlashCards(words: List<WordEntity>, onSpeak: (WordEntity) -> Unit) {
    val pager = rememberPagerState { words.size }
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        HorizontalPager(state = pager, contentPadding = PaddingValues(horizontal = 32.dp), pageSpacing = 16.dp,
            modifier = Modifier.weight(1f)) { page ->
            val word = words[page]
            var flipped by remember(page) { mutableStateOf(false) }
            val rotation by animateFloatAsState(if (flipped) 180f else 0f, tween(400), label = "flip")
            ElevatedCard(
                modifier = Modifier.fillMaxSize().padding(vertical = 24.dp)
                    .graphicsLayer { rotationY = rotation; cameraDistance = 12 * density }
                    .clickable { flipped = !flipped },
                colors = CardDefaults.elevatedCardColors(
                    containerColor = if (rotation > 90f) MaterialTheme.colorScheme.secondaryContainer
                    else MaterialTheme.colorScheme.primaryContainer,
                ),
            ) {
                Column(
                    Modifier.fillMaxSize().padding(24.dp).graphicsLayer { rotationY = if (rotation > 90f) 180f else 0f },
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    if (rotation <= 90f) {
                        Text(word.term, style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
                        if (word.transcription.isNotBlank()) Text(word.transcription, style = MaterialTheme.typography.bodyLarge)
                        SpeakButton({ onSpeak(word) })
                        Text("Натисніть, щоб перевернути", style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        Text(word.translation, style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
                        if (word.example.isNotBlank()) Text(word.example, fontStyle = FontStyle.Italic, textAlign = TextAlign.Center,
                            modifier = Modifier.padding(top = 12.dp))
                    }
                }
            }
        }
        val scope = rememberCoroutineScope()
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { scope.launch { pager.animateScrollToPage(pager.currentPage - 1) } },
                enabled = pager.currentPage > 0) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Попереднє слово")
            }
            Text("${pager.currentPage + 1} / ${words.size}", style = MaterialTheme.typography.titleMedium)
            IconButton(onClick = { scope.launch { pager.animateScrollToPage(pager.currentPage + 1) } },
                enabled = pager.currentPage < words.lastIndex) {
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Наступне слово")
            }
        }
    }
}
