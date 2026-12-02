package ua.kpi.lingualearn.server

/**
 * Налаштування сервера. Значення читаються зі змінних оточення,
 * за замовчуванням використовується файлова БД H2 (не потребує встановлення СУБД).
 */
data class AppConfig(
    val port: Int,
    val dbUrl: String,
    val dbUser: String,
    val dbPassword: String,
    val jwtSecret: String,
    val jwtIssuer: String = "lingualearn-server",
    val jwtAudience: String = "lingualearn-app",
    val jwtTtlMs: Long = 30L * 24 * 60 * 60 * 1000, // 30 днів
) {
    val dbDriver: String
        get() = when {
            dbUrl.startsWith("jdbc:postgresql") -> "org.postgresql.Driver"
            else -> "org.h2.Driver"
        }

    companion object {
        fun fromEnv(env: Map<String, String> = System.getenv()) = AppConfig(
            port = env["PORT"]?.toIntOrNull() ?: 8080,
            dbUrl = env["DB_URL"] ?: "jdbc:h2:file:./data/lingualearn;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
            dbUser = env["DB_USER"] ?: "sa",
            dbPassword = env["DB_PASSWORD"] ?: "",
            jwtSecret = env["JWT_SECRET"] ?: "dev-secret-change-me",
        )

        /** Конфігурація для тестів: окрема БД у пам'яті. */
        fun forTests(name: String) = AppConfig(
            port = 0,
            dbUrl = "jdbc:h2:mem:$name;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
            dbUser = "sa",
            dbPassword = "",
            jwtSecret = "test-secret",
        )
    }
}
