package ru.golovach.nobeldb.presentation

import io.ktor.http.HttpStatusCode
import io.ktor.server.application.ApplicationCall
import io.ktor.server.auth.authenticate
import io.ktor.server.auth.jwt.JWTPrincipal
import io.ktor.server.auth.principal
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.*
import kotlinx.serialization.Serializable
import ru.golovach.nobeldb.domain.usecase.*

@Serializable data class Credentials(val username: String, val password: String)
@Serializable data class TokenResponse(val token: String, val expiresInMinutes: Int = 30)
@Serializable data class Message(val message: String)

private fun ApplicationCall.userId(): Int = principal<JWTPrincipal>()!!.payload.getClaim("userId").asInt()

class UseCases(
    val login: LoginUseCase, val register: RegisterUseCase, val sync: SyncPrizesUseCase,
    val prizes: GetPrizesUseCase, val prize: GetPrizeUseCase,
    val laureates: GetLaureatesUseCase, val laureate: GetLaureateUseCase,
    val profile: ProfileUseCase, val favorites: FavoritesUseCase
)

fun Route.apiRoutes(uc: UseCases) {
    // ---------- открытые ----------
    post("/login") {
        val c = call.receive<Credentials>()
        val token = uc.login(c.username, c.password)
            ?: return@post call.respond(HttpStatusCode.Unauthorized, Message("Неверный логин или пароль"))
        call.respond(TokenResponse(token))
    }
    post("/register") {
        val c = call.receive<Credentials>()
        val u = uc.register(c.username, c.password)
        call.respond(HttpStatusCode.Created, Message("Пользователь ${u.username} создан (id=${u.id})"))
    }
    get("/prizes") {
        // кэш в БД + обновление из API (?refresh=true — принудительно)
        uc.sync(force = call.request.queryParameters["refresh"] == "true")
        call.respond(uc.prizes(call.request.queryParameters["year"]?.toIntOrNull(), call.request.queryParameters["category"]))
    }
    get("/prizes/{id}") {
        val id = call.parameters["id"]!!.toInt()
        call.respond(uc.prize(id) ?: return@get call.respond(HttpStatusCode.NotFound, Message("Премия не найдена")))
    }
    get("/laureates") {
        uc.sync()
        call.respond(uc.laureates(call.request.queryParameters["year"]?.toIntOrNull(), call.request.queryParameters["category"]))
    }
    get("/laureates/{id}") {
        val id = call.parameters["id"]!!.toInt()
        call.respond(uc.laureate(id) ?: return@get call.respond(HttpStatusCode.NotFound, Message("Лауреат не найден")))
    }

    // ---------- защищённые (JWT) ----------
    authenticate("auth-jwt") {
        get("/users/me") {
            call.respond(uc.profile(call.userId()) ?: return@get call.respond(HttpStatusCode.NotFound, Message("Пользователь не найден")))
        }
        get("/users/me/prizes") { call.respond(uc.favorites.list(call.userId())) }
        post("/users/me/prizes/{prizeId}") {
            val added = uc.favorites.add(call.userId(), call.parameters["prizeId"]!!.toInt())
            call.respond(if (added) HttpStatusCode.Created else HttpStatusCode.OK,
                Message(if (added) "Премия добавлена в избранное" else "Премия уже в избранном"))
        }
        delete("/users/me/prizes/{prizeId}") {
            val removed = uc.favorites.remove(call.userId(), call.parameters["prizeId"]!!.toInt())
            if (removed) call.respond(Message("Премия удалена из избранного"))
            else call.respond(HttpStatusCode.NotFound, Message("Этой премии нет в избранном"))
        }
    }
}
