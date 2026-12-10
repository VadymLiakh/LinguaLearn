@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package ua.kpi.lingualearn.ui.screens.onboarding

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Hearing
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ua.kpi.lingualearn.data.prefs.SettingsStore
import ua.kpi.lingualearn.shared.SeedData
import ua.kpi.lingualearn.ui.components.ReminderSettings
import ua.kpi.lingualearn.ui.components.appViewModel
import ua.kpi.lingualearn.ui.components.flagOf
import ua.kpi.lingualearn.ui.theme.Gradients

/** Варіанти щоденної цілі: XP і опис навантаження. */
val GOAL_OPTIONS = listOf(
    20 to "Легко · ~5 хв на день",
    50 to "Звичайно · ~10 хв на день",
    100 to "Серйозно · ~20 хв на день",
    150 to "Інтенсивно · 30+ хв на день",
)

data class OnboardingState(
    val step: Int = 0,
    val courseCode: String = "en",
    val goalXp: Int = 50,
    val reminderEnabled: Boolean = false,
    val reminderHour: Int = 19,
    val reminderMinute: Int = 0,
) {
    val lastStep: Int get() = 3
}

/** Вітальні екрани при першому запуску: мова курсу, щоденна ціль, нагадування, тест рівня. */
class OnboardingViewModel(private val settings: SettingsStore) : ViewModel() {
    private val _state = MutableStateFlow(OnboardingState())
    val state: StateFlow<OnboardingState> = _state

    init {
        viewModelScope.launch {
            val s = settings.current()
            _state.update {
                it.copy(courseCode = s.courseCode, goalXp = s.dailyGoalXp, reminderEnabled = s.reminderEnabled,
                    reminderHour = s.reminderHour, reminderMinute = s.reminderMinute)
            }
        }
    }

    fun next() = _state.update { it.copy(step = (it.step + 1).coerceAtMost(it.lastStep)) }
    fun back() = _state.update { it.copy(step = (it.step - 1).coerceAtLeast(0)) }
    fun selectCourse(code: String) = _state.update { it.copy(courseCode = code) }
    fun selectGoal(xp: Int) = _state.update { it.copy(goalXp = xp) }
    fun setReminder(enabled: Boolean, hour: Int, minute: Int) =
        _state.update { it.copy(reminderEnabled = enabled, reminderHour = hour, reminderMinute = minute) }

    /** Зберігає вибір і закриває вітальні екрани. */
    fun finish(onDone: () -> Unit) = viewModelScope.launch {
        val s = _state.value
        settings.setCourse(s.courseCode)
        settings.setDailyGoal(s.goalXp)
        settings.setReminder(s.reminderEnabled, s.reminderHour, s.reminderMinute)
        settings.setOnboarded(true)
        onDone()
    }
}

@Composable
fun OnboardingScreen(onFinished: (takePlacement: Boolean) -> Unit) {
    val vm = appViewModel { c, _ -> OnboardingViewModel(c.settings) }
    val state by vm.state.collectAsStateWithLifecycle()
    BackHandler(enabled = state.step > 0) { vm.back() }

    Column(Modifier.fillMaxSize().safeDrawingPadding().padding(24.dp)) {
        StepDots(state.step, state.lastStep + 1)
        AnimatedContent(
            targetState = state.step,
            transitionSpec = {
                val dir = if (targetState > initialState) 1 else -1
                (slideInHorizontally { it * dir } + fadeIn()) togetherWith (slideOutHorizontally { -it * dir } + fadeOut())
            },
            modifier = Modifier.weight(1f),
            label = "onboarding",
        ) { step ->
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(top = 24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                when (step) {
                    0 -> WelcomeStep()
                    1 -> CourseStep(state.courseCode, vm::selectCourse)
                    2 -> GoalStep(state, vm::selectGoal, vm::setReminder)
                    else -> LevelStep()
                }
            }
        }
        if (state.step < state.lastStep) {
            Button(onClick = { vm.next() }, modifier = Modifier.fillMaxWidth().height(52.dp)) {
                Text(if (state.step == 0) "Почати" else "Далі")
            }
            if (state.step > 0) TextButton(onClick = { vm.back() }, modifier = Modifier.fillMaxWidth()) { Text("Назад") }
        } else {
            Button(onClick = { vm.finish { onFinished(true) } }, modifier = Modifier.fillMaxWidth().height(52.dp)) {
                Text("Пройти тест рівня")
            }
            OutlinedButton(onClick = { vm.finish { onFinished(false) } }, modifier = Modifier.fillMaxWidth().height(52.dp)) {
                Text("Почати з першого уроку")
            }
        }
    }
}

