package ru.golovach.nobeldb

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
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import org.slf4j.event.Level
import ru.golovach.nobeldb.data.db.DatabaseFactory
import ru.golovach.nobeldb.data.remote.NobelApiSource
import ru.golovach.nobeldb.data.repository.ExposedFavoritesRepository
import ru.golovach.nobeldb.data.repository.ExposedPrizeRepository
import ru.golovach.nobeldb.data.repository.ExposedUserRepository
import ru.golovach.nobeldb.domain.usecase.*
import ru.golovach.nobeldb.presentation.Message
import ru.golovach.nobeldb.presentation.UseCases
import ru.golovach.nobeldb.presentation.apiRoutes
import ru.golovach.nobeldb.security.JwtService
import ru.golovach.nobeldb.security.Passwords

fun main() {
    embeddedServer(Netty, port = 8090, host = "0.0.0.0", module = Application::module).start(wait = true)
}

fun Application.module() {
    DatabaseFactory.init()
    val jwt = JwtService()
    val prizeRepo = ExposedPrizeRepository()
    val userRepo = ExposedUserRepository()
    val favRepo = ExposedFavoritesRepository()
    val uc = UseCases(
        LoginUseCase(userRepo, jwt), RegisterUseCase(userRepo), SyncPrizesUseCase(prizeRepo, NobelApiSource()),
        GetPrizesUseCase(prizeRepo), GetPrizeUseCase(prizeRepo), GetLaureatesUseCase(prizeRepo), GetLaureateUseCase(prizeRepo),
        ProfileUseCase(userRepo, favRepo), FavoritesUseCase(favRepo, prizeRepo)
    )
    // тестовые пользователи
    if (userRepo.find("golovach") == null) userRepo.create("golovach", Passwords.hash("mirea2026"), "user")
    if (userRepo.find("admin") == null) userRepo.create("admin", Passwords.hash("admin123"), "admin")
    // первичное заполнение БД из публичного API в фоне
    launch { runCatching { uc.sync() }.onFailure { log.warn("Не удалось загрузить данные из Nobel API: ${it.message}") } }

    install(ContentNegotiation) { json(Json { prettyPrint = true; explicitNulls = false }) }
    install(CallLogging) {
        level = Level.INFO
        format { call -> "${call.request.httpMethod.value} ${call.request.path()} -> ${call.response.status()}" }
    }
    install(Authentication) {
        jwt("auth-jwt") {
            realm = "nobel-api"
            verifier(jwt.verifier)
            validate { cred -> if (cred.payload.getClaim("userId").asInt() != null) JWTPrincipal(cred.payload) else null }
            challenge { _, _ -> call.respond(HttpStatusCode.Unauthorized, Message("Нужен действующий JWT-токен")) }
        }
    }
    install(StatusPages) {
        exception<IllegalArgumentException> { call, e -> call.respond(HttpStatusCode.BadRequest, Message(e.message ?: "Неверный запрос")) }
        exception<NumberFormatException> { call, _ -> call.respond(HttpStatusCode.BadRequest, Message("id должен быть числом")) }
        exception<Throwable> { call, e -> call.respond(HttpStatusCode.InternalServerError, Message(e.message ?: "Ошибка сервера")) }
    }
    routing {
        get("/") { call.respondText("Nobel Prize API + PostgreSQL (задание 6.5). БД: ${DatabaseFactory.description}. Swagger UI: /swagger") }
        swaggerUI(path = "swagger", swaggerFile = "openapi/documentation.yaml")
        apiRoutes(uc)
    }
    log.info("Сервер запущен: http://localhost:8090 , Swagger UI: http://localhost:8090/swagger")
}
