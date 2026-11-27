package ru.golovach.m6z2.data.remote

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive

/** Английское название из словаря переводов (игнорируя служебные массивы). */
fun Map<String, JsonElement>?.en(): String? = (this?.get("en") as? JsonPrimitive)?.content

// DTO официального API https://api.nobelprize.org/2.1
@Serializable
data class PrizesResponse(val nobelPrizes: List<PrizeDto> = emptyList(), val meta: MetaDto? = null)

@Serializable
data class MetaDto(val offset: Int = 0, val limit: Int = 0, val count: Int = 0)

@Serializable
data class PrizeDto(
    val awardYear: String,
    val category: Map<String, String> = emptyMap(),
    val laureates: List<PrizeLaureateDto> = emptyList()
)

@Serializable
data class PrizeLaureateDto(
    val id: String,
    val knownName: Map<String, String>? = null,
    val fullName: Map<String, String>? = null,
    val orgName: Map<String, String>? = null,
    val portion: String? = null,
    val motivation: Map<String, String>? = null
)

@Serializable
data class LaureateDto(
    val id: String,
    val fullName: Map<String, String>? = null,
    val orgName: Map<String, String>? = null,
    val birth: EventDto? = null,
    val founded: EventDto? = null,
    val wikipedia: WikiDto? = null
)

@Serializable
data class EventDto(val date: String? = null, val place: PlaceDto? = null)

@Serializable
data class PlaceDto(
    // в city/country/countryNow кроме переводов приходит массив "sameAs",
    // поэтому значения храним как JsonElement и берём только строковые
    val city: Map<String, JsonElement>? = null,
    val country: Map<String, JsonElement>? = null,
    val countryNow: Map<String, JsonElement>? = null
)

@Serializable
data class WikiDto(val english: String? = null)
