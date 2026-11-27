package ru.golovach.nobeldb.data.db

import com.zaxxer.hikari.HikariConfig
import com.zaxxer.hikari.HikariDataSource
import org.jetbrains.exposed.sql.Database
import org.jetbrains.exposed.sql.SchemaUtils
import org.jetbrains.exposed.sql.StdOutSqlLogger
import org.jetbrains.exposed.sql.addLogger
import org.jetbrains.exposed.sql.transactions.transaction
import org.slf4j.LoggerFactory
import java.io.File
import java.net.URI
import java.util.Properties

object DatabaseFactory {
    private val log = LoggerFactory.getLogger("Database")
    var description = ""; private set

    /**
     * Подключение к PostgreSQL на neon.tech.
     * Строка подключения берётся из переменной окружения DATABASE_URL или из файла db.properties
     * (ключ url=postgresql://user:password@host/dbname?sslmode=require). Файл НЕ коммитится в git.
     * Если строки нет — запасной вариант: H2 в памяти (для отладки без интернета).
     */
    fun init() {
        val props = Properties()
        listOf(File("db.properties"), File("zad5/db.properties")).firstOrNull { it.exists() }?.let { f ->
            f.inputStream().use { props.load(it) }
            log.info("Настройки БД прочитаны из ${f.absolutePath}")
        }
        val raw = System.getenv("DATABASE_URL") ?: props.getProperty("url")
        val cfg = HikariConfig().apply { maximumPoolSize = 5; isAutoCommit = false; transactionIsolation = "TRANSACTION_REPEATABLE_READ" }
        if (raw.isNullOrBlank()) {
            log.warn("DATABASE_URL не задан — используется H2 в памяти (данные пропадут после остановки)")
            cfg.jdbcUrl = "jdbc:h2:mem:nobel;MODE=PostgreSQL;DB_CLOSE_DELAY=-1"; cfg.driverClassName = "org.h2.Driver"
            description = "H2 (in-memory)"
        } else {
            val (jdbc, user, pass) = toJdbc(raw)
            cfg.jdbcUrl = jdbc; cfg.username = user; cfg.password = pass; cfg.driverClassName = "org.postgresql.Driver"
            description = "PostgreSQL " + jdbc.substringAfter("//").substringBefore("?")
        }
        Database.connect(HikariDataSource(cfg))
        log.info("Подключено к БД: $description")
        transaction {
            addLogger(StdOutSqlLogger)          // SQL-запросы создания таблиц видны в консоли
            SchemaUtils.create(Users, Prizes, Laureates, UserPrizes)
        }
    }

    // postgresql://user:pass@host/db?sslmode=require  ->  jdbc:postgresql://host/db?sslmode=require
    private fun toJdbc(url: String): Triple<String, String?, String?> {
        if (url.startsWith("jdbc:")) return Triple(url, null, null)
        val u = URI(url.replace("postgres://", "postgresql://"))
        val (user, pass) = (u.userInfo ?: ":").split(":", limit = 2).let { it[0] to it.getOrNull(1) }
        val query = u.query?.split("&")?.filterNot { it.startsWith("channel_binding") }?.joinToString("&")
        val jdbc = "jdbc:postgresql://${u.host}${if (u.port > 0) ":${u.port}" else ""}${u.path}" +
                (if (query.isNullOrBlank()) "?sslmode=require" else "?$query")
        return Triple(jdbc, user, pass)
    }
}
