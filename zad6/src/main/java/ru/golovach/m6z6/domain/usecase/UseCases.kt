package ru.golovach.m6z6.domain.usecase

import ru.golovach.m6z6.domain.repository.NobelRepository

class LoginUseCase(private val r: NobelRepository) { suspend operator fun invoke(u: String, p: String) = r.login(u.trim(), p) }
class LogoutUseCase(private val r: NobelRepository) { suspend operator fun invoke() = r.logout() }
class GetLaureatesUseCase(private val r: NobelRepository) { suspend operator fun invoke(y: Int?, c: String?) = r.laureates(y, c) }
class GetLaureateUseCase(private val r: NobelRepository) { suspend operator fun invoke(id: Int) = r.laureate(id) }
class FavoritesUseCase(private val r: NobelRepository) {
    suspend fun list() = r.favorites()
    suspend fun set(prizeId: Int, fav: Boolean) = r.setFavorite(prizeId, fav)
}
