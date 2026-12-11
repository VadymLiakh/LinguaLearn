package ua.kpi.lingualearn.ui.screens.translator

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ua.kpi.lingualearn.data.repository.DictionaryInfo
import ua.kpi.lingualearn.data.repository.TranslatorRepository
import ua.kpi.lingualearn.shared.KeyboardLayout
import ua.kpi.lingualearn.speech.TtsManager
import ua.kpi.lingualearn.speech.rememberSpeechInput
import ua.kpi.lingualearn.ui.components.SpeakButton
import ua.kpi.lingualearn.ui.components.appViewModel
import ua.kpi.lingualearn.ui.components.flagOf
import ua.kpi.lingualearn.ui.components.languageName

val SUPPORTED_LANGUAGES = listOf("uk", "en", "de", "es")

/** Обмеження сервісу перекладу MyMemory на один запит. */
const val MAX_INPUT = 500

data class TranslatorState(
    val from: String = "en",
    val to: String = "uk",
    val input: String = "",
    val result: String? = null,
    val loading: Boolean = false,
    val error: String? = null,
    val dictionary: DictionaryInfo? = null,
    val saved: Boolean = false,
)

class TranslatorViewModel(
    private val repo: TranslatorRepository,
    private val tts: TtsManager,
) : ViewModel() {
    private val _state = MutableStateFlow(TranslatorState())
    val state: StateFlow<TranslatorState> = _state
    private var job: Job? = null

    // Український текст, набраний з англійською розкладкою («ghbdsn»), одразу показуємо як «привіт».
    fun setInput(text: String) = _state.update {
        it.copy(input = KeyboardLayout.liveFix(text.take(MAX_INPUT), it.from == "uk"), error = null)
    }
    fun setFrom(code: String) = _state.update { if (code == it.to) it.copy(from = code, to = it.from) else it.copy(from = code) }
    fun setTo(code: String) = _state.update { if (code == it.from) it.copy(to = code, from = it.to) else it.copy(to = code) }
    fun clear() = _state.update { it.copy(input = "", result = null, dictionary = null, error = null, saved = false) }

    fun swap() = _state.update {
        it.copy(from = it.to, to = it.from, input = it.result ?: it.input, result = null, dictionary = null, saved = false)
    }

    fun translate() {
        val s = _state.value
        if (s.input.isBlank()) return
        job?.cancel()
        job = viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null, result = null, dictionary = null, saved = false) }
            val result = repo.translate(s.input, s.from, s.to)
            // Словникова стаття — для англійського слова (з поля вводу або з результату).
            val englishWord = when {
                s.from == "en" -> s.input
                s.to == "en" -> result.getOrNull()
                else -> null
            }
            val dict = englishWord?.let { repo.lookup(it).getOrNull() }
            _state.update {
                it.copy(
                    loading = false,
                    result = result.getOrNull(),
                    error = result.exceptionOrNull()?.message,
                    dictionary = dict,
                )
            }
        }
    }

    fun speakInput() = _state.value.let { tts.speak(it.input, it.from) }
    fun speakResult() = _state.value.let { s -> s.result?.let { tts.speak(it, s.to) } }

    fun save() = viewModelScope.launch {
        val s = _state.value
        val result = s.result ?: return@launch
        val phonetic = s.dictionary?.phonetic.orEmpty()
        repo.save(s.input, result, s.from, s.to, phonetic)
        _state.update { it.copy(saved = true) }
    }

    fun onSpeech(hypotheses: List<String>) {
        hypotheses.firstOrNull()?.let { setInput(it); translate() }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TranslatorScreen() {
    val vm = appViewModel { c, _ -> TranslatorViewModel(c.translator, c.tts) }
    val state by vm.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val speechInput = rememberSpeechInput(
        onResult = { vm.onSpeech(it) },
        onUnavailable = { Toast.makeText(context, "Голосовий ввід недоступний", Toast.LENGTH_SHORT).show() },
    )

    Column(Modifier.fillMaxSize()) {
        TopAppBar(title = { Text("Перекладач") })
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                LanguagePicker(state.from, { vm.setFrom(it) }, Modifier.weight(1f))
                IconButton(onClick = { vm.swap() }) { Icon(Icons.Filled.SwapHoriz, contentDescription = "Поміняти мови") }
                LanguagePicker(state.to, { vm.setTo(it) }, Modifier.weight(1f))
            }
            OutlinedTextField(
                value = state.input,
                onValueChange = { vm.setInput(it) },
                label = { Text("Текст (${languageName(state.from)})") },
                modifier = Modifier.fillMaxWidth().heightIn(min = 120.dp),
                trailingIcon = {
                    if (state.input.isNotEmpty()) IconButton(onClick = { vm.clear() }) { Icon(Icons.Filled.Clear, contentDescription = "Очистити") }
                },
                supportingText = if (state.input.length > MAX_INPUT - 100) {
                    { Text("${state.input.length} / $MAX_INPUT") }
                } else null,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { speechInput(state.from) }) { Icon(Icons.Filled.Mic, contentDescription = "Голосовий ввід") }
                SpeakButton({ vm.speakInput() })
                Button(onClick = { vm.translate() }, enabled = state.input.isNotBlank() && !state.loading, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Filled.Translate, contentDescription = null)
                    Text("  Перекласти")
                }
            }

            if (state.loading) CircularProgressIndicator(Modifier.align(Alignment.CenterHorizontally))
            state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }

            state.result?.let { result ->
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                    Column(Modifier.padding(16.dp)) {
                        Text(languageName(state.to), style = MaterialTheme.typography.labelLarge)
                        Text(result, style = MaterialTheme.typography.titleLarge)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            SpeakButton({ vm.speakResult() })
                            TextButton(onClick = { vm.save() }, enabled = !state.saved) {
                                Icon(Icons.Filled.BookmarkAdd, contentDescription = null)
                                Text(if (state.saved) " Збережено" else " У словник")
                            }
                        }
                    }
                }
            }

            state.dictionary?.let { d ->
                Card {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Словник: ${d.word} ${d.phonetic}", style = MaterialTheme.typography.titleMedium)
                        d.meanings.forEach { (pos, def) ->
                            Text("• $pos — $def", style = MaterialTheme.typography.bodyMedium)
                        }
                        d.example?.let { Text("Приклад: $it", fontStyle = FontStyle.Italic, style = MaterialTheme.typography.bodyMedium) }
                    }
                }
            }
            Text(
                "Переклад: MyMemory API · Словник: Free Dictionary API · Озвучення і розпізнавання: Android Speech",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LanguagePicker(selected: String, onSelect: (String) -> Unit, modifier: Modifier = Modifier) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }, modifier = modifier) {
        OutlinedTextField(
            value = "${flagOf(selected)} ${selected.uppercase()}",
            onValueChange = {},
            readOnly = true,
            singleLine = true,
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
            modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth(),
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            SUPPORTED_LANGUAGES.forEach { code ->
                DropdownMenuItem(
                    text = { Text("${flagOf(code)} ${languageName(code)}") },
                    onClick = { onSelect(code); expanded = false },
                )
            }
        }
    }
}
