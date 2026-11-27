package ru.golovach.m6z6.domain.model

enum class Category(val code: String) { physics("physics"), chemistry("chemistry"), literature("literature"),
    peace("peace"), medicine("medicine"), economics("economics") }

data class Laureate(
    val id: Int, val prizeId: Int, val year: Int, val category: String, val fullName: String,
    val motivation: String, val portion: String?, val country: String?, val portraitUrl: String?
) {
    val shortMotivation get() = if (motivation.length > 100) motivation.take(100) + "…" else motivation
}

data class FavoritePrize(val prizeId: Int, val year: Int, val category: String, val title: String, val addedAt: String)
