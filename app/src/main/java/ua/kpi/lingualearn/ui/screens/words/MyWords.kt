package ua.kpi.lingualearn.ui.screens.words

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import ua.kpi.lingualearn.data.local.SavedWordEntity
import ua.kpi.lingualearn.data.repository.TranslatorRepository
import ua.kpi.lingualearn.speech.TtsManager
import ua.kpi.lingualearn.ui.components.EmptyState
import ua.kpi.lingualearn.ui.components.SpeakButton
import ua.kpi.lingualearn.ui.components.appViewModel
import ua.kpi.lingualearn.ui.components.flagOf

class MyWordsViewModel(private val repo: TranslatorRepository, private val tts: TtsManager) : ViewModel() {
    val words: StateFlow<List<SavedWordEntity>> =
        repo.observeSaved().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun delete(w: SavedWordEntity) = viewModelScope.launch { repo.delete(w) }
    fun speak(w: SavedWordEntity) = tts.speak(w.term, w.sourceLang)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyWordsScreen(onReview: () -> Unit) {
    val vm = appViewModel { c, _ -> MyWordsViewModel(c.translator, c.tts) }
    val words by vm.words.collectAsStateWithLifecycle()
    var toDelete by remember { mutableStateOf<SavedWordEntity?>(null) }

    Scaffold(
        topBar = { TopAppBar(title = { Text("Мій словник (${words.size})") }) },
        floatingActionButton = {
            if (words.isNotEmpty()) ExtendedFloatingActionButton(
                onClick = onReview,
                icon = { Icon(Icons.Filled.Replay, contentDescription = null) },
                text = { Text("Повторити") },
            )
        },
    ) { padding ->
        if (words.isEmpty()) {
            EmptyState(Icons.Filled.Bookmarks, "Словник порожній",
                "Тут слова, збережені з перекладача: перекладіть слово і натисніть «У словник». " +
                    "«Повторення» на головній уже зараз бере ще й слова з пройдених розділів.", Modifier.padding(padding))
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxSize().padding(padding),
            ) {
                item {
                    Text(
                        "Слова, збережені з перекладача. «Повторити» бере їх разом зі словами з пройдених розділів.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                items(words, key = { it.id }) { w ->
                    Card(Modifier.fillMaxWidth()) {
                        Row(Modifier.padding(start = 14.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("${flagOf(w.sourceLang)} ${w.term}  ${w.transcription}", style = MaterialTheme.typography.titleMedium)
                                Text("${flagOf(w.targetLang)} ${w.translation}", color = MaterialTheme.colorScheme.primary)
                                Text("Запам'ятовування: ${w.box} з 5", style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            SpeakButton({ vm.speak(w) })
                            IconButton(onClick = { toDelete = w }) { Icon(Icons.Filled.Delete, contentDescription = "Видалити") }
                        }
                    }
                }
            }
        }
    }

    toDelete?.let { w ->
        AlertDialog(
            onDismissRequest = { toDelete = null },
            title = { Text("Видалити слово?") },
            text = { Text("«${w.term}» буде видалено з вашого словника.") },
            confirmButton = { TextButton(onClick = { vm.delete(w); toDelete = null }) { Text("Видалити") } },
            dismissButton = { TextButton(onClick = { toDelete = null }) { Text("Скасувати") } },
        )
    }
}
