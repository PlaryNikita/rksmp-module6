package ru.golovach.nobel.presentation

import io.ktor.http.HttpStatusCode
import io.ktor.server.auth.authenticate
import io.ktor.server.auth.jwt.JWTPrincipal
import io.ktor.server.auth.principal
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.*
import kotlinx.serialization.Serializable
import ru.golovach.nobel.domain.usecase.GetLaureatesUseCase
import ru.golovach.nobel.domain.usecase.GetPrizeUseCase
import ru.golovach.nobel.domain.usecase.GetPrizesUseCase
import ru.golovach.nobel.domain.usecase.LoginUseCase

@Serializable data class LoginRequest(val username: String, val password: String)
@Serializable data class TokenResponse(val token: String, val expiresInMinutes: Int = 30)
@Serializable data class ErrorResponse(val error: String)
@Serializable data class PrizeShort(val awardYear: Int, val category: String, val categoryFullName: String, val laureatesCount: Int)

fun Route.authRoutes(login: LoginUseCase) {
    post("/auth/login") {
        val req = call.receive<LoginRequest>()
        val token = login(req.username, req.password)
            ?: return@post call.respond(HttpStatusCode.Unauthorized, ErrorResponse("Неверный логин или пароль"))
        call.respond(TokenResponse(token))
    }
}

fun Route.prizeRoutes(getPrizes: GetPrizesUseCase, getPrize: GetPrizeUseCase, getLaureates: GetLaureatesUseCase) {
    authenticate("auth-jwt") {                       // все маршруты ниже — защищённые
        get("/prizes") {
            val user = call.principal<JWTPrincipal>()?.payload?.getClaim("username")?.asString()
            call.response.headers.append("X-User", user ?: "")
            call.respond(getPrizes().map { PrizeShort(it.awardYear, it.category, it.categoryFullName, it.laureates.size) })
        }
        get("/prizes/{year}/{category}") {
            val year = call.parameters["year"]?.toIntOrNull()
                ?: return@get call.respond(HttpStatusCode.BadRequest, ErrorResponse("Год должен быть числом"))
            val prize = getPrize(year, call.parameters["category"]!!)
                ?: return@get call.respond(HttpStatusCode.NotFound, ErrorResponse("Премия не найдена"))
            call.respond(prize)
        }
        get("/prizes/{year}/{category}/laureates") {
            val year = call.parameters["year"]?.toIntOrNull()
                ?: return@get call.respond(HttpStatusCode.BadRequest, ErrorResponse("Год должен быть числом"))
            val list = getLaureates(year, call.parameters["category"]!!)
                ?: return@get call.respond(HttpStatusCode.NotFound, ErrorResponse("Премия не найдена"))
            call.respond(list)
        }
    }
}
