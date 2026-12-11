package ua.kpi.lingualearn.server

import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.application.Application
import io.ktor.server.application.call
import io.ktor.server.application.install
import io.ktor.server.auth.Authentication
import io.ktor.server.auth.jwt.JWTPrincipal
import io.ktor.server.auth.jwt.jwt
import io.ktor.server.engine.embeddedServer
import io.ktor.server.netty.Netty
import io.ktor.server.plugins.callloging.CallLogging
import io.ktor.server.plugins.contentnegotiation.ContentNegotiation
import io.ktor.server.plugins.cors.routing.CORS
import io.ktor.server.plugins.statuspages.StatusPages
import io.ktor.server.request.path
import io.ktor.server.response.respond
import io.ktor.server.routing.get
import io.ktor.server.routing.routing
import kotlinx.serialization.json.Json
import org.slf4j.event.Level
import ua.kpi.lingualearn.server.db.DatabaseFactory
import ua.kpi.lingualearn.server.repository.ContentRepository
import ua.kpi.lingualearn.server.repository.ProgressRepository
import ua.kpi.lingualearn.server.repository.UserRepository
import ua.kpi.lingualearn.server.routes.authRoutes
import ua.kpi.lingualearn.server.routes.contentRoutes
import ua.kpi.lingualearn.server.routes.progressRoutes
import ua.kpi.lingualearn.server.security.JwtService
import ua.kpi.lingualearn.shared.ErrorResponse

fun main() {
    val config = AppConfig.fromEnv()
    try {
        embeddedServer(Netty, port = config.port, host = "0.0.0.0") {
            module(config)
        }.start(wait = true)
    } catch (e: Exception) {
        // Найчастіша причина: сервер уже запущено в іншому вікні (файл БД або порт зайняті).
        val busy = generateSequence<Throwable>(e) { it.cause }.any {
            it.message.orEmpty().let { m -> "already in use" in m || "locked" in m || "Address already in use" in m }
        }
        if (!busy) throw e
        System.err.println("\nСервер LinguaLearn уже запущено (зайнятий порт ${config.port} або файл бази даних).")
        System.err.println("Закрийте попереднє вікно сервера і запустіть run-server.bat ще раз.\n")
        kotlin.system.exitProcess(1)
    }
}

/** Помилка бізнес-логіки, яка перетворюється у відповідь з потрібним HTTP-статусом. */
class ApiException(val status: HttpStatusCode, message: String) : RuntimeException(message)

fun Application.module(config: AppConfig = AppConfig.fromEnv()) {
    val database = DatabaseFactory.init(config)
    val jwt = JwtService(config)
    val users = UserRepository(database)
    val content = ContentRepository(database)
    val progress = ProgressRepository(database)

    install(ContentNegotiation) {
        json(Json { ignoreUnknownKeys = true; encodeDefaults = true })
    }
    install(CallLogging) {
        level = Level.INFO
        filter { it.request.path().startsWith("/api") }
    }
    install(CORS) {
        anyHost()
        allowHeader(HttpHeaders.Authorization)
        allowHeader(HttpHeaders.ContentType)
        allowMethod(HttpMethod.Post)
    }
    install(StatusPages) {
        exception<ApiException> { call, e ->
            call.respond(e.status, ErrorResponse(e.message ?: "error"))
        }
        exception<kotlinx.serialization.SerializationException> { call, _ ->
            call.respond(HttpStatusCode.BadRequest, ErrorResponse("Некоректний формат запиту"))
        }
        exception<io.ktor.server.plugins.BadRequestException> { call, _ ->
            call.respond(HttpStatusCode.BadRequest, ErrorResponse("Некоректний формат запиту"))
        }
        exception<Throwable> { call, e ->
            this@module.environment.log.error("Unhandled error", e)
            call.respond(HttpStatusCode.InternalServerError, ErrorResponse("Внутрішня помилка сервера"))
        }
        status(HttpStatusCode.Unauthorized) { call, status ->
            call.respond(status, ErrorResponse("Потрібна авторизація"))
        }
    }
    install(Authentication) {
        jwt("auth-jwt") {
            realm = "LinguaLearn"
            verifier(jwt.verifier)
            validate { credential ->
                val userId = credential.payload.getClaim(JwtService.CLAIM_USER_ID).asLong()
                if (userId != null && users.findById(userId) != null) JWTPrincipal(credential.payload) else null
            }
        }
    }

    routing {
        get("/health") { call.respond(mapOf("status" to "ok")) }
        authRoutes(users, jwt)
        contentRoutes(content)
        progressRoutes(progress)
    }
}
