package ru.golovach.nobel.data

import io.ktor.client.HttpClient
import io.ktor.client.engine.cio.CIO
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.statement.bodyAsText
import kotlinx.serialization.json.*
import org.slf4j.LoggerFactory
import ru.golovach.nobel.domain.model.Laureate
import ru.golovach.nobel.domain.model.NobelPrize
import ru.golovach.nobel.domain.model.User
import ru.golovach.nobel.domain.repository.PrizeRepository
import ru.golovach.nobel.domain.repository.UserRepository
import ru.golovach.nobel.security.Passwords

fun categoryCode(en: String?): String = when (en?.lowercase()) {
    "physics" -> "physics"; "chemistry" -> "chemistry"; "literature" -> "literature"; "peace" -> "peace"
    "physiology or medicine" -> "medicine"; "economic sciences" -> "economics"; else -> en?.lowercase() ?: "unknown"
}

// Данные хранятся в памяти: List<NobelPrize>
class InMemoryPrizeRepository(private val prizes: List<NobelPrize>) : PrizeRepository {
    override fun all() = prizes
    override fun find(year: Int, category: String) = prizes.firstOrNull { it.awardYear == year && it.category == category }

    companion object {
        private val log = LoggerFactory.getLogger("PrizeLoader")

        // При старте один раз загружаем данные из публичного Nobel Prize API; без сети — встроенный набор
        suspend fun load(fromYear: Int = 2019, toYear: Int = 2024): InMemoryPrizeRepository {
            return try {
                HttpClient(CIO).use { client ->
                    val text = client.get("https://api.nobelprize.org/2.1/nobelPrizes") {
                        parameter("nobelPrizeYear", fromYear); parameter("yearTo", toYear); parameter("limit", 100)
                    }.bodyAsText()
                    val list = parse(Json.parseToJsonElement(text).jsonObject["nobelPrizes"]!!.jsonArray)
                    log.info("Загружено премий из api.nobelprize.org: ${list.size}")
                    InMemoryPrizeRepository(list)
                }
            } catch (e: Exception) {
                log.warn("Nobel API недоступен (${e.message}), используется встроенный набор данных")
                InMemoryPrizeRepository(SeedData.prizes)
            }
        }

        fun parse(arr: JsonArray): List<NobelPrize> = arr.map { el ->
            val p = el.jsonObject
            NobelPrize(
                awardYear = p["awardYear"]!!.jsonPrimitive.int,
                category = categoryCode(p["category"]?.jsonObject?.get("en")?.jsonPrimitive?.content),
                categoryFullName = p["categoryFullName"]?.jsonObject?.get("en")?.jsonPrimitive?.content ?: "",
                prizeAmount = p["prizeAmount"]?.jsonPrimitive?.longOrNull,
                laureates = p["laureates"]?.jsonArray?.map { l ->
                    val o = l.jsonObject
                    fun name(k: String) = o[k]?.jsonObject?.get("en")?.jsonPrimitive?.content
                    Laureate(
                        id = o["id"]!!.jsonPrimitive.content,
                        fullName = name("fullName") ?: name("knownName") ?: name("orgName") ?: "—",
                        portion = o["portion"]?.jsonPrimitive?.content,
                        motivation = name("motivation")?.trim('"') ?: ""
                    )
                } ?: emptyList()
            )
        }
    }
}

class InMemoryUserRepository : UserRepository {
    private val users = listOf(
        User("admin", Passwords.hash("admin123"), "admin"),
        User("golovach", Passwords.hash("mirea2026"), "user")
    ).associateBy { it.username }
    override fun find(username: String) = users[username]
}

// Резервные данные (Нобелевские премии 2023 г.)
object SeedData {
    val prizes = listOf(
        NobelPrize(2023, "physics", "The Nobel Prize in Physics", 11_000_000, listOf(
            Laureate("1012", "Pierre Agostini", "1/3", "for experimental methods that generate attosecond pulses of light for the study of electron dynamics in matter"),
            Laureate("1013", "Ferenc Krausz", "1/3", "for experimental methods that generate attosecond pulses of light for the study of electron dynamics in matter"),
            Laureate("1014", "Anne L’Huillier", "1/3", "for experimental methods that generate attosecond pulses of light for the study of electron dynamics in matter"))),
        NobelPrize(2023, "chemistry", "The Nobel Prize in Chemistry", 11_000_000, listOf(
            Laureate("1015", "Moungi Bawendi", "1/3", "for the discovery and synthesis of quantum dots"),
            Laureate("1016", "Louis Brus", "1/3", "for the discovery and synthesis of quantum dots"),
            Laureate("1017", "Aleksey Yekimov", "1/3", "for the discovery and synthesis of quantum dots"))),
        NobelPrize(2023, "medicine", "The Nobel Prize in Physiology or Medicine", 11_000_000, listOf(
            Laureate("1010", "Katalin Karikó", "1/2", "for their discoveries concerning nucleoside base modifications that enabled the development of effective mRNA vaccines against COVID-19"),
            Laureate("1011", "Drew Weissman", "1/2", "for their discoveries concerning nucleoside base modifications that enabled the development of effective mRNA vaccines against COVID-19"))),
        NobelPrize(2023, "literature", "The Nobel Prize in Literature", 11_000_000, listOf(
            Laureate("1018", "Jon Fosse", "1", "for his innovative plays and prose which give voice to the unsayable"))),
        NobelPrize(2023, "peace", "The Nobel Peace Prize", 11_000_000, listOf(
            Laureate("1019", "Narges Mohammadi", "1", "for her fight against the oppression of women in Iran and her fight to promote human rights and freedom for all"))),
        NobelPrize(2023, "economics", "The Sveriges Riksbank Prize in Economic Sciences in Memory of Alfred Nobel", 11_000_000, listOf(
            Laureate("1020", "Claudia Goldin", "1", "for having advanced our understanding of women’s labour market outcomes")))
    )
}
