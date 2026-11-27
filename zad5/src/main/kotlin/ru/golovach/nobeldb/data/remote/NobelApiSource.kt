package ru.golovach.nobeldb.data.remote

import io.ktor.client.HttpClient
import io.ktor.client.engine.cio.CIO
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.statement.bodyAsText
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.serialization.json.*
import org.slf4j.LoggerFactory
import ru.golovach.nobeldb.domain.model.Laureate
import ru.golovach.nobeldb.domain.model.Prize
import ru.golovach.nobeldb.domain.model.PrizeWithLaureates
import ru.golovach.nobeldb.domain.repository.NobelSource

fun categoryCode(en: String?): String = when (en?.lowercase()) {
    "physics" -> "physics"; "chemistry" -> "chemistry"; "literature" -> "literature"; "peace" -> "peace"
    "physiology or medicine" -> "medicine"; "economic sciences" -> "economics"; else -> en?.lowercase() ?: "unknown"
}

// Загрузка данных из публичного https://api.nobelprize.org/2.1
class NobelApiSource : NobelSource {
    private val log = LoggerFactory.getLogger("NobelApi")

    private fun JsonObject.en(key: String) = this[key]?.jsonObject?.get("en")?.jsonPrimitive?.contentOrNull

    override suspend fun fetch(fromYear: Int, toYear: Int): List<PrizeWithLaureates> =
        HttpClient(CIO) { install(HttpTimeout) { requestTimeoutMillis = 30_000 } }.use { client ->
            log.info("Загрузка премий $fromYear–$toYear из api.nobelprize.org…")
            val prizes = mutableListOf<JsonObject>()
            var offset = 0
            do {
                val page = Json.parseToJsonElement(client.get("https://api.nobelprize.org/2.1/nobelPrizes") {
                    parameter("nobelPrizeYear", fromYear); parameter("yearTo", toYear)
                    parameter("limit", 100); parameter("offset", offset)
                }.bodyAsText()).jsonObject
                val items = page["nobelPrizes"]!!.jsonArray.map { it.jsonObject }
                prizes += items; offset += items.size
            } while (items.size == 100)

            // страна рождения — из отдельного запроса /laureate/{id}, параллельно (не более 8 одновременно)
            val ids = prizes.flatMap { p -> p["laureates"]?.jsonArray?.map { it.jsonObject["id"]!!.jsonPrimitive.content } ?: emptyList() }.distinct()
            val sem = Semaphore(8)
            val countries: Map<String, String?> = coroutineScope {
                ids.map { id ->
                    async {
                        sem.withPermit {
                            id to runCatching {
                                val o = Json.parseToJsonElement(client.get("https://api.nobelprize.org/2.1/laureate/$id").bodyAsText())
                                    .jsonArray.first().jsonObject
                                val place = (o["birth"] ?: o["founded"])?.jsonObject?.get("place")?.jsonObject
                                place?.en("countryNow") ?: place?.en("country")
                            }.getOrNull()
                        }
                    }
                }.awaitAll().toMap()
            }
            log.info("Получено премий: ${prizes.size}, лауреатов: ${ids.size}")

            prizes.map { p ->
                val year = p["awardYear"]!!.jsonPrimitive.int
                val cat = categoryCode(p.en("category"))
                val laureates = p["laureates"]?.jsonArray?.map { it.jsonObject }.orEmpty().map { l ->
                    val id = l["id"]!!.jsonPrimitive.content
                    Laureate(
                        id = 0, prizeId = 0, nobelId = id,
                        fullName = l.en("fullName") ?: l.en("knownName") ?: l.en("orgName") ?: "—",
                        portion = l["portion"]?.jsonPrimitive?.contentOrNull,
                        motivation = l.en("motivation")?.trim('"') ?: "",
                        portraitUrl = null,
                        birthCountry = countries[id]
                    )
                }
                PrizeWithLaureates(
                    Prize(0, year, cat, p.en("categoryFullName") ?: cat,
                        motivation = p.en("topMotivation") ?: laureates.firstOrNull()?.motivation,
                        detailLink = "https://www.nobelprize.org/prizes/${if (cat == "economics") "economic-sciences" else cat}/$year/summary/"),
                    laureates
                )
            }
        }
}
