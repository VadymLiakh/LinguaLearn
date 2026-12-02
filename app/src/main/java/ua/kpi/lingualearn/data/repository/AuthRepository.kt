package ua.kpi.lingualearn.data.repository

import ua.kpi.lingualearn.data.prefs.Session
import ua.kpi.lingualearn.data.prefs.SettingsStore
import ua.kpi.lingualearn.data.remote.NetworkModule
import ua.kpi.lingualearn.shared.AuthResponse
import ua.kpi.lingualearn.shared.LoginRequest
import ua.kpi.lingualearn.shared.RegisterRequest

/** Реєстрація, вхід і вихід. Токен зберігається в DataStore і передається в мережевий модуль. */
class AuthRepository(
    private val network: NetworkModule,
    private val settings: SettingsStore,
) {
    suspend fun login(email: String, password: String): Result<Session> = runCatching {
        network.linguaApi.login(LoginRequest(email.trim(), password)).persist()
    }.mapError()

    suspend fun register(name: String, email: String, password: String): Result<Session> = runCatching {
        network.linguaApi.register(RegisterRequest(email.trim(), password, name.trim())).persist()
    }.mapError()

    suspend fun logout() {
        settings.clearSession()
        network.token.set(null)
    }

    suspend fun checkServer(): Result<Unit> = runCatching { network.linguaApi.health(); Unit }.mapError()

    private suspend fun AuthResponse.persist(): Session {
        val session = Session(token, user.id, user.displayName, user.email)
        settings.saveSession(session)
        network.token.set(token)
        return session
    }

    private fun <T> Result<T>.mapError(): Result<T> =
        exceptionOrNull()?.let { Result.failure(IllegalStateException(network.describe(it), it)) } ?: this
}
