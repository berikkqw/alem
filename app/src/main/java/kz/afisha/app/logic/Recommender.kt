package kz.afisha.app.logic

import java.time.DayOfWeek
import java.time.ZoneId
import kotlin.math.roundToInt
import kotlin.math.sqrt
import kz.afisha.app.data.Category
import kz.afisha.app.data.Event

/** Ұсыныс: сәйкестік пайызы және оның түсіндірмесі. */
data class Pick(val event: Event, val percent: Int, val reasons: List<Reason>)

sealed interface Reason {
    data class ByCategory(val category: Category) : Reason
    data class ByTag(val tag: String) : Reason
    data class ByCity(val event: Event) : Reason
    data object Weekend : Reason
    data object Free : Reason
}

/**
 * Телефонда, интернетсіз жұмыс істейтін ұсыныс жүйесі (content-based filtering).
 *
 * Әр іс-шара белгілер векторына айналады: санат, тегтер, қала, күн түрі, баға.
 * Билет, таңдаулы, заметка сияқты әрекеттерден талғам векторы жиналады.
 * Сәйкестік осы екі вектордың косинус жақындығына тең.
 */
class Recommender(private val zone: ZoneId = ZoneId.systemDefault()) {

    data class Signal(val event: Event, val weight: Double)

    fun recommend(
        candidates: List<Event>,
        signals: List<Signal>,
        interests: Set<Category>,
        limit: Int = 20,
    ): List<Pick> {
        val taste = HashMap<String, Double>()
        for (s in signals) {
            for ((key, value) in features(s.event)) taste.merge(key, value * s.weight, Double::plus)
        }
        for (c in interests) {
            taste.merge("cat:${c.name}", INTEREST * CATEGORY, Double::plus)
            taste.merge("kind:${c.kind.name}", INTEREST * KIND, Double::plus)
        }
        val tasteNorm = norm(taste.values)
        if (tasteNorm == 0.0) return emptyList()

        val known = signals.map { it.event.id }.toSet()
        return candidates.filter { it.id !in known }
            .map { event ->
                val vector = features(event)
                val shares = vector.mapValues { (key, value) -> value * (taste[key] ?: 0.0) }
                val similarity = shares.values.sum() / (tasteNorm * norm(vector.values))
                val reasons = shares.entries.filter { it.value > 0 }.sortedByDescending { it.value }
                    .mapNotNull { reason(it.key, event) }.take(2)
                Pick(event, (similarity * 100).roundToInt().coerceIn(0, 99), reasons)
            }
            .filter { it.percent >= MIN_PERCENT }
            .sortedWith(compareByDescending<Pick> { it.percent }.thenBy { it.event.startAt })
            .take(limit)
    }

    private fun features(e: Event): Map<String, Double> = buildMap {
        put("cat:${e.category.name}", CATEGORY)
        put("kind:${e.category.kind.name}", KIND)
        for (tag in e.tagList) put("tag:$tag", TAG)
        if (e.cityKk.isNotBlank()) put("city:${e.cityKk}", CITY)
        val start = e.startAt.toLocal(zone)
        val weekend = start.dayOfWeek == DayOfWeek.SATURDAY || start.dayOfWeek == DayOfWeek.SUNDAY
        put(if (weekend) "day:weekend" else "day:weekday", SMALL)
        put(if (start.hour >= 17) "time:evening" else "time:day", SMALL)
        put(
            when {
                e.price == 0 -> "price:free"
                e.price <= 5_000 -> "price:low"
                else -> "price:high"
            },
            SMALL,
        )
    }

    private fun reason(key: String, e: Event): Reason? = when {
        key.startsWith("cat:") -> Reason.ByCategory(e.category)
        key.startsWith("tag:") -> Reason.ByTag(key.removePrefix("tag:"))
        key.startsWith("city:") -> Reason.ByCity(e)
        key == "day:weekend" -> Reason.Weekend
        key == "price:free" -> Reason.Free
        else -> null
    }

    private fun norm(values: Collection<Double>) = sqrt(values.sumOf { it * it })

    companion object {
        const val TICKET = 3.0
        const val FAVORITE = 2.0
        const val REMINDER = 1.5
        const val NOTE = 1.0
        private const val INTEREST = 1.5
        private const val CATEGORY = 3.0
        private const val TAG = 2.0
        private const val KIND = 1.0
        private const val CITY = 1.2
        private const val SMALL = 0.6
        private const val MIN_PERCENT = 25
    }
}
