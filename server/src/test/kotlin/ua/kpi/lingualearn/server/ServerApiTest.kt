package ua.kpi.lingualearn.server

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.statement.bodyAsText
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.bearerAuth
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.testing.ApplicationTestBuilder
import io.ktor.server.testing.testApplication
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import ua.kpi.lingualearn.shared.AuthResponse
import ua.kpi.lingualearn.shared.CourseDto
import ua.kpi.lingualearn.shared.GrammarSeed
import ua.kpi.lingualearn.shared.GrammarTopicDto
import ua.kpi.lingualearn.shared.LessonDto
import ua.kpi.lingualearn.shared.LoginRequest
import ua.kpi.lingualearn.shared.PlacementQuestionDto
import ua.kpi.lingualearn.shared.RegisterRequest
import ua.kpi.lingualearn.shared.ResultDto
import ua.kpi.lingualearn.shared.StatsDto
import ua.kpi.lingualearn.shared.SyncRequest
import ua.kpi.lingualearn.shared.SyncResponse
import java.util.UUID
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ServerApiTest {

    private fun withServer(block: suspend ApplicationTestBuilder.(HttpClient) -> Unit) = testApplication {
        application { module(AppConfig.forTests("t" + UUID.randomUUID())) }
        val client = createClient { install(ContentNegotiation) { json() } }
        block(client)
    }

    private suspend fun HttpClient.register(email: String = "student@kpi.ua"): AuthResponse =
        post("/api/auth/register") {
            contentType(ContentType.Application.Json)
            setBody(RegisterRequest(email, "secret123", "Студент"))
        }.body()

    @Test
    fun `health endpoint responds ok`() = withServer { client ->
        assertEquals(HttpStatusCode.OK, client.get("/health").status)
    }

    @Test
    fun `courses and lessons are seeded`() = withServer { client ->
        val courses: List<CourseDto> = client.get("/api/courses").body()
        assertEquals(listOf("de", "en", "es"), courses.map { it.code })
        assertEquals(12, courses.first { it.code == "en" }.lessonCount)

        val lessons: List<LessonDto> = client.get("/api/courses/en/lessons?words=true").body()
        assertEquals(12, lessons.size)
        assertTrue(lessons.all { it.words.size == 8 })

        val lesson: LessonDto = client.get("/api/lessons/101").body()
        assertEquals("Привітання", lesson.title)
        assertEquals(HttpStatusCode.NotFound, client.get("/api/lessons/999").status)
        assertEquals(HttpStatusCode.NotFound, client.get("/api/courses/xx/lessons").status)
    }

    @Test
    fun `grammar topics are served with all exercises`() = withServer { client ->
        val topics: List<GrammarTopicDto> = client.get("/api/courses/en/grammar").body()
        // Дані, що пройшли через таблиці БД, збігаються з вбудованим контентом.
        assertEquals(GrammarSeed.topicsFor("en"), topics)
        val first = topics.first()
        assertEquals("Дієслово to be", first.title)
        assertTrue(first.sentences.isNotEmpty() && first.gaps.isNotEmpty() && first.examples.isNotEmpty())

        val one: GrammarTopicDto = client.get("/api/grammar/${first.id}").body()
        assertEquals(first, one)
    }

    @Test
    fun `unknown grammar topic gives 404`() = withServer { client ->
        assertEquals(HttpStatusCode.NotFound, client.get("/api/grammar/999").status)
        assertEquals(HttpStatusCode.NotFound, client.get("/api/courses/xx/grammar").status)
        assertEquals(HttpStatusCode.BadRequest, client.get("/api/grammar/abc").status)
    }

    @Test
    fun `placement test is generated`() = withServer { client ->
        val questions: List<PlacementQuestionDto> = client.get("/api/courses/en/placement").body()
        assertEquals(24, questions.size)
        assertEquals(listOf("A1", "A2", "B1", "B2"), questions.map { it.level }.distinct())
    }

    @Test
    fun `register, login and duplicate email`() = withServer { client ->
        val auth = client.register()
        assertTrue(auth.token.isNotBlank())
        assertEquals("student@kpi.ua", auth.user.email)

        val duplicate = client.post("/api/auth/register") {
            contentType(ContentType.Application.Json)
            setBody(RegisterRequest("Student@kpi.ua", "secret123", "Інший"))
        }
        assertEquals(HttpStatusCode.Conflict, duplicate.status)

        val ok = client.post("/api/auth/login") {
            contentType(ContentType.Application.Json)
            setBody(LoginRequest("student@kpi.ua", "secret123"))
        }
        assertEquals(HttpStatusCode.OK, ok.status)

        val wrong = client.post("/api/auth/login") {
            contentType(ContentType.Application.Json)
            setBody(LoginRequest("student@kpi.ua", "wrong-pass"))
        }
        assertEquals(HttpStatusCode.Unauthorized, wrong.status)
    }

    @Test
    fun `registration and login validation`() = withServer { client ->
        suspend fun register(body: RegisterRequest) = client.post("/api/auth/register") {
            contentType(ContentType.Application.Json)
            setBody(body)
        }
        assertEquals(HttpStatusCode.BadRequest, register(RegisterRequest("a@b.cc", "123", "X")).status)
        assertEquals(HttpStatusCode.BadRequest, register(RegisterRequest("a@b.cc", "secret123", "   ")).status)
        assertEquals(HttpStatusCode.BadRequest, register(RegisterRequest("not-an-email", "secret123", "X")).status)
        // Задовге ім'я раніше доходило до БД і давало 500.
        val longName = register(RegisterRequest("a@b.cc", "secret123", "я".repeat(200)))
        assertEquals(HttpStatusCode.BadRequest, longName.status)
        assertTrue(longName.bodyAsText().contains("Ім'я задовге"))

        val emptyLogin = client.post("/api/auth/login") {
            contentType(ContentType.Application.Json)
            setBody(LoginRequest(" ", ""))
        }
        assertEquals(HttpStatusCode.BadRequest, emptyLogin.status)
        val unknown = client.post("/api/auth/login") {
            contentType(ContentType.Application.Json)
            setBody(LoginRequest("nobody@kpi.ua", "secret123"))
        }
        assertEquals(HttpStatusCode.Unauthorized, unknown.status)
        val badJson = client.post("/api/auth/register") {
            contentType(ContentType.Application.Json)
            setBody("{not json")
        }
        assertEquals(HttpStatusCode.BadRequest, badJson.status)
    }

    @Test
    fun `progress endpoints require token`() = withServer { client ->
        assertEquals(HttpStatusCode.Unauthorized, client.get("/api/progress/stats").status)
        assertEquals(HttpStatusCode.Unauthorized, client.get("/api/me") { bearerAuth("garbage") }.status)
    }

    @Test
    fun `sync is idempotent and stats are computed`() = withServer { client ->
        val auth = client.register()
        val now = System.currentTimeMillis()
        val results = listOf(
            ResultDto("r1", 101, "LESSON", 8, 8, 100, 90, now),
            ResultDto("r2", 102, "LESSON", 6, 8, 60, 120, now - 86_400_000L),
        )
        val first: SyncResponse = client.post("/api/progress/sync") {
            bearerAuth(auth.token)
            contentType(ContentType.Application.Json)
            setBody(SyncRequest(results))
        }.body()
        assertEquals(2, first.accepted)

        val second: SyncResponse = client.post("/api/progress/sync") {
            bearerAuth(auth.token)
            contentType(ContentType.Application.Json)
            setBody(SyncRequest(results))
        }.body()
        assertEquals(0, second.accepted)
        assertEquals(2, second.duplicates)

        val stats: StatsDto = client.get("/api/progress/stats") { bearerAuth(auth.token) }.body()
        assertEquals(160, stats.totalXp)
        assertEquals(2, stats.totalExercises)
        assertEquals(14.0 / 16.0, stats.accuracy, 1e-9)
        assertEquals(2, stats.currentStreak)

        // Інший користувач не бачить чужих результатів.
        val other = client.register("other@kpi.ua")
        val otherStats: StatsDto = client.get("/api/progress/stats") { bearerAuth(other.token) }.body()
        assertEquals(0, otherStats.totalExercises)
    }

    @Test
    fun `sync accepts every result type the app sends and skips invalid ones`() = withServer { client ->
        val auth = client.register()
        val now = System.currentTimeMillis()
        val batch = listOf(
            ResultDto("a1", 101, "LESSON", 8, 8, 100, 60, now),
            ResultDto("a2", 151, "GRAMMAR", 7, 8, 90, 50, now),
            ResultDto("a3", null, "REVIEW", 5, 10, 50, 40, now),
            ResultDto("a4", null, "EXAM", 16, 18, 160, 70, now),
            ResultDto("a5", null, "PLACEMENT", 3, 6, 30, 90, now),
            ResultDto("bad1", null, "LESSON", 9, 8, 0, 0, now),
            ResultDto("bad2", null, "UNKNOWN", 1, 8, 10, 0, now),
            ResultDto("x".repeat(100), null, "LESSON", 1, 8, 10, 0, now),
            ResultDto("bad4", null, "LESSON", 1, 8, -10, 0, now),
        )
        // Тіло формується так само, як у застосунку: null-поля не надсилаються.
        val appJson = Json { explicitNulls = false }
        val resp = client.post("/api/progress/sync") {
            bearerAuth(auth.token)
            contentType(ContentType.Application.Json)
            setBody(appJson.encodeToString(SyncRequest(batch)))
        }
        assertEquals(HttpStatusCode.OK, resp.status)
        val body: SyncResponse = resp.body()
        assertEquals(5, body.accepted)
        assertEquals(4, body.rejected)
        val saved: List<ResultDto> = client.get("/api/progress/results") { bearerAuth(auth.token) }.body()
        assertEquals(setOf("a1", "a2", "a3", "a4", "a5"), saved.map { it.clientId }.toSet())
    }
}
