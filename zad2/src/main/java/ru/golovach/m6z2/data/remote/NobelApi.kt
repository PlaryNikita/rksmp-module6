package ru.golovach.m6z2.data.remote

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json

// Сетевой слой на Ktor Client
class NobelApi {
    private val client = HttpClient(OkHttp) {
        install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true; isLenient = true }) }
        install(HttpTimeout) { requestTimeoutMillis = 20_000 }
        expectSuccess = true
    }

    suspend fun prizes(year: Int?, category: String?, limit: Int = 25, offset: Int = 0): PrizesResponse =
        client.get("https://api.nobelprize.org/2.1/nobelPrizes") {
            parameter("limit", limit)
            parameter("offset", offset)
            parameter("sort", "desc")
            year?.let { parameter("nobelPrizeYear", it) }
            category?.let { parameter("nobelPrizeCategory", it) }
        }.body()

    suspend fun laureate(id: String): List<LaureateDto> =
        client.get("https://api.nobelprize.org/2.1/laureate/$id").body()
}
