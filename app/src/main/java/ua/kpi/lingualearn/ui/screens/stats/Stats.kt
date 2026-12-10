package ua.kpi.lingualearn.ui.screens.stats

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Spacer
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Spellcheck
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.ui.graphics.vector.ImageVector
import kotlinx.coroutines.flow.map
import ua.kpi.lingualearn.data.repository.TranslatorRepository
import ua.kpi.lingualearn.domain.Achievement
import ua.kpi.lingualearn.domain.AchievementIcon
import ua.kpi.lingualearn.domain.AchievementInput
import ua.kpi.lingualearn.domain.Achievements
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import ua.kpi.lingualearn.data.prefs.SettingsStore
import ua.kpi.lingualearn.data.repository.ProgressRepository
import ua.kpi.lingualearn.shared.DayStatDto
import ua.kpi.lingualearn.shared.StatsDto
import ua.kpi.lingualearn.ui.components.StatCard
import ua.kpi.lingualearn.ui.components.appViewModel
import ua.kpi.lingualearn.ui.theme.Amber
import ua.kpi.lingualearn.ui.theme.Indigo
import ua.kpi.lingualearn.ui.theme.Success
import ua.kpi.lingualearn.ui.theme.Teal

data class StatsState(
    val stats: StatsDto = StatsDto(0, 0, 0.0, 0, 0, emptyList()),
    val learnedWords: Int = 0,
    val unsynced: Int = 0,
    val loggedIn: Boolean = false,
    val achievements: List<Achievement> = Achievements.compute(AchievementInput()),
)

class StatsViewModel(
    private val progress: ProgressRepository,
    private val settings: SettingsStore,
    translator: TranslatorRepository,
) : ViewModel() {
    val syncMessage = MutableStateFlow<String?>(null)

    private val base = combine(
        progress.observeStats(), progress.observeLearnedWords(), progress.observeUnsynced(), settings.settings,
    ) { stats, learned, unsynced, s ->
        StatsState(stats, learned, unsynced, s.session != null)
    }

    val state: StateFlow<StatsState> = combine(
        base, progress.observeCompletion(), translator.observeSaved().map { it.size },
    ) { st, (lessons, grammar, perfect), saved ->
        st.copy(
            achievements = Achievements.compute(
                AchievementInput(
                    sessions = st.stats.totalExercises,
                    totalXp = st.stats.totalXp,
                    bestStreak = st.stats.bestStreak,
                    learnedWords = st.learnedWords,
                    lessonsCompleted = lessons,
                    grammarCompleted = grammar,
                    perfectSessions = perfect,
                    savedWords = saved,
                ),
            ),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), StatsState())

    fun sync() = viewModelScope.launch {
        syncMessage.value = "Синхронізація…"
        val r = progress.sync(settings.current().courseCode)
        syncMessage.value = r.fold(
            { "Надіслано: ${it.sent}, на сервері: ${it.received}" },
            { it.message ?: "Помилка синхронізації" },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatsScreen(onProfile: () -> Unit) {
    val vm = appViewModel { c, _ -> StatsViewModel(c.progress, c.settings, c.translator) }
    val state by vm.state.collectAsStateWithLifecycle()
    val message by vm.syncMessage.collectAsStateWithLifecycle()
    val s = state.stats

    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("Мій прогрес") },
            actions = { IconButton(onClick = onProfile) { Icon(Icons.Filled.AccountCircle, contentDescription = "Профіль") } },
        )
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatCard("всього XP", s.totalXp.toString(), Icons.Filled.EmojiEvents, Amber, Modifier.weight(1f))
                StatCard("днів поспіль", s.currentStreak.toString(), Icons.Filled.LocalFireDepartment, Color(0xFFE64A19), Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatCard("точність", "${(s.accuracy * 100).toInt()}%", Icons.Filled.TaskAlt, Success, Modifier.weight(1f))
                StatCard("вивчено слів", state.learnedWords.toString(), Icons.Filled.School, Indigo, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatCard("вправ пройдено", s.totalExercises.toString(), Icons.Filled.CheckCircle, Teal, Modifier.weight(1f))
                StatCard("рекордна серія", s.bestStreak.toString(), Icons.Filled.WorkspacePremium, Amber, Modifier.weight(1f))
            }

            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text("XP за останні 7 днів", style = MaterialTheme.typography.titleMedium)
                    XpBarChart(s.lastDays, Modifier.fillMaxWidth().height(180.dp).padding(top = 12.dp))
                }
            }

            AchievementsSection(state.achievements)

            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Синхронізація з сервером", style = MaterialTheme.typography.titleMedium)
                    Text(
                        if (!state.loggedIn) "Увійдіть в акаунт у профілі, щоб зберігати прогрес на сервері."
                        else "Не надіслано результатів: ${state.unsynced}",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    message?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary) }
                    OutlinedButton(onClick = { vm.sync() }, enabled = state.loggedIn) {
                        Icon(Icons.Filled.Sync, contentDescription = null)
                        Text("  Синхронізувати")
                    }
                }
            }
        }
    }
}

