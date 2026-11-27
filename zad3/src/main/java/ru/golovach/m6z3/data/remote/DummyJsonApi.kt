package ru.golovach.m6z3.data.remote

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.request.*
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable data class LoginRequest(val username: String, val password: String, val expiresInMins: Int = 60)

@Serializable data class LoginResponse(
    val id: Int, val username: String, val firstName: String, val lastName: String,
    val email: String, val image: String? = null,
    val accessToken: String? = null, val token: String? = null
)

@Serializable data class UserDto(
    val id: Int, val firstName: String, val lastName: String, val username: String,
    val email: String, val image: String? = null, val phone: String? = null, val age: Int? = null,
    val company: CompanyDto? = null
)
@Serializable data class CompanyDto(val name: String? = null, val title: String? = null)
@Serializable data class UsersResponse(val users: List<UserDto>, val total: Int = 0)

class HttpError(val code: Int) : Exception("HTTP $code")

// Ktor Client. tokenProvider подставляет Authorization: Bearer <token> во все запросы
class DummyJsonApi(private val tokenProvider: suspend () -> String?) {
    private val client = HttpClient(OkHttp) {
        install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) }
        install(HttpTimeout) { requestTimeoutMillis = 15_000 }
        defaultRequest { url("https://dummyjson.com/") }
    }

    private suspend fun HttpRequestBuilder.auth() {
        tokenProvider()?.let { header(HttpHeaders.Authorization, "Bearer $it") }
    }

    suspend fun login(username: String, password: String): LoginResponse {
        val resp = client.post("auth/login") {
            contentType(ContentType.Application.Json)
            setBody(LoginRequest(username, password))
        }
        if (resp.status.value != 200) throw HttpError(resp.status.value)
        return resp.body()
    }

    suspend fun users(): UsersResponse {
        val resp = client.get("users") { auth(); parameter("limit", 30) }
        if (resp.status.value != 200) throw HttpError(resp.status.value)
        return resp.body()
    }

    suspend fun user(id: Int): UserDto {
        val resp = client.get("users/$id") { auth() }
        if (resp.status.value != 200) throw HttpError(resp.status.value)
        return resp.body()
    }
}
