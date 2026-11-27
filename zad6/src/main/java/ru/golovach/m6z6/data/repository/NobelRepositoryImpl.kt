package ru.golovach.m6z6.data.repository

import ru.golovach.m6z6.data.local.TokenStorage
import ru.golovach.m6z6.data.remote.LaureateDto
import ru.golovach.m6z6.data.remote.OwnServerApi
import ru.golovach.m6z6.domain.model.FavoritePrize
import ru.golovach.m6z6.domain.model.Laureate
import ru.golovach.m6z6.domain.repository.NobelRepository

private fun LaureateDto.toDomain() = Laureate(id, prizeId, awardYear ?: 0, category ?: "", fullName, motivation, portion, birthCountry, portraitUrl)

class NobelRepositoryImpl(private val api: OwnServerApi, private val storage: TokenStorage) : NobelRepository {
    override suspend fun isLoggedIn() = storage.get() != null
    override suspend fun login(username: String, password: String) = storage.save(api.login(username, password).token)
    override suspend fun logout() = storage.clear()
    override suspend fun username() = api.profile().username
    override suspend fun laureates(year: Int?, category: String?) = api.laureates(year, category).map { it.toDomain() }
    override suspend fun laureate(id: Int) = api.laureate(id).toDomain()
    override suspend fun favorites() = api.favorites().map {
        FavoritePrize(it.prize.id, it.prize.awardYear, it.prize.category, it.prize.fullName, it.addedAt.replace('T', ' ').take(16))
    }
    override suspend fun setFavorite(prizeId: Int, favorite: Boolean) =
        if (favorite) api.addFavorite(prizeId) else api.removeFavorite(prizeId)
}
