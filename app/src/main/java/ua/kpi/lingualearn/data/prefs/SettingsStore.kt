package ua.kpi.lingualearn.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

data class Session(val token: String, val userId: Long, val name: String, val email: String)

data class UserSettings(
    val serverUrl: String,
    val courseCode: String,
    val dailyGoalXp: Int,
    val level: String,
    val speechRate: Float,
    val session: Session?,
    /** Чи пройдено вітальні екрани при першому запуску. */
    val onboarded: Boolean = true,
    /** Щоденне нагадування про заняття і його час. */
    val reminderEnabled: Boolean = false,
    val reminderHour: Int = 19,
    val reminderMinute: Int = 0,
)

/** Налаштування користувача та сесія (JWT-токен) у Jetpack DataStore. */
class SettingsStore(private val context: Context) {

    private object Keys {
        val TOKEN = stringPreferencesKey("token")
        val USER_ID = stringPreferencesKey("user_id")
        val NAME = stringPreferencesKey("user_name")
        val EMAIL = stringPreferencesKey("user_email")
        val SERVER_URL = stringPreferencesKey("server_url")
        val COURSE = stringPreferencesKey("course_code")
        val DAILY_GOAL = intPreferencesKey("daily_goal")
        val LEVEL = stringPreferencesKey("level")
        val SPEECH_RATE = floatPreferencesKey("speech_rate")
        val ONBOARDED = booleanPreferencesKey("onboarded")
        val REMINDER_ENABLED = booleanPreferencesKey("reminder_enabled")
        val REMINDER_HOUR = intPreferencesKey("reminder_hour")
        val REMINDER_MINUTE = intPreferencesKey("reminder_minute")
    }

    val settings: Flow<UserSettings> = context.dataStore.data.map { p ->
        val token = p[Keys.TOKEN]
        UserSettings(
            serverUrl = p[Keys.SERVER_URL] ?: DEFAULT_SERVER_URL,
            courseCode = p[Keys.COURSE] ?: "en",
            dailyGoalXp = p[Keys.DAILY_GOAL] ?: 50,
            level = p[Keys.LEVEL] ?: "A1",
            speechRate = p[Keys.SPEECH_RATE] ?: 1.0f,
            session = if (token.isNullOrBlank()) null else Session(
                token = token,
                userId = p[Keys.USER_ID]?.toLongOrNull() ?: 0,
                name = p[Keys.NAME].orEmpty(),
                email = p[Keys.EMAIL].orEmpty(),
            ),
            onboarded = p[Keys.ONBOARDED] ?: false,
            reminderEnabled = p[Keys.REMINDER_ENABLED] ?: false,
            reminderHour = p[Keys.REMINDER_HOUR] ?: 19,
            reminderMinute = p[Keys.REMINDER_MINUTE] ?: 0,
        )
    }

    suspend fun current(): UserSettings = settings.first()

    /** Скільки перших розділів шляху зараховано тестом (окремо для кожного курсу). */
    fun skippedUnits(courseCode: String): Flow<Int> = context.dataStore.data.map { it[skipKey(courseCode)] ?: 0 }

    /** Зараховує перші [count] розділів курсу; менше значення не зменшує вже зарахованого. */
    suspend fun raiseSkippedUnits(courseCode: String, count: Int) = context.dataStore.edit {
        if ((it[skipKey(courseCode)] ?: 0) < count) it[skipKey(courseCode)] = count
    }

    private fun skipKey(courseCode: String) = intPreferencesKey("path_skip_$courseCode")

    suspend fun saveSession(session: Session) = context.dataStore.edit {
        it[Keys.TOKEN] = session.token
        it[Keys.USER_ID] = session.userId.toString()
        it[Keys.NAME] = session.name
        it[Keys.EMAIL] = session.email
    }

    suspend fun clearSession() = context.dataStore.edit {
        it.remove(Keys.TOKEN); it.remove(Keys.USER_ID); it.remove(Keys.NAME); it.remove(Keys.EMAIL)
    }

    suspend fun setServerUrl(url: String) = context.dataStore.edit {
        it[Keys.SERVER_URL] = normalizeUrl(url)
    }

    suspend fun setCourse(code: String) = context.dataStore.edit { it[Keys.COURSE] = code }
    suspend fun setDailyGoal(xp: Int) = context.dataStore.edit { it[Keys.DAILY_GOAL] = xp }
    suspend fun setLevel(level: String) = context.dataStore.edit { it[Keys.LEVEL] = level }
    suspend fun setSpeechRate(rate: Float) = context.dataStore.edit { it[Keys.SPEECH_RATE] = rate }
    suspend fun setOnboarded(done: Boolean) = context.dataStore.edit { it[Keys.ONBOARDED] = done }

    suspend fun setReminder(enabled: Boolean, hour: Int, minute: Int) = context.dataStore.edit {
        it[Keys.REMINDER_ENABLED] = enabled
        it[Keys.REMINDER_HOUR] = hour.coerceIn(0, 23)
        it[Keys.REMINDER_MINUTE] = minute.coerceIn(0, 59)
    }

    companion object {
        /** 10.0.2.2 — адреса комп'ютера-хоста з емулятора Android. */
        const val DEFAULT_SERVER_URL = "http://10.0.2.2:8080/"

        fun normalizeUrl(url: String): String {
            var u = url.trim()
            if (!u.startsWith("http://") && !u.startsWith("https://")) u = "http://$u"
            if (!u.endsWith("/")) u += "/"
            return u
        }

        /** Чи схожий рядок на адресу сервера (http(s)://хост[:порт]/). */
        fun isValidUrl(url: String): Boolean = url.isNotBlank() &&
            normalizeUrl(url).toHttpUrlOrNull()?.host?.isNotBlank() == true
    }
}
