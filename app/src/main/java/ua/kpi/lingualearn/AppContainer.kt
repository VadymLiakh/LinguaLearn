package ua.kpi.lingualearn

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import ua.kpi.lingualearn.data.local.AppDatabase
import ua.kpi.lingualearn.data.prefs.SettingsStore
import ua.kpi.lingualearn.data.remote.NetworkModule
import ua.kpi.lingualearn.data.repository.AuthRepository
import ua.kpi.lingualearn.data.repository.CourseRepository
import ua.kpi.lingualearn.data.repository.GrammarRepository
import ua.kpi.lingualearn.data.repository.PathRepository
import ua.kpi.lingualearn.data.repository.ProgressRepository
import ua.kpi.lingualearn.data.repository.TranslatorRepository
import ua.kpi.lingualearn.shared.SeedData
import ua.kpi.lingualearn.reminder.ReminderScheduler
import ua.kpi.lingualearn.speech.TtsManager

/**
 * Контейнер залежностей (ручне впровадження залежностей).
 * Створюється один раз в Application і надає репозиторії для ViewModel.
 */
class AppContainer(context: Context) {
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val database = AppDatabase.create(context)
    val settings = SettingsStore(context)
    val network = NetworkModule()
    val tts = TtsManager(context)

    val courses = CourseRepository(database.contentDao(), network)
    val grammar = GrammarRepository(database.grammarDao(), network)
    val auth = AuthRepository(network, settings)
    val progress = ProgressRepository(database.progressDao(), network)
    val translator = TranslatorRepository(network, database.savedWordDao())
    val path = PathRepository(courses, grammar, progress, settings)

    init {
        // Тримаємо мережевий модуль і TTS у відповідності до налаштувань.
        appScope.launch {
            settings.settings.collect { s ->
                network.serverUrl.set(s.serverUrl)
                network.token.set(s.session?.token)
                tts.speechRate = s.speechRate
            }
        }
        // Розклад нагадування завжди відповідає налаштуванням (зміна в профілі чи на вітальних екранах).
        val appContext = context.applicationContext
        appScope.launch {
            settings.settings
                .map { Triple(it.reminderEnabled, it.reminderHour, it.reminderMinute) }
                .distinctUntilChanged()
                .collect { (enabled, h, m) -> ReminderScheduler.schedule(appContext, enabled, h, m) }
        }
        appScope.launch {
            courses.ensureSeeded()
            grammar.ensureSeeded()
            courses.refresh()
            grammar.refresh(SeedData.courses.map { it.code })
            val s = settings.current()
            if (s.session != null) progress.sync(s.courseCode)
        }
    }
}
