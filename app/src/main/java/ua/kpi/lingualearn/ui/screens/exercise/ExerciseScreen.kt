package ua.kpi.lingualearn.ui.screens.exercise

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.intl.Locale
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import android.widget.Toast
import androidx.compose.ui.platform.LocalContext
import ua.kpi.lingualearn.domain.Exercise
import ua.kpi.lingualearn.speech.rememberSpeechInput
import ua.kpi.lingualearn.ui.components.EmptyState
import ua.kpi.lingualearn.ui.components.LoadingBox
import ua.kpi.lingualearn.ui.components.SpeakButton
import ua.kpi.lingualearn.ui.components.appViewModel
import ua.kpi.lingualearn.ui.theme.Error
import ua.kpi.lingualearn.ui.theme.ErrorContainer
import ua.kpi.lingualearn.ui.theme.Success
import ua.kpi.lingualearn.ui.theme.SuccessContainer

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExerciseScreen(onClose: () -> Unit) {
    val vm = appViewModel { c, h -> ExerciseViewModel(h, c.courses, c.grammar, c.progress, c.translator, c.settings, c.tts) }
    val state by vm.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val speechInput = rememberSpeechInput(
        onResult = { vm.onSpeech(it) },
        onUnavailable = {
            Toast.makeText(context, "Розпізнавання мовлення недоступне на цьому пристрої", Toast.LENGTH_LONG).show()
        },
    )

    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(state.title) },
            navigationIcon = { IconButton(onClick = onClose) { Icon(Icons.Filled.Close, contentDescription = "Закрити") } },
        )
        when {
            state.loading -> LoadingBox()
            state.empty -> EmptyState(Icons.Filled.Bookmarks, "Немає слів для тренування",
                "Збережіть слова в перекладачі — вони з'являться тут для повторення.")
            state.finished -> FinishedView(state, onRepeat = { vm.load() }, onClose = onClose)
            else -> {
                LinearProgressIndicator(
                    progress = { state.progress },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).height(8.dp),
                )
                val exercise = state.current ?: return@Column
                Column(
                    Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    ExerciseBody(
                        exercise = exercise,
                        state = state,
                        onSelect = { vm.select(it) },
                        onTyped = { vm.onTyped(it) },
                        onSubmit = { vm.submitTyped() },
                        onSpeak = { vm.speakCurrent() },
                        onMic = { speechInput(exercise.lang) },
                        onSkip = { vm.skip() },
                        onTile = { vm.tapTile(it) },
                        onRemove = { vm.removeBuilt(it) },
                        onCheckSentence = { vm.checkSentence() },
                    )
                }
                AnimatedVisibility(visible = state.feedback != null, enter = slideInVertically { it }) {
                    state.feedback?.let { fb ->
                        FeedbackPanel(fb, isLast = state.index == state.exercises.lastIndex, onNext = { vm.next() })
                    }
                }
            }
        }
    }
}

