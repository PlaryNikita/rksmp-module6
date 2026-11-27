package ru.golovach.nobel.domain.repository

import ru.golovach.nobel.domain.model.NobelPrize
import ru.golovach.nobel.domain.model.User

interface PrizeRepository {
    fun all(): List<NobelPrize>
    fun find(year: Int, category: String): NobelPrize?
}

interface UserRepository {
    fun find(username: String): User?
}
