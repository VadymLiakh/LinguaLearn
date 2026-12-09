package ua.kpi.lingualearn.server.routes

import io.ktor.http.HttpStatusCode
import io.ktor.server.application.call
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import io.ktor.server.routing.route
import ua.kpi.lingualearn.server.ApiException
import ua.kpi.lingualearn.server.repository.ContentRepository
import ua.kpi.lingualearn.shared.Placement

fun Route.contentRoutes(content: ContentRepository) {
    route("/api") {
        get("/courses") {
            call.respond(content.courses())
        }
        get("/courses/{code}/lessons") {
            val code = call.parameters["code"]!!
            val withWords = call.request.queryParameters["words"] == "true"
            val lessons = content.lessons(code, withWords)
            if (lessons.isEmpty()) throw ApiException(HttpStatusCode.NotFound, "Курс '$code' не знайдено")
            call.respond(lessons)
        }
        get("/lessons/{id}") {
            val id = call.parameters["id"]?.toLongOrNull()
                ?: throw ApiException(HttpStatusCode.BadRequest, "Некоректний id уроку")
            val lesson = content.lesson(id) ?: throw ApiException(HttpStatusCode.NotFound, "Урок не знайдено")
            call.respond(lesson)
        }
        get("/courses/{code}/grammar") {
            val code = call.parameters["code"]!!
            val topics = content.grammar(code)
            if (topics.isEmpty()) throw ApiException(HttpStatusCode.NotFound, "Курс '$code' не знайдено")
            call.respond(topics)
        }
        get("/grammar/{id}") {
            val id = call.parameters["id"]?.toLongOrNull()
                ?: throw ApiException(HttpStatusCode.BadRequest, "Некоректний id теми")
            val topic = content.grammarTopic(id) ?: throw ApiException(HttpStatusCode.NotFound, "Тему не знайдено")
            call.respond(topic)
        }
        get("/courses/{code}/placement") {
            val code = call.parameters["code"]!!
            val lessons = content.lessons(code, withWords = true)
            if (lessons.isEmpty()) throw ApiException(HttpStatusCode.NotFound, "Курс '$code' не знайдено")
            call.respond(Placement.generate(lessons))
        }
    }
}
