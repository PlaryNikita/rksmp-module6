package ru.golovach.m6z3.domain.usecase

import ru.golovach.m6z3.domain.repository.AuthRepository

class LoginUseCase(private val repo: AuthRepository) {
    suspend operator fun invoke(username: String, password: String) = repo.login(username.trim(), password)
}
class LogoutUseCase(private val repo: AuthRepository) { suspend operator fun invoke() = repo.logout() }
class CheckAuthUseCase(private val repo: AuthRepository) { suspend operator fun invoke() = repo.isLoggedIn() }
class GetUsersUseCase(private val repo: AuthRepository) { suspend operator fun invoke() = repo.getUsers() }
class GetUserUseCase(private val repo: AuthRepository) { suspend operator fun invoke(id: Int) = repo.getUser(id) }
