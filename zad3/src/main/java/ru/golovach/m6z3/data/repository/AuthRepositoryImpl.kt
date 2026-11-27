package ru.golovach.m6z3.data.repository

import ru.golovach.m6z3.data.local.TokenStorage
import ru.golovach.m6z3.data.remote.DummyJsonApi
import ru.golovach.m6z3.data.remote.UserDto
import ru.golovach.m6z3.domain.model.User
import ru.golovach.m6z3.domain.repository.AuthRepository

private fun UserDto.toDomain() = User(id, firstName, lastName, username, email, image, phone, age,
    company?.let { listOfNotNull(it.title, it.name).joinToString(", ") })

class AuthRepositoryImpl(private val api: DummyJsonApi, private val storage: TokenStorage) : AuthRepository {
    override suspend fun isLoggedIn() = storage.get() != null

    override suspend fun login(username: String, password: String): User {
        val r = api.login(username, password)
        val token = r.accessToken ?: r.token ?: error("Сервер не вернул токен")
        storage.save(token)                              // сохраняем токен после успешного входа
        return User(r.id, r.firstName, r.lastName, r.username, r.email, r.image)
    }

    override suspend fun logout() = storage.clear()      // выход — удаление токена
    override suspend fun getUsers() = api.users().users.map { it.toDomain() }
    override suspend fun getUser(id: Int) = api.user(id).toDomain()
}
