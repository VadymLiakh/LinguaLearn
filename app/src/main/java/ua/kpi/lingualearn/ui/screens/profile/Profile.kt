package ua.kpi.lingualearn.ui.screens.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import ua.kpi.lingualearn.data.prefs.SettingsStore
import ua.kpi.lingualearn.data.prefs.UserSettings
import ua.kpi.lingualearn.data.repository.AuthRepository
import ua.kpi.lingualearn.data.repository.ProgressRepository
import ua.kpi.lingualearn.ui.components.GradientCard
import ua.kpi.lingualearn.ui.components.ReminderSettings
import ua.kpi.lingualearn.ui.components.appViewModel
import ua.kpi.lingualearn.ui.theme.Gradients

data class AuthUiState(val loading: Boolean = false, val error: String? = null, val info: String? = null)

/** Валідація полів форми на клієнті (до звернення до сервера). */
object AuthValidator {
    private val email = Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")
    fun validate(name: String?, mail: String, password: String): String? = when {
        name != null && name.isBlank() -> "Вкажіть ім'я"
        !email.matches(mail.trim()) -> "Некоректний email"
        password.length < 6 -> "Пароль має містити щонайменше 6 символів"
        else -> null
    }
}

class ProfileViewModel(
    private val auth: AuthRepository,
    private val settings: SettingsStore,
    private val progress: ProgressRepository,
) : ViewModel() {
    val settingsState: StateFlow<UserSettings?> =
        settings.settings.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    val ui = MutableStateFlow(AuthUiState())

    fun submit(register: Boolean, name: String, email: String, password: String) = viewModelScope.launch {
        AuthValidator.validate(if (register) name else null, email, password)?.let {
            ui.value = AuthUiState(error = it); return@launch
        }
        ui.value = AuthUiState(loading = true)
        val result = if (register) auth.register(name, email, password) else auth.login(email, password)
        ui.value = result.fold(
            { AuthUiState(info = "Вітаємо, ${it.name}!") },
            { AuthUiState(error = it.message) },
        )
        if (result.isSuccess) progress.sync(settings.current().courseCode)
    }

    fun logout() = viewModelScope.launch { auth.logout(); ui.value = AuthUiState(info = "Ви вийшли з акаунта") }

    fun saveServer(url: String) = viewModelScope.launch {
        settings.setServerUrl(url)
        ui.value = AuthUiState(loading = true)
        ui.value = auth.checkServer().fold(
            { AuthUiState(info = "З'єднання з сервером встановлено") },
            { AuthUiState(error = it.message) },
        )
    }

    fun setGoal(xp: Int) = viewModelScope.launch { settings.setDailyGoal(xp) }
    fun setRate(rate: Float) = viewModelScope.launch { settings.setSpeechRate(rate) }
    fun setReminder(enabled: Boolean, hour: Int, minute: Int) = viewModelScope.launch { settings.setReminder(enabled, hour, minute) }
    fun restartOnboarding() = viewModelScope.launch { settings.setOnboarded(false) }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(onBack: () -> Unit) {
    val vm = appViewModel { c, _ -> ProfileViewModel(c.auth, c.settings, c.progress) }
    val s by vm.settingsState.collectAsStateWithLifecycle()
    val ui by vm.ui.collectAsStateWithLifecycle()
    val settings = s ?: return

    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("Профіль і налаштування") },
            navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад") } },
        )
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            val session = settings.session
            if (session != null) {
                GradientCard(Gradients.hero, Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier.size(56.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.25f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(session.name.take(1).uppercase(), color = Color.White, style = MaterialTheme.typography.headlineSmall)
                        }
                        Column(Modifier.weight(1f).padding(start = 14.dp)) {
                            Text(session.name, style = MaterialTheme.typography.titleLarge, color = Color.White)
                            Text(session.email, style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.85f))
                            Text("Рівень: ${settings.level}", style = MaterialTheme.typography.labelLarge, color = Color.White)
                        }
                        IconButton(onClick = { vm.logout() }) {
                            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Вийти", tint = Color.White)
                        }
                    }
                }
            } else {
                AuthForm(ui, onSubmit = { r, n, e, p -> vm.submit(r, n, e, p) })
            }
            ui.info?.let { Text(it, color = MaterialTheme.colorScheme.primary) }
            if (session != null) ui.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }

            HorizontalDivider()
            Text("Навчання", style = MaterialTheme.typography.titleMedium)
            var goal by remember(settings.dailyGoalXp) { mutableFloatStateOf(settings.dailyGoalXp.toFloat()) }
            Text("Щоденна ціль: ${goal.toInt()} XP")
            Slider(value = goal, onValueChange = { goal = it }, valueRange = 20f..200f, steps = 8,
                onValueChangeFinished = { vm.setGoal(goal.toInt()) })
            var rate by remember(settings.speechRate) { mutableFloatStateOf(settings.speechRate) }
            Text("Швидкість озвучення: ${"%.1f".format(rate)}×")
            Slider(value = rate, onValueChange = { rate = it }, valueRange = 0.5f..1.5f, steps = 9,
                onValueChangeFinished = { vm.setRate(rate) })
            ReminderSettings(
                enabled = settings.reminderEnabled,
                hour = settings.reminderHour,
                minute = settings.reminderMinute,
                onChange = { e, h, m -> vm.setReminder(e, h, m) },
            )
            OutlinedButton(onClick = { vm.restartOnboarding() }) { Text("Змінити мову курсу і ціль (вітальні екрани)") }

            HorizontalDivider()
            Text("Сервер", style = MaterialTheme.typography.titleMedium)
            var url by remember(settings.serverUrl) { mutableStateOf(settings.serverUrl) }
            OutlinedTextField(value = url, onValueChange = { url = it }, label = { Text("Адреса сервера") },
                singleLine = true, modifier = Modifier.fillMaxWidth(),
                supportingText = { Text("Емулятор: http://10.0.2.2:8080/, телефон: http://<IP комп'ютера>:8080/") })
            OutlinedButton(onClick = { vm.saveServer(url) }) { Text("Зберегти і перевірити з'єднання") }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthForm(ui: AuthUiState, onSubmit: (Boolean, String, String, String) -> Unit) {
    var register by rememberSaveable { mutableStateOf(false) }
    var name by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }

    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Акаунт потрібен, щоб зберігати прогрес на сервері та бачити його на інших пристроях. " +
                "Без акаунта застосунок працює офлайн.", style = MaterialTheme.typography.bodyMedium)
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                SegmentedButton(selected = !register, onClick = { register = false },
                    shape = SegmentedButtonDefaults.itemShape(0, 2)) { Text("Вхід") }
                SegmentedButton(selected = register, onClick = { register = true },
                    shape = SegmentedButtonDefaults.itemShape(1, 2)) { Text("Реєстрація") }
            }
            if (register) OutlinedTextField(name, { name = it }, label = { Text("Ім'я") }, singleLine = true,
                modifier = Modifier.fillMaxWidth())
            OutlinedTextField(email, { email = it }, label = { Text("Email") }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email), modifier = Modifier.fillMaxWidth())
            OutlinedTextField(password, { password = it }, label = { Text("Пароль") }, singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password), modifier = Modifier.fillMaxWidth())
            ui.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            Button(onClick = { onSubmit(register, name, email, password) }, enabled = !ui.loading, modifier = Modifier.fillMaxWidth()) {
                if (ui.loading) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                else Text(if (register) "Зареєструватися" else "Увійти")
            }
        }
    }
}
