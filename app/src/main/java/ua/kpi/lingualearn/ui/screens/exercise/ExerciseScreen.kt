package ua.kpi.lingualearn.ui.screens.exercise

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.intl.Locale
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ua.kpi.lingualearn.domain.Exercise
import ua.kpi.lingualearn.domain.LearningPath
import ua.kpi.lingualearn.speech.rememberSpeechInput
import ua.kpi.lingualearn.ui.components.rememberExitGuard
import ua.kpi.lingualearn.ui.components.EmptyState
import ua.kpi.lingualearn.ui.components.LoadingBox
import ua.kpi.lingualearn.ui.components.ProgressRing
import ua.kpi.lingualearn.ui.components.SoftCard
import ua.kpi.lingualearn.ui.components.SpeakButton
import ua.kpi.lingualearn.ui.components.appViewModel
import ua.kpi.lingualearn.ui.theme.Coral
import ua.kpi.lingualearn.ui.theme.Error
import ua.kpi.lingualearn.ui.theme.ErrorContainer
import ua.kpi.lingualearn.ui.theme.Success
import ua.kpi.lingualearn.ui.theme.SuccessContainer
import ua.kpi.lingualearn.ui.theme.Violet

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExerciseScreen(onClose: () -> Unit) {
    val vm = appViewModel { c, h -> ExerciseViewModel(h, c.courses, c.grammar, c.progress, c.translator, c.settings, c.tts, c.path) }
    val state by vm.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val speechInput = rememberSpeechInput(
        onResult = { vm.onSpeech(it) },
        onUnavailable = {
            Toast.makeText(context, "Розпізнавання мовлення недоступне на цьому пристрої", Toast.LENGTH_LONG).show()
        },
    )

    val started = !state.finished && (state.index > 0 || state.feedback != null)
    val close = rememberExitGuard(active = started, onExit = onClose)

    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(state.title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            navigationIcon = { IconButton(onClick = close) { Icon(Icons.Filled.Close, contentDescription = "Закрити") } },
            actions = {
                if (!state.loading && !state.finished && state.exercises.isNotEmpty()) {
                    Text("${state.index + 1} / ${state.exercises.size}", style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(end = 16.dp))
                }
            },
        )
        when {
            state.loading -> LoadingBox()
            state.empty -> EmptyState(Icons.Filled.Bookmarks, "Немає слів для тренування",
                "Пройдіть перший розділ або збережіть слова в перекладачі — вони з'являться тут для повторення.")
            state.finished -> FinishedView(state, onRepeat = { vm.load() }, onClose = onClose)
            else -> {
                val animatedProgress by animateFloatAsState(state.progress, label = "progress")
                LinearProgressIndicator(
                    progress = { animatedProgress },
                    strokeCap = StrokeCap.Round,
                    gapSize = 0.dp,
                    drawStopIndicator = {},
                    trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).height(12.dp),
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
            WordHero(word.term, word.transcription, onSpeak)
            Options(exercise.options, exercise.correctIndex, state, onSelect)
        }
        is Exercise.ChooseTerm -> {
            Prompt("Як це буде іноземною мовою?")
            WordHero(word.translation, "", null)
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
            WordHero(word.term, word.transcription, onSpeak)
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
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
        border = BorderStroke(2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
        modifier = Modifier.fillMaxWidth().heightIn(min = 76.dp),
    ) {
        FlowRow(
            Modifier.padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            state.built.forEachIndexed { pos, tileIndex ->
                WordTile(exercise.tiles[tileIndex], used = false, enabled = !answered, onClick = { onRemove(pos) })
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
            WordTile(tile, used = used, enabled = !used && !answered, onClick = { onTile(i) })
        }
    }
    Button(
        onClick = onCheck,
        enabled = !answered && state.built.isNotEmpty(),
        modifier = Modifier.fillMaxWidth(),
    ) { Text("Перевірити") }
    if (exercise.byEar && !answered) TextButton(onClick = onSkip) { Text("Не можу слухати зараз") }
}

/** Плитка-слово для складання речення. Використана плитка лишає «тінь» на своєму місці. */
@Composable
private fun WordTile(text: String, used: Boolean, enabled: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = MaterialTheme.shapes.small,
        color = if (used) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(2.dp, if (used) Color.Transparent else MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = if (used) 0.dp else 2.dp,
    ) {
        Text(
            text,
            style = MaterialTheme.typography.bodyLarge,
            color = if (used) Color.Transparent else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
        )
    }
}

@Composable
private fun WordHero(text: String, transcription: String, onSpeak: (() -> Unit)?) {
    Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(horizontal = 18.dp, vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(text, style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
                if (transcription.isNotBlank()) Text(transcription, style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f))
            }
            if (onSpeak != null) FilledIconButton(onClick = onSpeak) {
                Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Озвучити")
            }
        }
    }
}

@Composable
private fun Prompt(text: String) {
    Text(text.uppercase(), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
}

@Composable
private fun Options(options: List<String>, correctIndex: Int, state: ExerciseUiState, onSelect: (Int) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        options.forEachIndexed { i, option ->
            val answered = state.feedback != null
            val (border, bg, fg) = when {
                answered && i == correctIndex -> Triple(Success, SuccessContainer, Success)
                answered && i == state.selected -> Triple(Error, ErrorContainer, Error)
                else -> Triple(MaterialTheme.colorScheme.outlineVariant, MaterialTheme.colorScheme.surfaceContainerLowest,
                    MaterialTheme.colorScheme.onSurface)
            }
            Surface(
                onClick = { onSelect(i) },
                shape = MaterialTheme.shapes.medium,
                color = bg,
                border = BorderStroke(2.dp, border),
                modifier = Modifier.fillMaxWidth().heightIn(min = 58.dp),
            ) {
                Row(Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(30.dp).clip(RoundedCornerShape(10.dp)).background(border.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center,
                    ) { Text("${'A' + i}", style = MaterialTheme.typography.labelLarge, color = fg) }
                    Spacer(Modifier.size(12.dp))
                    Text(option, style = MaterialTheme.typography.bodyLarge, color = fg, modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun FeedbackPanel(fb: Feedback, isLast: Boolean, onNext: () -> Unit) {
    val main = if (fb.correct) Success else Error
    Surface(
        color = if (fb.correct) SuccessContainer else ErrorContainer,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(if (fb.correct) "🎉" else "💡", style = MaterialTheme.typography.headlineMedium)
                Spacer(Modifier.size(10.dp))
                Text(
                    if (fb.correct) praise(fb.correctAnswer) else "Не зовсім",
                    style = MaterialTheme.typography.titleLarge,
                    color = main,
                )
            }
            if (!fb.correct) Text("Правильна відповідь: ${fb.correctAnswer}", color = Color(0xFF2B2B2B),
                style = MaterialTheme.typography.bodyLarge)
            fb.note?.let { Text(it, color = Color(0xFF555555)) }
            Button(
                onClick = onNext,
                colors = ButtonDefaults.buttonColors(containerColor = main, contentColor = Color.White),
                modifier = Modifier.fillMaxWidth().height(52.dp),
            ) { Text(if (isLast) "Завершити" else "Далі", style = MaterialTheme.typography.titleMedium) }
        }
    }
}

private val praises = listOf("Правильно!", "Чудово!", "Так тримати!", "Відмінно!", "Супер!")
private fun praise(seed: String) = praises[seed.hashCode().mod(praises.size)]

@Composable
private fun FinishedView(state: ExerciseUiState, onRepeat: () -> Unit, onClose: () -> Unit) {
    val percent = if (state.answeredTotal == 0) 0 else state.correctCount * 100 / state.answeredTotal
    val (emoji, title, color) = when {
        percent >= 90 -> Triple("🏆", "Чудово!", Success)
        percent >= 60 -> Triple("💪", "Добра робота!", Violet)
        else -> Triple("📖", "Варто повторити", Coral)
    }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(18.dp, Alignment.CenterVertically),
    ) {
        Text(emoji, style = MaterialTheme.typography.displaySmall)
        Text(
            when (state.examPassed) {
                true -> "Залік складено!"
                false -> "Залік не складено"
                null -> title
            },
            style = MaterialTheme.typography.headlineMedium,
        )
        state.examPassed?.let { passed ->
            Text(
                if (passed) "Попередні розділи зараховано, новий розділ відкрито."
                else "Потрібно щонайменше ${LearningPath.PASS_PERCENT}%. Повторіть попередні розділи або спробуйте ще раз.",
                textAlign = TextAlign.Center,
                color = if (passed) Success else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        ProgressRing(percent / 100f, size = 150.dp, stroke = 14.dp, color = color) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("$percent%", style = MaterialTheme.typography.headlineLarge, color = color)
                Text("точність", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ResultChip("✅", "${state.correctCount} з ${state.answeredTotal}", "правильно", Modifier.weight(1f))
            ResultChip("⚡", "+${state.xpEarned}", "XP", Modifier.weight(1f))
        }
        Button(onClick = onRepeat, modifier = Modifier.fillMaxWidth().height(52.dp)) { Text("Пройти ще раз") }
        OutlinedButton(onClick = onClose, modifier = Modifier.fillMaxWidth().height(52.dp)) { Text("Готово") }
    }
}

@Composable
private fun ResultChip(emoji: String, value: String, label: String, modifier: Modifier) {
    SoftCard(modifier) {
        Column(Modifier.fillMaxWidth().padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(emoji, style = MaterialTheme.typography.titleLarge)
            Text(value, style = MaterialTheme.typography.titleLarge)
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
