package ru.golovach.m6z2.di

import ru.golovach.m6z2.data.remote.NobelApi
import ru.golovach.m6z2.data.repository.NobelRepositoryImpl
import ru.golovach.m6z2.domain.usecase.GetLaureateDetailsUseCase
import ru.golovach.m6z2.domain.usecase.GetLaureatesUseCase

object AppModule {
    private val repository = NobelRepositoryImpl(NobelApi())
    val getLaureates = GetLaureatesUseCase(repository)
    val getDetails = GetLaureateDetailsUseCase(repository)
}
