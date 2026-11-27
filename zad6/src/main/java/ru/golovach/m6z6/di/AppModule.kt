package ru.golovach.m6z6.di

import android.content.Context
import ru.golovach.m6z6.data.local.TokenStorage
import ru.golovach.m6z6.data.remote.OwnServerApi
import ru.golovach.m6z6.data.repository.NobelRepositoryImpl
import ru.golovach.m6z6.domain.repository.NobelRepository
import ru.golovach.m6z6.domain.usecase.*

object AppModule {
    lateinit var repo: NobelRepository; private set
    lateinit var login: LoginUseCase; lateinit var logout: LogoutUseCase
    lateinit var getLaureates: GetLaureatesUseCase; lateinit var getLaureate: GetLaureateUseCase
    lateinit var favorites: FavoritesUseCase

    fun init(ctx: Context) {
        if (::repo.isInitialized) return
        val storage = TokenStorage(ctx.applicationContext)
        repo = NobelRepositoryImpl(OwnServerApi { storage.get() }, storage)
        login = LoginUseCase(repo); logout = LogoutUseCase(repo)
        getLaureates = GetLaureatesUseCase(repo); getLaureate = GetLaureateUseCase(repo); favorites = FavoritesUseCase(repo)
    }
}
