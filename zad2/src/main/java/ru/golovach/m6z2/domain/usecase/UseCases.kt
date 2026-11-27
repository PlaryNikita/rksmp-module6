package ru.golovach.m6z2.domain.usecase

import ru.golovach.m6z2.domain.model.Laureate
import ru.golovach.m6z2.domain.repository.NobelRepository

class GetLaureatesUseCase(private val repo: NobelRepository) {
    suspend operator fun invoke(year: Int?, categoryCode: String?) = repo.getLaureates(year, categoryCode)
}

class GetLaureateDetailsUseCase(private val repo: NobelRepository) {
    suspend operator fun invoke(id: String, year: String, category: String) =
        repo.cached(id, year, category)?.let { repo.getDetails(it) } ?: error("Лауреат не найден")
}
