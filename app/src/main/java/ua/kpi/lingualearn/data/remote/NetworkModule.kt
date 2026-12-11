package ua.kpi.lingualearn.data.remote

import kotlinx.serialization.json.Json
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import ua.kpi.lingualearn.BuildConfig
import ua.kpi.lingualearn.shared.ErrorResponse
import java.io.IOException
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference

/**
 * Налаштування мережевого шару (Retrofit + OkHttp).
 * Адреса сервера і токен зберігаються в AtomicReference і підставляються інтерсепторами,
 * тому їх можна змінити в налаштуваннях без перестворення клієнта.
 */
class NetworkModule {

    val json = Json { ignoreUnknownKeys = true; coerceInputValues = true; explicitNulls = false }

    val serverUrl = AtomicReference("http://10.0.2.2:8080/")
    val token = AtomicReference<String?>(null)

    private val logging = HttpLoggingInterceptor().apply {
        level = if (BuildConfig.DEBUG) HttpLoggingInterceptor.Level.BASIC else HttpLoggingInterceptor.Level.NONE
    }

    /** Підміняє схему/хост/порт запиту на поточну адресу сервера з налаштувань. */
    private val hostInterceptor = Interceptor { chain ->
        val request = chain.request()
        val target = serverUrl.get().toHttpUrlOrNull()
        if (target == null) chain.proceed(request) else {
            val newUrl = request.url.newBuilder()
                .scheme(target.scheme)
                .host(target.host)
                .port(target.port)
                .build()
            chain.proceed(request.newBuilder().url(newUrl).build())
        }
    }

    private val authInterceptor = Interceptor { chain ->
        val t = token.get()
        val request = if (t.isNullOrBlank()) chain.request()
        else chain.request().newBuilder().header("Authorization", "Bearer $t").build()
        chain.proceed(request)
    }

    private fun client(vararg interceptors: Interceptor) = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .apply { interceptors.forEach { addInterceptor(it) } }
        .addInterceptor(logging)
        .build()

    private fun retrofit(baseUrl: String, client: OkHttpClient): Retrofit = Retrofit.Builder()
        .baseUrl(baseUrl)
        .client(client)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()

    val linguaApi: LinguaApi =
        retrofit("http://localhost/", client(hostInterceptor, authInterceptor)).create(LinguaApi::class.java)

    val myMemoryApi: MyMemoryApi =
        retrofit("https://api.mymemory.translated.net/", client()).create(MyMemoryApi::class.java)

    val dictionaryApi: DictionaryApi =
        retrofit("https://api.dictionaryapi.dev/", client()).create(DictionaryApi::class.java)

    /** Людино-зрозумілий текст помилки мережевого запиту. */
    fun describe(e: Throwable): String = when (e) {
        is HttpException -> {
            val body = runCatching { e.response()?.errorBody()?.string() }.getOrNull()
            val parsed = body?.let { runCatching { json.decodeFromString(ErrorResponse.serializer(), it).error }.getOrNull() }
            parsed ?: "Помилка сервера (${e.code()})"
        }
        is IOException -> "Немає з'єднання з сервером. Перевірте, чи він запущений, і адресу в налаштуваннях"
        else -> e.message ?: "Невідома помилка"
    }
}
