package ru.golovach.m6z2.domain.repository

import ru.golovach.m6z2.domain.model.Laureate
import ru.golovach.m6z2.domain.model.LaureateDetails

interface NobelRepository {
    suspend fun getLaureates(year: Int?, categoryCode: String?): List<Laureate>
    suspend fun getDetails(laureate: Laureate): LaureateDetails
    fun cached(id: String, year: String, category: String): Laureate?
}
