package ru.golovach.m6z2.domain.model

// Категории: код для API -> название
enum class Category(val code: String, val title: String) {
    PHYSICS("phy", "physics"), CHEMISTRY("che", "chemistry"), LITERATURE("lit", "literature"),
    PEACE("pea", "peace"), MEDICINE("med", "medicine"), ECONOMICS("eco", "economics");

    companion object {
        fun fromApiName(en: String?): String = when (en?.lowercase()) {
            "physics" -> "physics"; "chemistry" -> "chemistry"; "literature" -> "literature"
            "peace" -> "peace"; "physiology or medicine" -> "medicine"; "economic sciences" -> "economics"
            else -> en ?: "—"
        }
    }
}

data class Laureate(
    val id: String,
    val year: String,
    val category: String,
    val fullName: String,
    val motivation: String,
    val portion: String? = null
) {
    val shortMotivation: String get() = if (motivation.length > 100) motivation.take(100) + "…" else motivation
}

data class LaureateDetails(
    val laureate: Laureate,
    val country: String,
    val birthDate: String?,
    val portraitUrl: String?,
    val wikipedia: String?
)
