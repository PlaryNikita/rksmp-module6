package ru.golovach.m6z6.data.remote

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.request.*
import io.ktor.client.statement.HttpResponse
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

// Адрес собственного сервера из задания 5. 10.0.2.2 — это localhost компьютера, видимый из эмулятора
const val BASE_URL = "http://10.0.2.2:8090/"

@Serializable data class Credentials(val username: String, val password: String)
@Serializable data class TokenResponse(val token: String, val expiresInMinutes: Int = 30)
@Serializable data class MessageDto(val message: String)
@Serializable data class PrizeDto(val id: Int, val awardYear: Int, val category: String, val fullName: String,
                                  val motivation: String? = null, val detailLink: String? = null)
@Serializable data class LaureateDto(val id: Int, val prizeId: Int, val nobelId: String, val fullName: String,
                                     val portion: String? = null, val motivation: String, val portraitUrl: String? = null,
                                     val birthCountry: String? = null, val awardYear: Int? = null, val category: String? = null)
@Serializable data class FavoriteDto(val prize: PrizeDto, val addedAt: String)
@Serializable data class ProfileDto(val id: Int, val username: String, val role: String, val favoritesCount: Long)

class HttpError(val code: Int, message: String) : Exception(message)

class OwnServerApi(private val token: suspend () -> String?) {
    private val client = HttpClient(OkHttp) {
        install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) }
        install(HttpTimeout) { requestTimeoutMillis = 60_000 }   // первый запрос может заполнять БД
        defaultRequest { url(BASE_URL) }
    }

    private suspend fun HttpRequestBuilder.auth() { token()?.let { header(HttpHeaders.Authorization, "Bearer $it") } }

    private suspend fun check(r: HttpResponse): HttpResponse {
        if (r.status.value !in 200..299) {
            val msg = runCatching { r.body<MessageDto>().message }.getOrDefault("HTTP ${r.status.value}")
            throw HttpError(r.status.value, msg)
        }
        return r
    }

    suspend fun login(u: String, p: String): TokenResponse =
        check(client.post("login") { contentType(ContentType.Application.Json); setBody(Credentials(u, p)) }).body()

    suspend fun laureates(year: Int?, category: String?): List<LaureateDto> = check(client.get("laureates") {
        year?.let { parameter("year", it) }; category?.let { parameter("category", it) }
    }).body()

    suspend fun laureate(id: Int): LaureateDto = check(client.get("laureates/$id")).body()
    suspend fun profile(): ProfileDto = check(client.get("users/me") { auth() }).body()
    suspend fun favorites(): List<FavoriteDto> = check(client.get("users/me/prizes") { auth() }).body()
    suspend fun addFavorite(prizeId: Int) { check(client.post("users/me/prizes/$prizeId") { auth() }) }
    suspend fun removeFavorite(prizeId: Int) { check(client.delete("users/me/prizes/$prizeId") { auth() }) }
}
