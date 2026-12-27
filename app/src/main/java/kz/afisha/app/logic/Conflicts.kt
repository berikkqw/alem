package kz.afisha.app.logic

import kz.afisha.app.data.Event

/** Екі іс-шараға қатар үлгеру мүмкін емес. [gapMinutes] теріс болса, уақыттары қабаттасады. */
data class Conflict(val first: Event, val second: Event, val gapMinutes: Long) {
    val overlaps: Boolean get() = gapMinutes < 0
}

/**
 * Уақыт қақтығысын табады: тек қабаттасуды емес, жолға кететін уақытты да ескереді.
 * Бір қалада 60 минут, қалалар арасында 6 сағат, бір орында 0.
 */
object Conflicts {
    private const val SAME_CITY = 60L
    private const val OTHER_CITY = 6 * 60L

    /** Бірнеше күндік көрмеге кез келген сәтте баруға болады, сондықтан ол қақтығыспайды. */
    private fun Event.isFlexible() = endAt - startAt > 18 * 60 * 60 * 1000L

    fun between(a: Event, b: Event): Conflict? {
        if (a.id == b.id || a.isFlexible() || b.isFlexible()) return null
        val (first, second) = if (a.startAt <= b.startAt) a to b else b to a
        val gap = Math.floorDiv(second.startAt - first.endAt, 60_000L)
        val need = when {
            first.cityKk != second.cityKk -> OTHER_CITY
            first.venueKk != second.venueKk -> SAME_CITY
            else -> 0L
        }
        return if (gap < need) Conflict(first, second, gap) else null
    }

    fun findAll(planned: List<Event>): List<Conflict> {
        val list = planned.distinctBy { it.id }.sortedBy { it.startAt }
        return list.flatMapIndexed { i, a -> list.drop(i + 1).mapNotNull { between(a, it) } }
    }

    fun with(event: Event, planned: List<Event>): List<Conflict> =
        planned.distinctBy { it.id }.mapNotNull { between(event, it) }

    /** [event] орнына баруға болатын, қалған жоспарға сыятын ұқсас іс-шаралар. */
    fun alternatives(event: Event, all: List<Event>, planned: List<Event>, now: Long, limit: Int = 3): List<Event> {
        val rest = planned.filter { it.id != event.id }
        val plannedIds = planned.map { it.id }.toSet()
        return all.filter {
            it.id !in plannedIds && it.startAt > now && it.category.kind == event.category.kind &&
                with(it, rest).isEmpty()
        }.sortedWith(
            compareByDescending<Event> { it.category == event.category }
                .thenByDescending { it.cityKk == event.cityKk }
                .thenByDescending { it.tagList.intersect(event.tagList.toSet()).size }
                .thenBy { kotlin.math.abs(it.startAt - event.startAt) }
        ).take(limit)
    }
}