@Composable
private fun ExerciseBody(
    exercise: Exercise,
    state: ExerciseUiState,
    onSelect: (Int) -> Unit,
    onTyped: (String) -> Unit,
    onSubmit: () -> Unit,
    onSpeak: () -> Unit,
    onMic: () -> Unit,
    onSkip: () -> Unit,
    onTile: (Int) -> Unit,
    onRemove: (Int) -> Unit,
    onCheckSentence: () -> Unit,
) {
    when (exercise) {
        is Exercise.BuildSentence -> SentenceBuilderBody(exercise, state, onSpeak, onTile, onRemove, onCheckSentence, onSkip)
        is Exercise.FillGap -> {
            Prompt("Оберіть правильну форму")
            Text(
                if (state.feedback == null) exercise.sentence else exercise.fullSentence,
                style = MaterialTheme.typography.headlineSmall,
            )
            Text(exercise.translation, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Options(exercise.options, exercise.correctIndex, state, onSelect)
            if (state.feedback != null) TextButton(onClick = onSpeak) { Text("Прослухати речення") }
        }
        is Exercise.WordExercise -> WordExerciseBody(exercise, state, onSelect, onTyped, onSubmit, onSpeak, onMic, onSkip)
    }
}

@Composable
private fun WordExerciseBody(
    exercise: Exercise.WordExercise,
    state: ExerciseUiState,
    onSelect: (Int) -> Unit,
    onTyped: (String) -> Unit,
    onSubmit: () -> Unit,
    onSpeak: () -> Unit,
    onMic: () -> Unit,
    onSkip: () -> Unit,
) {
    val word = exercise.word
    when (exercise) {
        is Exercise.ChooseTranslation -> {
            Prompt("Оберіть правильний переклад")
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(word.term, style = MaterialTheme.typography.headlineMedium)
                SpeakButton(onSpeak)
            }
            Options(exercise.options, exercise.correctIndex, state, onSelect)
        }
        is Exercise.ChooseTerm -> {
            Prompt("Як це буде іноземною мовою?")
            Text(word.translation, style = MaterialTheme.typography.headlineMedium)
            Options(exercise.options, exercise.correctIndex, state, onSelect)
        }
        is Exercise.Listening -> {
            Prompt("Прослухайте і оберіть почуте слово")
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                FilledIconButton(onClick = onSpeak, modifier = Modifier.size(88.dp)) {
                    Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Прослухати", modifier = Modifier.size(44.dp))
                }
            }
            Options(exercise.options, exercise.correctIndex, state, onSelect)
            if (state.feedback == null) {
                TextButton(onClick = onSkip, modifier = Modifier.fillMaxWidth()) { Text("Не можу слухати зараз") }
            }
        }
        is Exercise.TypeTranslation -> {
            Prompt("Напишіть переклад українською")
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(word.term, style = MaterialTheme.typography.headlineMedium)
                SpeakButton(onSpeak)
            }
            OutlinedTextField(
                value = state.typed,
                onValueChange = onTyped,
                label = { Text("Ваша відповідь") },
                singleLine = true,
                enabled = state.feedback == null,
                // Відповідь вводиться українською: підказуємо клавіатурі потрібну розкладку.
                keyboardOptions = KeyboardOptions(
                    imeAction = ImeAction.Done,
                    hintLocales = LocaleList(Locale("uk")),
                ),
                keyboardActions = KeyboardActions(onDone = { onSubmit() }),
                modifier = Modifier.fillMaxWidth(),
            )
            Button(onClick = onSubmit, enabled = state.feedback == null && state.typed.isNotBlank(),
                modifier = Modifier.fillMaxWidth()) { Text("Перевірити") }
        }
        is Exercise.Speaking -> {
            Prompt("Вимовте слово вголос")
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(word.term, style = MaterialTheme.typography.headlineMedium)
                    SpeakButton(onSpeak)
                }
                if (word.transcription.isNotBlank()) Text(word.transcription, style = MaterialTheme.typography.bodyLarge)
                Text(word.translation, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(24.dp))
                FilledIconButton(onClick = onMic, enabled = state.feedback == null, modifier = Modifier.size(96.dp)) {
                    Icon(Icons.Filled.Mic, contentDescription = "Говорити", modifier = Modifier.size(48.dp))
                }
                Text("Натисніть і говоріть", style = MaterialTheme.typography.bodyMedium)
                if (state.feedback == null) TextButton(onClick = onSkip) { Text("Не можу говорити зараз") }
            }
        }
    }
}