@Composable
private fun AchievementsSection(items: List<Achievement>) {
    val unlocked = items.count { it.unlocked }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("Досягнення", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
        Text("$unlocked з ${items.size}", style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    // Спочатку відкриті, потім ті, що найближче до виконання.
    val sorted = items.sortedWith(compareByDescending<Achievement> { it.unlocked }.thenByDescending { it.progress })
    sorted.chunked(2).forEach { pair ->
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            pair.forEach { AchievementCard(it, Modifier.weight(1f)) }
            if (pair.size == 1) Spacer(Modifier.weight(1f))
        }
    }
}

@Composable
private fun AchievementCard(a: Achievement, modifier: Modifier = Modifier) {
    val tint = if (a.unlocked) Amber else MaterialTheme.colorScheme.outline
    Card(
        modifier,
        colors = CardDefaults.cardColors(
            containerColor = if (a.unlocked) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant,
        ),
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Icon(iconOf(a.icon), contentDescription = null, tint = tint, modifier = Modifier.size(32.dp))
            Text(a.title, style = MaterialTheme.typography.titleSmall)
            Text(a.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (!a.unlocked) {
                LinearProgressIndicator(progress = { a.progress }, modifier = Modifier.fillMaxWidth().padding(top = 4.dp))
                Text("${a.current.coerceAtMost(a.target)} / ${a.target}", style = MaterialTheme.typography.labelSmall)
            } else {
                Text("Отримано", style = MaterialTheme.typography.labelSmall, color = Success)
            }
        }
    }
}

private fun iconOf(icon: AchievementIcon): ImageVector = when (icon) {
    AchievementIcon.LESSON -> Icons.Filled.School
    AchievementIcon.STREAK -> Icons.Filled.LocalFireDepartment
    AchievementIcon.WORDS -> Icons.Filled.Spellcheck
    AchievementIcon.GRAMMAR -> Icons.AutoMirrored.Filled.MenuBook
    AchievementIcon.PERFECT -> Icons.Filled.Star
    AchievementIcon.XP -> Icons.Filled.EmojiEvents
    AchievementIcon.DICTIONARY -> Icons.Filled.Bookmarks
}

/** Стовпчикова діаграма, намальована на Canvas (без сторонніх бібліотек). */
@Composable
fun XpBarChart(days: List<DayStatDto>, modifier: Modifier = Modifier) {
    val barColor = MaterialTheme.colorScheme.primary
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val max = (days.maxOfOrNull { it.xp } ?: 0).coerceAtLeast(10)
    Column(modifier) {
        Canvas(Modifier.fillMaxWidth().weight(1f)) {
            if (days.isEmpty()) return@Canvas
            val slot = size.width / days.size
            val barWidth = slot * 0.55f
            days.forEachIndexed { i, d ->
                val left = i * slot + (slot - barWidth) / 2
                drawRoundRect(trackColor, Offset(left, 0f), Size(barWidth, size.height), CornerRadius(8f, 8f))
                val h = size.height * d.xp / max
                drawRoundRect(barColor, Offset(left, size.height - h), Size(barWidth, h), CornerRadius(8f, 8f))
            }
        }
        Row(Modifier.fillMaxWidth()) {
            days.forEach { d ->
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(d.xp.toString(), style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center)
                    Text(d.day.takeLast(5).replace('-', '.').let { "${it.substring(3)}.${it.substring(0, 2)}" },
                        style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}
