package ua.kpi.lingualearn.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.compose.ui.platform.LocalContext
import ua.kpi.lingualearn.AppContainer
import ua.kpi.lingualearn.LinguaApp

/** Створення ViewModel з доступом до контейнера залежностей та аргументів навігації. */
@Composable
inline fun <reified VM : ViewModel> appViewModel(
    crossinline create: (AppContainer, SavedStateHandle) -> VM,
): VM {
    val container = (LocalContext.current.applicationContext as LinguaApp).container
    return viewModel(factory = viewModelFactory {
        initializer { create(container, createSavedStateHandle()) }
    })
}

@Composable
fun appContainer(): AppContainer = (LocalContext.current.applicationContext as LinguaApp).container

fun flagOf(code: String) = when (code) {
    "en" -> "🇬🇧"
    "de" -> "🇩🇪"
    "es" -> "🇪🇸"
    "uk" -> "🇺🇦"
    else -> "🌐"
}

fun languageName(code: String) = when (code) {
    "en" -> "Англійська"
    "de" -> "Німецька"
    "es" -> "Іспанська"
    "uk" -> "Українська"
    else -> code
}

@Composable
fun LevelBadge(level: String, modifier: Modifier = Modifier) {
    val color = levelColor(level)
    Surface(color = color.copy(alpha = 0.15f), shape = CircleShape, modifier = modifier) {
        Text(
            level,
            color = color,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
        )
    }
}

fun levelColor(level: String): Color = when (level) {
    "A1" -> Color(0xFF1E9E5A)
    "A2" -> Color(0xFF1C7ED6)
    "B1" -> Color(0xFF7048E8)
    else -> Color(0xFFD6336C)
}

/** Емодзі для теми уроку (за українською назвою). */
fun lessonEmoji(title: String): String = when {
    title.startsWith("Привіт") -> "👋"
    title.startsWith("Сім") -> "👨‍👩‍👧"
    title.startsWith("Їжа") -> "🍎"
    title.startsWith("Міст") -> "🏙️"
    title.startsWith("Подорож") -> "✈️"
    title.startsWith("Робот") -> "💼"
    title.startsWith("Числа") -> "🕒"
    title.startsWith("Дім") -> "🏠"
    title.startsWith("Покуп") -> "🛍️"
    title.startsWith("Здоров") -> "🩺"
    title.startsWith("Почут") -> "💬"
    title.startsWith("Природ") -> "🌿"
    else -> "📘"
}

/** Кільце прогресу з товстою заокругленою лінією. */
@Composable
fun ProgressRing(
    progress: Float,
    modifier: Modifier = Modifier,
    size: Dp = 72.dp,
    stroke: Dp = 8.dp,
    color: Color = MaterialTheme.colorScheme.primary,
    trackColor: Color = color.copy(alpha = 0.18f),
    content: @Composable () -> Unit = {},
) {
    val animated by animateFloatAsState(progress.coerceIn(0f, 1f), animationSpec = tween(700), label = "ring")
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val w = stroke.toPx()
            val arcSize = androidx.compose.ui.geometry.Size(this.size.width - w, this.size.height - w)
            val topLeft = androidx.compose.ui.geometry.Offset(w / 2, w / 2)
            drawArc(trackColor, 0f, 360f, false, topLeft, arcSize, style = Stroke(w))
            drawArc(color, -90f, 360f * animated, false, topLeft, arcSize, style = Stroke(w, cap = StrokeCap.Round))
        }
        content()
    }
}

/** Картка з градієнтним тлом. */
@Composable
fun GradientCard(
    brush: Brush,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = MaterialTheme.shapes.large
    Column(
        modifier
            .shadow(6.dp, shape, ambientColor = Color(0x335B4CDB), spotColor = Color(0x335B4CDB))
            .clip(shape)
            .background(brush)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(18.dp),
        content = content,
    )
}

/** Кругла «бульбашка» з емодзі або іконкою на кольоровому тлі. */
@Composable
fun IconBubble(color: Color, modifier: Modifier = Modifier, size: Dp = 48.dp, emoji: String? = null, icon: ImageVector? = null) {
    Box(
        modifier.size(size).clip(RoundedCornerShape(size / 3)).background(color.copy(alpha = 0.16f)),
        contentAlignment = Alignment.Center,
    ) {
        if (emoji != null) Text(emoji, fontSize = (size.value * 0.45f).sp)
        else if (icon != null) Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(size * 0.5f))
    }
}

/** Біла картка з тонкою рамкою: основний контейнер у списках. */
@Composable
fun SoftCard(modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    val colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest)
    val border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    if (onClick != null) Card(onClick = onClick, modifier = modifier, colors = colors, border = border, content = content)
    else Card(modifier = modifier, colors = colors, border = border, content = content)
}

@Composable
fun StatCard(title: String, value: String, icon: ImageVector, tint: Color, modifier: Modifier = Modifier) {
    SoftCard(modifier = modifier) {
        // На вузькій картці (малий екран або великий шрифт) іконку ховаємо, щоб підпис не розривався посеред слова.
        BoxWithConstraints {
            val showIcon = maxWidth >= 170.dp
            Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                if (showIcon) {
                    IconBubble(tint, size = 42.dp, icon = icon)
                    Spacer(Modifier.size(12.dp))
                }
                Column {
                    Text(value, style = MaterialTheme.typography.titleLarge)
                    Text(title, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
fun SpeakButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    IconButton(onClick = onClick, modifier = modifier) {
        Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Озвучити", tint = MaterialTheme.colorScheme.primary)
    }
}

@Composable
fun LoadingBox() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
}

@Composable
fun EmptyState(icon: ImageVector, title: String, text: String, modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxWidth().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(56.dp), tint = MaterialTheme.colorScheme.outline)
        Text(title, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
        Text(text, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier, action: (@Composable () -> Unit)? = null) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(text, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
        action?.invoke()
    }
}

/**
 * Захист від випадкового виходу з незавершеної сесії: поки [active], кнопка «Закрити» і системна «Назад»
 * спершу питають підтвердження. Повертає дію для кнопки «Закрити».
 */
@Composable
fun rememberExitGuard(active: Boolean, onExit: () -> Unit): () -> Unit {
    var ask by remember { mutableStateOf(false) }
    BackHandler(enabled = active) { ask = true }
    if (ask) {
        AlertDialog(
            onDismissRequest = { ask = false },
            title = { Text("Вийти?") },
            text = { Text("Відповіді цієї сесії не збережуться.") },
            confirmButton = { TextButton(onClick = { ask = false; onExit() }) { Text("Вийти") } },
            dismissButton = { TextButton(onClick = { ask = false }) { Text("Продовжити") } },
        )
    }
    return { if (active) ask = true else onExit() }
}
