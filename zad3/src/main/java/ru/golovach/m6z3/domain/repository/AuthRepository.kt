package ru.golovach.m6z3.domain.repository

import ru.golovach.m6z3.domain.model.User

interface AuthRepository {
    suspend fun isLoggedIn(): Boolean
    suspend fun login(username: String, password: String): User
    suspend fun logout()
    suspend fun getUsers(): List<User>
    suspend fun getUser(id: Int): User
}
