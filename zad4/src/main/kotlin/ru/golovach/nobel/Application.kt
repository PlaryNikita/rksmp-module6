package ru.golovach.nobel

import io.ktor.http.HttpStatusCode
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.application.*
import io.ktor.server.auth.Authentication
import io.ktor.server.auth.jwt.JWTPrincipal
import io.ktor.server.auth.jwt.jwt
import io.ktor.server.engine.embeddedServer
import io.ktor.server.netty.Netty
import io.ktor.server.plugins.calllogging.CallLogging
import io.ktor.server.plugins.contentnegotiation.ContentNegotiation
import io.ktor.server.plugins.statuspages.StatusPages
import io.ktor.server.plugins.swagger.swaggerUI
import io.ktor.server.request.httpMethod
import io.ktor.server.request.path
import io.ktor.server.response.respond
import io.ktor.server.response.respondText
import io.ktor.server.routing.get
import io.ktor.server.routing.routing
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import org.slf4j.event.Level
import ru.golovach.nobel.data.InMemoryPrizeRepository
import ru.golovach.nobel.data.InMemoryUserRepository
import ru.golovach.nobel.domain.usecase.*
import ru.golovach.nobel.presentation.ErrorResponse
import ru.golovach.nobel.presentation.authRoutes
import ru.golovach.nobel.presentation.prizeRoutes
import ru.golovach.nobel.security.JwtService

fun main() {
    embeddedServer(Netty, port = 8090, host = "0.0.0.0", module = Application::module).start(wait = true)
}

fun Application.module() {
    // --- data / domain (Clean Architecture: зависимости собираются здесь) ---
    val jwt = JwtService()
    val prizeRepo = runBlocking { InMemoryPrizeRepository.load() }
    val userRepo = InMemoryUserRepository()
    val login = LoginUseCase(userRepo, jwt)

    install(ContentNegotiation) { json(Json { prettyPrint = true; explicitNulls = false }) }
    // логирование всех запросов в консоль
    install(CallLogging) {
        level = Level.INFO
        format { call -> "${call.request.httpMethod.value} ${call.request.path()} -> ${call.response.status()}" }
    }
    install(Authentication) {
        jwt("auth-jwt") {
            realm = "nobel-api"
            verifier(jwt.verifier)
            validate { cred -> if (cred.payload.getClaim("username").asString() != null) JWTPrincipal(cred.payload) else null }
            challenge { _, _ -> call.respond(HttpStatusCode.Unauthorized, ErrorResponse("Нужен действующий JWT-токен (Authorization: Bearer ...)")) }
        }
    }
    install(StatusPages) {
        exception<Throwable> { call, e -> call.respond(HttpStatusCode.BadRequest, ErrorResponse(e.message ?: "Ошибка запроса")) }
    }

    routing {
        get("/") { call.respondText("Nobel Prize API (задание 6.4). Документация: /swagger") }
        swaggerUI(path = "swagger", swaggerFile = "openapi/documentation.yaml")
        authRoutes(login)
        prizeRoutes(GetPrizesUseCase(prizeRepo), GetPrizeUseCase(prizeRepo), GetLaureatesUseCase(prizeRepo))
    }
    log.info("Сервер запущен: http://localhost:8090  (Swagger UI: http://localhost:8090/swagger)")
}
