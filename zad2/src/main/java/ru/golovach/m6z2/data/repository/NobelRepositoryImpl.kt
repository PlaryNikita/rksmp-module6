package ru.golovach.m6z2.data.repository

import ru.golovach.m6z2.data.remote.NobelApi
import ru.golovach.m6z2.data.remote.en
import ru.golovach.m6z2.domain.model.Category
import ru.golovach.m6z2.domain.model.Laureate
import ru.golovach.m6z2.domain.model.LaureateDetails
import ru.golovach.m6z2.domain.repository.NobelRepository

class NobelRepositoryImpl(private val api: NobelApi) : NobelRepository {
    private val cache = mutableListOf<Laureate>()

    override suspend fun getLaureates(year: Int?, categoryCode: String?): List<Laureate> {
        val prizes = api.prizes(year, categoryCode).nobelPrizes
        // одна премия может иметь несколько лауреатов — разворачиваем в плоский список
        val list = prizes.flatMap { p ->
            p.laureates.map { l ->
                Laureate(
                    id = l.id,
                    year = p.awardYear,
                    category = Category.fromApiName(p.category["en"]),
                    fullName = l.fullName?.get("en") ?: l.knownName?.get("en") ?: l.orgName?.get("en") ?: "—",
                    motivation = l.motivation?.get("en")?.trim('"') ?: "",
                    portion = l.portion
                )
            }
        }
        cache.clear(); cache.addAll(list)
        return list
    }

    override fun cached(id: String, year: String, category: String) =
        cache.firstOrNull { it.id == id && it.year == year && it.category == category }

    override suspend fun getDetails(laureate: Laureate): LaureateDetails {
        val d = api.laureate(laureate.id).firstOrNull()
        val place = d?.birth?.place ?: d?.founded?.place
        val country = place?.countryNow.en() ?: place?.country.en()
        val city = place?.city.en()
        return LaureateDetails(
            laureate = laureate,
            country = listOfNotNull(city, country).joinToString(", ").ifEmpty { "нет данных" },
            birthDate = d?.birth?.date ?: d?.founded?.date,
            portraitUrl = null,          // в ответе API 2.1 портрета нет
            wikipedia = d?.wikipedia?.english
        )
    }
}
