package ru.golovach.nobeldb.data.repository

import org.jetbrains.exposed.sql.*
import org.jetbrains.exposed.sql.SqlExpressionBuilder.eq
import org.jetbrains.exposed.sql.transactions.transaction
import ru.golovach.nobeldb.data.db.*
import ru.golovach.nobeldb.domain.model.*
import ru.golovach.nobeldb.domain.repository.FavoritesRepository
import ru.golovach.nobeldb.domain.repository.PrizeRepository
import ru.golovach.nobeldb.domain.repository.UserRepository
import java.time.LocalDateTime

private fun ResultRow.toPrize() = Prize(
    this[Prizes.id], this[Prizes.awardYear], this[Prizes.category], this[Prizes.fullName],
    this[Prizes.motivation], this[Prizes.detailLink]
)

private fun ResultRow.toLaureate(withPrize: Boolean = false) = Laureate(
    id = this[Laureates.id], prizeId = this[Laureates.prizeId], nobelId = this[Laureates.nobelId],
    fullName = this[Laureates.fullName], portion = this[Laureates.portion], motivation = this[Laureates.motivation],
    portraitUrl = this[Laureates.portraitUrl], birthCountry = this[Laureates.birthCountry],
    awardYear = if (withPrize) this[Prizes.awardYear] else null,
    category = if (withPrize) this[Prizes.category] else null
)

class ExposedPrizeRepository : PrizeRepository {
    override fun count() = transaction { Prizes.selectAll().count() }

    override fun prizes(year: Int?, category: String?) = transaction {
        Prizes.selectAll().where {
            var c: Op<Boolean> = Op.TRUE
            if (year != null) c = c and (Prizes.awardYear eq year)
            if (category != null) c = c and (Prizes.category eq category)
            c
        }.orderBy(Prizes.awardYear to SortOrder.DESC, Prizes.category to SortOrder.ASC).map { it.toPrize() }
    }

    override fun prize(id: Int) = transaction {
        val p = Prizes.selectAll().where { Prizes.id eq id }.singleOrNull()?.toPrize() ?: return@transaction null
        PrizeWithLaureates(p, Laureates.selectAll().where { Laureates.prizeId eq id }.map { it.toLaureate() })
    }

    override fun laureates(year: Int?, category: String?) = transaction {
        (Laureates innerJoin Prizes).selectAll().where {
            var c: Op<Boolean> = Op.TRUE
            if (year != null) c = c and (Prizes.awardYear eq year)
            if (category != null) c = c and (Prizes.category eq category)
            c
        }.orderBy(Prizes.awardYear to SortOrder.DESC, Prizes.category to SortOrder.ASC, Laureates.id to SortOrder.ASC)
            .map { it.toLaureate(withPrize = true) }
    }

    override fun laureate(id: Int) = transaction {
        (Laureates innerJoin Prizes).selectAll().where { Laureates.id eq id }.singleOrNull()?.toLaureate(withPrize = true)
    }

    override fun saveAll(data: List<PrizeWithLaureates>) = transaction {
        addLogger(StdOutSqlLogger)
        UserPrizes.deleteAll(); Laureates.deleteAll(); Prizes.deleteAll()
        data.forEach { pw ->
            val prizeId = Prizes.insert {
                it[awardYear] = pw.prize.awardYear; it[category] = pw.prize.category
                it[fullName] = pw.prize.fullName; it[motivation] = pw.prize.motivation; it[detailLink] = pw.prize.detailLink
            } get Prizes.id
            Laureates.batchInsert(pw.laureates) { l ->
                this[Laureates.prizeId] = prizeId; this[Laureates.nobelId] = l.nobelId
                this[Laureates.fullName] = l.fullName; this[Laureates.portion] = l.portion
                this[Laureates.motivation] = l.motivation; this[Laureates.portraitUrl] = l.portraitUrl
                this[Laureates.birthCountry] = l.birthCountry
            }
        }
    }
}

class ExposedUserRepository : UserRepository {
    private fun ResultRow.toUser() = UserRecord(this[Users.id], this[Users.username], this[Users.passwordHash], this[Users.role])
    override fun find(username: String) = transaction { Users.selectAll().where { Users.username eq username }.singleOrNull()?.toUser() }
    override fun findById(id: Int) = transaction { Users.selectAll().where { Users.id eq id }.singleOrNull()?.toUser() }
    override fun create(username: String, passwordHash: String, role: String) = transaction {
        val id = Users.insert { it[Users.username] = username; it[Users.passwordHash] = passwordHash; it[Users.role] = role } get Users.id
        UserRecord(id, username, passwordHash, role)
    }
}

class ExposedFavoritesRepository : FavoritesRepository {
    override fun list(userId: Int) = transaction {
        (UserPrizes innerJoin Prizes).selectAll().where { UserPrizes.userId eq userId }
            .orderBy(UserPrizes.addedAt to SortOrder.DESC)
            .map { FavoritePrize(it.toPrize(), it[UserPrizes.addedAt].toString()) }
    }
    override fun count(userId: Int) = transaction { UserPrizes.selectAll().where { UserPrizes.userId eq userId }.count() }
    override fun add(userId: Int, prizeId: Int) = transaction {
        addLogger(StdOutSqlLogger)
        val exists = UserPrizes.selectAll().where { (UserPrizes.userId eq userId) and (UserPrizes.prizeId eq prizeId) }.count() > 0
        if (!exists) UserPrizes.insert { it[UserPrizes.userId] = userId; it[UserPrizes.prizeId] = prizeId; it[addedAt] = LocalDateTime.now() }
        !exists
    }
    override fun remove(userId: Int, prizeId: Int) = transaction {
        addLogger(StdOutSqlLogger)
        UserPrizes.deleteWhere { (UserPrizes.userId eq userId) and (UserPrizes.prizeId eq prizeId) } > 0
    }
}
