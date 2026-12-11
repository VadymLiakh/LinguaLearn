package ua.kpi.lingualearn.server.routes

import io.ktor.http.HttpStatusCode
import io.ktor.server.application.ApplicationCall
import io.ktor.server.application.call
import io.ktor.server.auth.authenticate
import io.ktor.server.auth.jwt.JWTPrincipal
import io.ktor.server.auth.principal
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.route
import ua.kpi.lingualearn.server.ApiException
import ua.kpi.lingualearn.server.repository.UserRepository
import ua.kpi.lingualearn.server.security.JwtService
import ua.kpi.lingualearn.server.security.PasswordHasher
import ua.kpi.lingualearn.shared.AuthResponse
import ua.kpi.lingualearn.shared.AuthRules
import ua.kpi.lingualearn.shared.LoginRequest
import ua.kpi.lingualearn.shared.RegisterRequest

fun Route.authRoutes(users: UserRepository, jwt: JwtService) {
    route("/api/auth") {
        post("/register") {
            val req = call.receive<RegisterRequest>()
            AuthRules.validate(req.displayName, req.email, req.password)?.let { throw ApiException(HttpStatusCode.BadRequest, it) }
            val email = req.email.trim().lowercase()
            val taken = ApiException(HttpStatusCode.Conflict, "Користувач з таким email вже існує")
            if (users.findByEmail(email) != null) throw taken
            // Два одночасні запити з тим самим email: другий упреться в унікальний індекс.
            val user = runCatching { users.create(email, PasswordHasher.hash(req.password), req.displayName.trim()) }
                .getOrElse { if (users.findByEmail(email) != null) throw taken else throw it }
            call.respond(HttpStatusCode.Created, AuthResponse(jwt.issue(user.id), user))
        }
        post("/login") {
            val req = call.receive<LoginRequest>()
            if (req.email.isBlank() || req.password.isEmpty()) throw ApiException(HttpStatusCode.BadRequest, "Вкажіть email і пароль")
            val record = users.findByEmail(req.email.trim().lowercase())
            if (record == null || !PasswordHasher.verify(req.password, record.passwordHash)) {
                throw ApiException(HttpStatusCode.Unauthorized, "Невірний email або пароль")
            }
            call.respond(AuthResponse(jwt.issue(record.user.id), record.user))
        }
    }
    authenticate("auth-jwt") {
        get("/api/me") {
            val user = users.findById(call.userId()) ?: throw ApiException(HttpStatusCode.NotFound, "Користувача не знайдено")
            call.respond(user)
        }
    }
}

/** Ідентифікатор користувача з перевіреного JWT-токена. */
fun ApplicationCall.userId(): Long =
    principal<JWTPrincipal>()!!.payload.getClaim(JwtService.CLAIM_USER_ID).asLong()