/**
 * Вправа «Склади речення»: зверху — речення, що складається, знизу — плитки зі словами.
 * Натискання на плитку додає слово в речення, натискання на слово в реченні повертає його назад.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SentenceBuilderBody(
    exercise: Exercise.BuildSentence,
    state: ExerciseUiState,
    onSpeak: () -> Unit,
    onTile: (Int) -> Unit,
    onRemove: (Int) -> Unit,
    onCheck: () -> Unit,
    onSkip: () -> Unit,
) {
    val answered = state.feedback != null
    if (exercise.byEar) {
        Prompt("Прослухайте і складіть речення")
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            FilledIconButton(onClick = onSpeak, modifier = Modifier.size(72.dp)) {
                Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Прослухати речення", modifier = Modifier.size(36.dp))
            }
        }
    } else {
        Prompt("Складіть речення")
        Text(exercise.translation, style = MaterialTheme.typography.headlineSmall)
    }
    exercise.hint?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }

    // Рядок відповіді.
    Surface(
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth().heightIn(min = 72.dp),
    ) {
        FlowRow(
            Modifier.padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            state.built.forEachIndexed { pos, tileIndex ->
                AssistChip(onClick = { onRemove(pos) }, enabled = !answered, label = { Text(exercise.tiles[tileIndex]) })
            }
        }
    }
    HorizontalDivider()
    // Доступні плитки.
    FlowRow(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        exercise.tiles.forEachIndexed { i, tile ->
            val used = i in state.built
            OutlinedButton(onClick = { onTile(i) }, enabled = !used && !answered) {
                Text(if (used) " ".repeat(tile.length) else tile, style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
    Button(
        onClick = onCheck,
        enabled = !answered && state.built.isNotEmpty(),
        modifier = Modifier.fillMaxWidth(),
    ) { Text("Перевірити") }
    if (exercise.byEar && !answered) TextButton(onClick = onSkip) { Text("Не можу слухати зараз") }
}

@Composable
private fun Prompt(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun Options(options: List<String>, correctIndex: Int, state: ExerciseUiState, onSelect: (Int) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        options.forEachIndexed { i, option ->
            val answered = state.feedback != null
            val colors = when {
                answered && i == correctIndex -> ButtonDefaults.outlinedButtonColors(containerColor = SuccessContainer, contentColor = Success)
                answered && i == state.selected -> ButtonDefaults.outlinedButtonColors(containerColor = ErrorContainer, contentColor = Error)
                else -> ButtonDefaults.outlinedButtonColors()
            }
            OutlinedButton(
                onClick = { onSelect(i) },
                enabled = true,
                colors = colors,
                modifier = Modifier.fillMaxWidth().height(54.dp),
            ) { Text(option, style = MaterialTheme.typography.bodyLarge) }
        }
    }
}

@Composable
private fun FeedbackPanel(fb: Feedback, isLast: Boolean, onNext: () -> Unit) {
    Surface(color = if (fb.correct) SuccessContainer else ErrorContainer, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                if (fb.correct) "Правильно!" else "Неправильно",
                style = MaterialTheme.typography.titleLarge,
                color = if (fb.correct) Success else Error,
            )
            if (!fb.correct) Text("Правильна відповідь: ${fb.correctAnswer}", color = Color.Black)
            fb.note?.let { Text(it, color = Color.DarkGray) }
            Button(
                onClick = onNext,
                colors = ButtonDefaults.buttonColors(containerColor = if (fb.correct) Success else Error),
                modifier = Modifier.fillMaxWidth(),
            ) { Text(if (isLast) "Завершити" else "Далі") }
        }
    }
}

@Composable
private fun FinishedView(state: ExerciseUiState, onRepeat: () -> Unit, onClose: () -> Unit) {
    val percent = if (state.answeredTotal == 0) 0 else state.correctCount * 100 / state.answeredTotal
    Column(
        Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
    ) {
        Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = Color(0xFFFFB300), modifier = Modifier.size(80.dp))
        Text(
            when {
                percent >= 90 -> "Чудово!"
                percent >= 60 -> "Добра робота!"
                else -> "Варто повторити"
            },
            style = MaterialTheme.typography.headlineMedium,
        )
        Box(contentAlignment = Alignment.Center) {
            CircularProgressIndicator(progress = { percent / 100f }, modifier = Modifier.size(120.dp), strokeWidth = 10.dp)
            Text("$percent%", style = MaterialTheme.typography.headlineMedium)
        }
        Text("Правильних відповідей: ${state.correctCount} з ${state.answeredTotal}", textAlign = TextAlign.Center)
        Text("+${state.xpEarned} XP", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.secondary)
        Button(onClick = onRepeat, modifier = Modifier.fillMaxWidth()) { Text("Пройти ще раз") }
        OutlinedButton(onClick = onClose, modifier = Modifier.fillMaxWidth()) { Text("Готово") }
    }
}
