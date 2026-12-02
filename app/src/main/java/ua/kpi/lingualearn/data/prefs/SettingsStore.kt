package ua.kpi.lingualearn.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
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
        )
    }

    suspend fun current(): UserSettings = settings.first()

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

    companion object {
        /** 10.0.2.2 — адреса комп'ютера-хоста з емулятора Android. */
        const val DEFAULT_SERVER_URL = "http://10.0.2.2:8080/"

        fun normalizeUrl(url: String): String {
            var u = url.trim()
            if (!u.startsWith("http://") && !u.startsWith("https://")) u = "http://$u"
            if (!u.endsWith("/")) u += "/"
            return u
        }
    }
}
