package ru.golovach.nobeldb.domain.usecase

import ru.golovach.nobeldb.domain.model.*
import ru.golovach.nobeldb.domain.repository.*
import ru.golovach.nobeldb.security.JwtService
import ru.golovach.nobeldb.security.Passwords

class LoginUseCase(private val users: UserRepository, private val jwt: JwtService) {
    operator fun invoke(username: String, password: String): String? {
        val u = users.find(username) ?: return null
        return if (Passwords.verify(password, u.passwordHash)) jwt.createToken(u.id, u.username, u.role) else null
    }
}

class RegisterUseCase(private val users: UserRepository) {
    operator fun invoke(username: String, password: String): UserRecord {
        require(username.length >= 3) { "Логин должен быть не короче 3 символов" }
        require(password.length >= 6) { "Пароль должен быть не короче 6 символов" }
        require(users.find(username) == null) { "Пользователь уже существует" }
        return users.create(username, Passwords.hash(password), "user")
    }
}

// кэш в БД + обновление из публичного API, если таблица пуста или запрошено обновление
class SyncPrizesUseCase(private val repo: PrizeRepository, private val source: NobelSource) {
    suspend operator fun invoke(force: Boolean = false, fromYear: Int = 2015, toYear: Int = 2024): Int {
        if (!force && repo.count() > 0) return 0
        val data = source.fetch(fromYear, toYear)
        repo.saveAll(data)
        return data.size
    }
}

class GetPrizesUseCase(private val repo: PrizeRepository) {
    operator fun invoke(year: Int?, category: String?) = repo.prizes(year, category?.lowercase())
}
class GetPrizeUseCase(private val repo: PrizeRepository) { operator fun invoke(id: Int) = repo.prize(id) }
class GetLaureatesUseCase(private val repo: PrizeRepository) {
    operator fun invoke(year: Int?, category: String?) = repo.laureates(year, category?.lowercase())
}
class GetLaureateUseCase(private val repo: PrizeRepository) { operator fun invoke(id: Int) = repo.laureate(id) }

class ProfileUseCase(private val users: UserRepository, private val favs: FavoritesRepository) {
    operator fun invoke(userId: Int): UserProfile? =
        users.findById(userId)?.let { UserProfile(it.id, it.username, it.role, favs.count(it.id)) }
}

class FavoritesUseCase(private val favs: FavoritesRepository, private val prizes: PrizeRepository) {
    fun list(userId: Int) = favs.list(userId)
    fun add(userId: Int, prizeId: Int): Boolean {
        require(prizes.prize(prizeId) != null) { "Премия с id=$prizeId не найдена" }
        return favs.add(userId, prizeId)
    }
    fun remove(userId: Int, prizeId: Int) = favs.remove(userId, prizeId)
}
