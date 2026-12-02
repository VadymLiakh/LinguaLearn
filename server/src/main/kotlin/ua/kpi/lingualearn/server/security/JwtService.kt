package ua.kpi.lingualearn.server.security

import com.auth0.jwt.JWT
import com.auth0.jwt.JWTVerifier
import com.auth0.jwt.algorithms.Algorithm
import org.mindrot.jbcrypt.BCrypt
import ua.kpi.lingualearn.server.AppConfig
import java.util.Date

/** Видача та перевірка JWT-токенів доступу. */
class JwtService(private val config: AppConfig) {
    private val algorithm = Algorithm.HMAC256(config.jwtSecret)

    val verifier: JWTVerifier = JWT.require(algorithm)
        .withIssuer(config.jwtIssuer)
        .withAudience(config.jwtAudience)
        .build()

    fun issue(userId: Long, now: Long = System.currentTimeMillis()): String = JWT.create()
        .withIssuer(config.jwtIssuer)
        .withAudience(config.jwtAudience)
        .withClaim(CLAIM_USER_ID, userId)
        .withIssuedAt(Date(now))
        .withExpiresAt(Date(now + config.jwtTtlMs))
        .sign(algorithm)

    companion object {
        const val CLAIM_USER_ID = "uid"
    }
}

/** Хешування паролів алгоритмом BCrypt (сіль генерується автоматично). */
object PasswordHasher {
    fun hash(password: String): String = BCrypt.hashpw(password, BCrypt.gensalt(10))
    fun verify(password: String, hash: String): Boolean = runCatching { BCrypt.checkpw(password, hash) }.getOrDefault(false)
}
