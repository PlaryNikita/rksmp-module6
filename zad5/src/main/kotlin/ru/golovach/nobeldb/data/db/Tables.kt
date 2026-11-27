package ru.golovach.nobeldb.data.db

import org.jetbrains.exposed.sql.ReferenceOption
import org.jetbrains.exposed.sql.Table
import org.jetbrains.exposed.sql.javatime.datetime

// Таблицы PostgreSQL (рекомендованная схема из задания)
object Users : Table("users") {
    val id = integer("id").autoIncrement()
    val username = varchar("username", 64).uniqueIndex()
    val passwordHash = varchar("password_hash", 256)
    val role = varchar("role", 16).default("user")
    override val primaryKey = PrimaryKey(id)
}

object Prizes : Table("prizes") {
    val id = integer("id").autoIncrement()
    val awardYear = integer("award_year")
    val category = varchar("category", 32)
    val fullName = varchar("full_name", 256)
    val motivation = text("motivation").nullable()
    val detailLink = varchar("detail_link", 512).nullable()
    override val primaryKey = PrimaryKey(id)
    init { uniqueIndex(awardYear, category) }
}

object Laureates : Table("laureates") {
    val id = integer("id").autoIncrement()
    val prizeId = integer("prize_id").references(Prizes.id, onDelete = ReferenceOption.CASCADE)
    val nobelId = varchar("nobel_id", 16)
    val fullName = varchar("full_name", 256)
    val portion = varchar("portion", 8).nullable()
    val motivation = text("motivation")
    val portraitUrl = varchar("portrait_url", 512).nullable()
    val birthCountry = varchar("birth_country", 128).nullable()
    override val primaryKey = PrimaryKey(id)
}

object UserPrizes : Table("user_prizes") {
    val userId = integer("user_id").references(Users.id, onDelete = ReferenceOption.CASCADE)
    val prizeId = integer("prize_id").references(Prizes.id, onDelete = ReferenceOption.CASCADE)
    val addedAt = datetime("added_at")
    override val primaryKey = PrimaryKey(userId, prizeId)
}
