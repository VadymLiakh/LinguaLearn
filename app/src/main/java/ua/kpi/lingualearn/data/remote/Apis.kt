package ua.kpi.lingualearn.data.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query
import ua.kpi.lingualearn.shared.AuthResponse
import ua.kpi.lingualearn.shared.CourseDto
import ua.kpi.lingualearn.shared.GrammarTopicDto
import ua.kpi.lingualearn.shared.LessonDto
import ua.kpi.lingualearn.shared.LoginRequest
import ua.kpi.lingualearn.shared.PlacementQuestionDto
import ua.kpi.lingualearn.shared.RegisterRequest
import ua.kpi.lingualearn.shared.ResultDto
import ua.kpi.lingualearn.shared.StatsDto
import ua.kpi.lingualearn.shared.SyncRequest
import ua.kpi.lingualearn.shared.SyncResponse
import ua.kpi.lingualearn.shared.UserDto

/** REST API власного сервера LinguaLearn (Ktor). */
interface LinguaApi {
    @GET("health") suspend fun health(): Map<String, String>

    @POST("api/auth/register") suspend fun register(@Body body: RegisterRequest): AuthResponse
    @POST("api/auth/login") suspend fun login(@Body body: LoginRequest): AuthResponse
    @GET("api/me") suspend fun me(): UserDto

    @GET("api/courses") suspend fun courses(): List<CourseDto>
    @GET("api/courses/{code}/lessons") suspend fun lessons(@Path("code") code: String, @Query("words") words: Boolean = true): List<LessonDto>
    @GET("api/courses/{code}/grammar") suspend fun grammar(@Path("code") code: String): List<GrammarTopicDto>
    @GET("api/grammar/{id}") suspend fun grammarTopic(@Path("id") id: Long): GrammarTopicDto
    @GET("api/courses/{code}/placement") suspend fun placement(@Path("code") code: String): List<PlacementQuestionDto>

    @POST("api/progress/sync") suspend fun sync(@Body body: SyncRequest): SyncResponse
    @GET("api/progress/results") suspend fun results(): List<ResultDto>
    @GET("api/progress/stats") suspend fun stats(@Query("tz") tzOffsetMinutes: Int, @Query("days") days: Int = 7): StatsDto
}

/** MyMemory Translation API (безкоштовний, без ключа): https://mymemory.translated.net/doc/spec.php */
interface MyMemoryApi {
    @GET("get")
    suspend fun translate(@Query("q") text: String, @Query("langpair") langPair: String): MyMemoryResponse
}

@Serializable
data class MyMemoryResponse(
    val responseData: MyMemoryData,
    val responseStatus: Int = 200,
    val matches: List<MyMemoryMatch> = emptyList(),
)

@Serializable
data class MyMemoryData(val translatedText: String, val match: Double = 0.0)

@Serializable
data class MyMemoryMatch(val translation: String = "", val quality: JsonElement? = null, val match: Double = 0.0)

/** Free Dictionary API: https://dictionaryapi.dev — транскрипція, частини мови, визначення англійських слів. */
interface DictionaryApi {
    @GET("api/v2/entries/en/{word}")
    suspend fun lookup(@Path("word") word: String): List<DictionaryEntry>
}

@Serializable
data class DictionaryEntry(
    val word: String,
    val phonetic: String? = null,
    val phonetics: List<Phonetic> = emptyList(),
    val meanings: List<Meaning> = emptyList(),
)

@Serializable
data class Phonetic(val text: String? = null, val audio: String? = null)

@Serializable
data class Meaning(
    val partOfSpeech: String,
    val definitions: List<Definition> = emptyList(),
    val synonyms: List<String> = emptyList(),
)

@Serializable
data class Definition(
    val definition: String,
    val example: String? = null,
    @SerialName("synonyms") val synonyms: List<String> = emptyList(),
)
