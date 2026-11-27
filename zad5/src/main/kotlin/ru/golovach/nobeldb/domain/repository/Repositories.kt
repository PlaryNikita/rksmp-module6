package ru.golovach.nobeldb.domain.repository

import ru.golovach.nobeldb.domain.model.*

interface PrizeRepository {
    fun count(): Long
    fun prizes(year: Int?, category: String?): List<Prize>
    fun prize(id: Int): PrizeWithLaureates?
    fun laureates(year: Int?, category: String?): List<Laureate>
    fun laureate(id: Int): Laureate?
    fun saveAll(data: List<PrizeWithLaureates>)
}

interface UserRepository {
    fun find(username: String): UserRecord?
    fun findById(id: Int): UserRecord?
    fun create(username: String, passwordHash: String, role: String): UserRecord
}

interface FavoritesRepository {
    fun list(userId: Int): List<FavoritePrize>
    fun count(userId: Int): Long
    fun add(userId: Int, prizeId: Int): Boolean
    fun remove(userId: Int, prizeId: Int): Boolean
}

// источник данных — публичный Nobel Prize API
interface NobelSource {
    suspend fun fetch(fromYear: Int, toYear: Int): List<PrizeWithLaureates>
}
