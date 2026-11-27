package ru.golovach.nobel.domain.usecase

import ru.golovach.nobel.domain.model.Laureate
import ru.golovach.nobel.domain.model.NobelPrize
import ru.golovach.nobel.domain.repository.PrizeRepository
import ru.golovach.nobel.domain.repository.UserRepository
import ru.golovach.nobel.security.JwtService
import ru.golovach.nobel.security.Passwords

class LoginUseCase(private val users: UserRepository, private val jwt: JwtService) {
    operator fun invoke(username: String, password: String): String? {
        val u = users.find(username) ?: return null
        if (!Passwords.verify(password, u.passwordHash)) return null
        return jwt.createToken(u.username, u.role)
    }
}

class GetPrizesUseCase(private val repo: PrizeRepository) {
    operator fun invoke(): List<NobelPrize> = repo.all().sortedWith(compareByDescending<NobelPrize> { it.awardYear }.thenBy { it.category })
}

class GetPrizeUseCase(private val repo: PrizeRepository) {
    operator fun invoke(year: Int, category: String): NobelPrize? = repo.find(year, category.lowercase())
}

class GetLaureatesUseCase(private val repo: PrizeRepository) {
    operator fun invoke(year: Int, category: String): List<Laureate>? = repo.find(year, category.lowercase())?.laureates
}
