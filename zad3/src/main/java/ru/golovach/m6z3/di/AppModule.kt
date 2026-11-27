package ru.golovach.m6z3.di

import android.content.Context
import ru.golovach.m6z3.data.local.TokenStorage
import ru.golovach.m6z3.data.remote.DummyJsonApi
import ru.golovach.m6z3.data.repository.AuthRepositoryImpl
import ru.golovach.m6z3.domain.usecase.*

object AppModule {
    lateinit var tokenStorage: TokenStorage
    private lateinit var repo: AuthRepositoryImpl
    lateinit var login: LoginUseCase; lateinit var logout: LogoutUseCase; lateinit var checkAuth: CheckAuthUseCase
    lateinit var getUsers: GetUsersUseCase; lateinit var getUser: GetUserUseCase

    fun init(ctx: Context) {
        if (::repo.isInitialized) return
        tokenStorage = TokenStorage(ctx.applicationContext)
        repo = AuthRepositoryImpl(DummyJsonApi { tokenStorage.get() }, tokenStorage)
        login = LoginUseCase(repo); logout = LogoutUseCase(repo); checkAuth = CheckAuthUseCase(repo)
        getUsers = GetUsersUseCase(repo); getUser = GetUserUseCase(repo)
    }
}
