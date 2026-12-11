package ua.kpi.lingualearn.server.routes

import io.ktor.http.HttpStatusCode
import io.ktor.server.application.call
import io.ktor.server.auth.authenticate
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.route
import ua.kpi.lingualearn.server.ApiException
import ua.kpi.lingualearn.server.repository.ProgressRepository
import ua.kpi.lingualearn.shared.ResultRules
import ua.kpi.lingualearn.shared.Stats
import ua.kpi.lingualearn.shared.SyncRequest

fun Route.progressRoutes(progress: ProgressRepository) {
    authenticate("auth-jwt") {
        route("/api/progress") {
            post("/sync") {
                val req = call.receive<SyncRequest>()
                if (req.results.size > ResultRules.MAX_BATCH) throw ApiException(HttpStatusCode.PayloadTooLarge, "Забагато записів в одному запиті")
                // Кожен запис перевіряється окремо: один некоректний не блокує решту.
                val valid = req.results.filter(ResultRules::isValid)
                val saved = progress.saveResults(call.userId(), valid)
                call.respond(saved.copy(rejected = req.results.size - valid.size))
            }
            get("/results") {
                call.respond(progress.results(call.userId()))
            }
            get("/stats") {
                val tz = call.request.queryParameters["tz"]?.toIntOrNull() ?: 0
                val days = (call.request.queryParameters["days"]?.toIntOrNull() ?: 7).coerceIn(1, 60)
                val results = progress.results(call.userId())
                call.respond(Stats.compute(results, System.currentTimeMillis(), tz, days))
            }
        }
    }
}
