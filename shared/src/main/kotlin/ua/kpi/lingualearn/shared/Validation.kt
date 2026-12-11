package ua.kpi.lingualearn.shared

/** Правила полів реєстрації і входу: однакові в застосунку (до запиту) і на сервері. */
object AuthRules {
    const val MIN_PASSWORD = 6
    /** BCrypt враховує лише перші 72 байти пароля. */
    const val MAX_PASSWORD_BYTES = 72
    const val MAX_NAME = 50
    const val MAX_EMAIL = 254

    private val EMAIL = Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")

    /** Текст помилки або null, якщо дані коректні. Для входу [name] = null. */
    fun validate(name: String?, email: String, password: String): String? {
        val mail = email.trim()
        return when {
            name != null && name.isBlank() -> "Вкажіть ім'я"
            name != null && name.trim().length > MAX_NAME -> "Ім'я задовге (максимум $MAX_NAME символів)"
            mail.isEmpty() -> "Вкажіть email"
            mail.length > MAX_EMAIL || !EMAIL.matches(mail) -> "Некоректний email"
            password.isBlank() -> "Вкажіть пароль"
            password.length < MIN_PASSWORD -> "Пароль має містити щонайменше $MIN_PASSWORD символів"
            password.encodeToByteArray().size > MAX_PASSWORD_BYTES -> "Пароль задовгий"
            else -> null
        }
    }
}

/** Перевірка результатів вправ, які застосунок надсилає на сервер. */
object ResultRules {
    /** Типи результатів, які створює застосунок. */
    val TYPES = setOf("LESSON", "GRAMMAR", "REVIEW", "EXAM", "PLACEMENT")
    const val MAX_BATCH = 500
    const val MAX_CLIENT_ID = 64
    const val MAX_TASKS = 500
    const val MAX_XP = 10_000

    fun isValid(r: ResultDto): Boolean =
        r.clientId.isNotBlank() && r.clientId.length <= MAX_CLIENT_ID &&
            r.exerciseType in TYPES &&
            r.total in 0..MAX_TASKS && r.correct in 0..r.total &&
            r.xp in 0..MAX_XP && r.durationSec >= 0 && r.timestamp >= 0
}
