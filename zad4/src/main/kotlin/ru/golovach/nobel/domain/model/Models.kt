package ru.golovach.nobel.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class Laureate(
    val id: String,
    val fullName: String,
    val portion: String? = null,
    val motivation: String
)

@Serializable
data class NobelPrize(
    val awardYear: Int,
    val category: String,          // physics, chemistry, literature, peace, medicine, economics
    val categoryFullName: String,
    val prizeAmount: Long? = null,
    val laureates: List<Laureate>
)

data class User(val username: String, val passwordHash: String, val role: String)