@Composable
private fun StepDots(step: Int, count: Int) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
        repeat(count) { i ->
            Box(
                Modifier.padding(4.dp)
                    .size(width = if (i == step) 24.dp else 8.dp, height = 8.dp)
                    .background(
                        if (i <= step) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                        CircleShape,
                    ),
            )
        }
    }
}

@Composable
private fun WelcomeStep() {
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Box(
            Modifier.size(120.dp).clip(RoundedCornerShape(40.dp)).background(Gradients.hero),
            contentAlignment = Alignment.Center,
        ) { Text("🌍", fontSize = 60.sp) }
    }
    Text("Вітаємо в LinguaLearn!", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold,
        textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
    Text("Вивчайте англійську, німецьку або іспанську по кілька хвилин на день.",
        style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.onSurfaceVariant)
    Spacer(Modifier.height(8.dp))
    Feature(Icons.Filled.School, "Слова за темами", "Уроки від A1 до B1, картки і 7 типів вправ")
    Feature(Icons.AutoMirrored.Filled.MenuBook, "Граматика і речення", "Правила з прикладами, вибір форми, побудова речень")
    Feature(Icons.Filled.Hearing, "Вимова і аудіювання", "Озвучення слів і перевірка вашої вимови")
    Feature(Icons.Filled.Translate, "Перекладач і словник", "Зберігайте нові слова та повторюйте їх вчасно")
}

@Composable
private fun Feature(icon: ImageVector, title: String, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(28.dp))
        Spacer(Modifier.width(14.dp))
        Column {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun CourseStep(selected: String, onSelect: (String) -> Unit) {
    Text("Яку мову вивчатимете?", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
    Text("Мову можна змінити будь-коли на головному екрані.", color = MaterialTheme.colorScheme.onSurfaceVariant)
    SeedData.courses.forEach { c ->
        val isSelected = c.code == selected
        Card(
            onClick = { onSelect(c.code) },
            colors = CardDefaults.cardColors(
                containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
            ),
            border = if (isSelected) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(flagOf(c.code), style = MaterialTheme.typography.headlineMedium)
                Spacer(Modifier.width(16.dp))
                Column {
                    Text(c.title, style = MaterialTheme.typography.titleMedium)
                    Text(c.description, style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun GoalStep(
    state: OnboardingState,
    onGoal: (Int) -> Unit,
    onReminder: (Boolean, Int, Int) -> Unit,
) {
    Text("Ваша щоденна ціль", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
    Text("Один урок дає 50–120 XP. Регулярність важливіша за обсяг.", color = MaterialTheme.colorScheme.onSurfaceVariant)
    GOAL_OPTIONS.forEach { (xp, label) ->
        val isSelected = xp == state.goalXp
        Card(
            onClick = { onGoal(xp) },
            colors = CardDefaults.cardColors(
                containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
            ),
            border = if (isSelected) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("$xp XP", style = MaterialTheme.typography.titleMedium, modifier = Modifier.width(80.dp))
                Text(label, style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
    Spacer(Modifier.height(4.dp))
    ReminderSettings(state.reminderEnabled, state.reminderHour, state.reminderMinute, onChange = onReminder)
}

@Composable
private fun LevelStep() {
    Text("Визначимо ваш рівень?", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
    Text("Адаптивний тест (5–10 хвилин) перевірить граматику, лексику, розуміння речень і читання та визначить рівень від A1 до B2. Що впевненіше відповідаєте, то складніші питання.",
        style = MaterialTheme.typography.bodyLarge)
    Text("Якщо ви тільки починаєте вивчати мову, сміливо переходьте одразу до першого уроку.",
        style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
}
