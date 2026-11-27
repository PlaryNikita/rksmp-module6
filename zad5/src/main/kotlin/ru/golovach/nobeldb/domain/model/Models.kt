package ru.golovach.nobeldb.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class Prize(
    val id: Int,
    val awardYear: Int,
    val category: String,
    val fullName: String,          // полное название премии
    val motivation: String? = null,
    val detailLink: String? = null
)

@Serializable
data class Laureate(
    val id: Int,
    val prizeId: Int,
    val nobelId: String,
    val fullName: String,
    val portion: String? = null,
    val motivation: String,
    val portraitUrl: String? = null,
    val birthCountry: String? = null,
    // поля премии — чтобы клиенту не делать лишний запрос
    val awardYear: Int? = null,
    val category: String? = null
)

@Serializable
data class PrizeWithLaureates(val prize: Prize, val laureates: List<Laureate>)

@Serializable
data class UserProfile(val id: Int, val username: String, val role: String, val favoritesCount: Long)

@Serializable
data class FavoritePrize(val prize: Prize, val addedAt: String)

data class UserRecord(val id: Int, val username: String, val passwordHash: String, val role: String)
