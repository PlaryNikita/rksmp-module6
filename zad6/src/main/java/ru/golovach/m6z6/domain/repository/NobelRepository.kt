package ru.golovach.m6z6.domain.repository

import ru.golovach.m6z6.domain.model.FavoritePrize
import ru.golovach.m6z6.domain.model.Laureate

interface NobelRepository {
    suspend fun isLoggedIn(): Boolean
    suspend fun login(username: String, password: String)
    suspend fun logout()
    suspend fun username(): String
    suspend fun laureates(year: Int?, category: String?): List<Laureate>
    suspend fun laureate(id: Int): Laureate
    suspend fun favorites(): List<FavoritePrize>
    suspend fun setFavorite(prizeId: Int, favorite: Boolean)
}
